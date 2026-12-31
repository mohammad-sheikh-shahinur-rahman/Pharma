package com.itamadersomajinc.pharmapos.domain.engine

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Argon2id password / PIN hashing (OWASP baseline: m=19456 KiB, t=2, p=1, 32-byte hash, 16-byte salt).
 *
 * Stored format: `$argon2id$v=19$m=<KiB>,t=<iterations>,p=<parallelism>$<saltB64>$<hashB64>`
 * (Base64 without padding). Plain legacy values (old app / old databases) are accepted by
 * [verifyOrLegacy] and re-hashed on the next successful login by the login flow.
 */
object PasswordHasher {
    private const val MEMORY_KB = 19456
    private const val ITERATIONS = 2
    private const val PARALLELISM = 1
    private const val HASH_LENGTH = 32
    private const val SALT_LENGTH = 16

    const val PREFIX: String = "\$argon2id\$v=19\$m=19456,t=2,p=1\$"
    private const val ALGORITHM_PREFIX = "\$argon2id\$"

    fun isHashed(value: String): Boolean = value.startsWith(ALGORITHM_PREFIX)

    fun hash(secret: String): String {
        require(secret.isNotEmpty()) { "সিক্রেট খালি হতে পারে না" }
        val salt = ByteArray(SALT_LENGTH).also { SecureRandom().nextBytes(it) }
        val hash = derive(secret, salt, MEMORY_KB, ITERATIONS, PARALLELISM, HASH_LENGTH)
        val encoder = Base64.getEncoder().withoutPadding()
        return "$PREFIX${encoder.encodeToString(salt)}\$${encoder.encodeToString(hash)}"
    }

    /** Hashes a plain secret; blank and already-hashed values are returned unchanged. */
    fun hashIfNeeded(secret: String): String = when {
        secret.isBlank() -> secret
        isHashed(secret) -> secret
        else -> hash(secret)
    }

    /** Verifies a secret against a stored Argon2id hash. Returns false for plain/legacy values. */
    fun verify(secret: String, stored: String): Boolean {
        if (secret.isEmpty() || !isHashed(stored)) return false
        return try {
            val parts = stored.split('$')
            // parts = ["", "argon2id", "v=19", "m=...,t=...,p=...", saltB64, hashB64]
            if (parts.size != 6 || parts[1] != "argon2id" || parts[2] != "v=19") return false
            var memoryKb = MEMORY_KB
            var iterations = ITERATIONS
            var parallelism = PARALLELISM
            parts[3].split(',').forEach { pair ->
                val key = pair.substringBefore('=')
                val value = pair.substringAfter('=', "").toIntOrNull() ?: return false
                when (key) {
                    "m" -> memoryKb = value
                    "t" -> iterations = value
                    "p" -> parallelism = value
                }
            }
            if (memoryKb <= 0 || iterations <= 0 || parallelism <= 0) return false
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[4])
            val expected = decoder.decode(parts[5])
            if (salt.isEmpty() || expected.isEmpty()) return false
            val actual = derive(secret, salt, memoryKb, iterations, parallelism, expected.size)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    /** True when the stored value is a hash and matches, or it is a plain legacy value that equals the secret. */
    fun verifyOrLegacy(secret: String, stored: String): Boolean =
        if (isHashed(stored)) verify(secret, stored) else secret == stored

    private fun derive(
        secret: String,
        salt: ByteArray,
        memoryKb: Int,
        iterations: Int,
        parallelism: Int,
        outputLength: Int
    ): ByteArray {
        val parameters = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withSalt(salt)
            .withIterations(iterations)
            .withMemoryAsKB(memoryKb)
            .withParallelism(parallelism)
            .build()
        val generator = Argon2BytesGenerator()
        generator.init(parameters)
        val output = ByteArray(outputLength)
        generator.generateBytes(secret.toByteArray(Charsets.UTF_8), output)
        return output
    }
}
