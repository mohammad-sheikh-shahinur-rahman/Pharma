package com.itamadersomajinc.pharmapos.domain

import com.itamadersomajinc.pharmapos.domain.engine.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test fun hashUsesArgon2idFormatWithRandomSalt() {
        val first = PasswordHasher.hash("1234")
        val second = PasswordHasher.hash("1234")
        assertTrue(first.startsWith(PasswordHasher.PREFIX))
        assertEquals(6, first.split('$').size)
        assertEquals("argon2id", first.split('$')[1])
        assertEquals("v=19", first.split('$')[2])
        assertEquals("m=19456,t=2,p=1", first.split('$')[3])
        // Same secret, different salts -> different stored values.
        assertNotEquals(first, second)
        assertFalse(first.contains("1234"))
    }

    @Test fun verifyAcceptsOnlyTheCorrectSecret() {
        val stored = PasswordHasher.hash("boribox-strong-pass")
        assertTrue(PasswordHasher.verify("boribox-strong-pass", stored))
        assertFalse(PasswordHasher.verify("boribox-strong-pas", stored))
        assertFalse(PasswordHasher.verify("", stored))
        assertFalse(PasswordHasher.verify("boribox-strong-pass", "boribox-strong-pass"))
        assertFalse(PasswordHasher.verify("1234", "1234"))
    }

    @Test fun verifyHandlesTamperedOrBrokenHashes() {
        val stored = PasswordHasher.hash("2580")
        val parts = stored.split('$')
        val tamperedHash = parts[5].dropLast(2) + "AA"
        assertFalse(PasswordHasher.verify("2580", parts[0] + "$" + parts[1] + "$" + parts[2] + "$" + parts[3] + "$" + parts[4] + "$" + tamperedHash))
        assertFalse(PasswordHasher.verify("2580", "\$argon2id\$v=19\$m=19456,t=2,p=1\$notbase64\$notbase64"))
        assertFalse(PasswordHasher.verify("2580", "\$argon2id\$v=19\$m=0,t=2,p=1\$c2FsdHNhbHRzYWx0c2FsdA\$aGFzaA"))
        assertFalse(PasswordHasher.verify("2580", "\$argon2id\$broken"))
    }

    @Test fun hashIfNeededLeavesBlankAndHashedValuesUntouched() {
        val hashed = PasswordHasher.hash("4321")
        assertEquals("", PasswordHasher.hashIfNeeded(""))
        assertEquals(hashed, PasswordHasher.hashIfNeeded(hashed))
        val fresh = PasswordHasher.hashIfNeeded("4321")
        assertNotEquals("4321", fresh)
        assertTrue(PasswordHasher.verify("4321", fresh))
    }

    @Test fun verifyOrLegacySupportsOldPlainValues() {
        assertTrue(PasswordHasher.verifyOrLegacy("1234", "1234"))
        assertFalse(PasswordHasher.verifyOrLegacy("0000", "1234"))
        val hashed = PasswordHasher.hash("1234")
        assertTrue(PasswordHasher.verifyOrLegacy("1234", hashed))
        assertFalse(PasswordHasher.verifyOrLegacy("1234", "1234 "))
    }

    @Test fun isHashedDetectsStoredFormat() {
        assertTrue(PasswordHasher.isHashed(PasswordHasher.hash("9999")))
        assertFalse(PasswordHasher.isHashed("9999"))
        assertFalse(PasswordHasher.isHashed(""))
    }
}
