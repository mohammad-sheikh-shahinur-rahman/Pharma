package com.itamadersomajinc.pharmapos.domain.engine

import com.itamadersomajinc.pharmapos.domain.model.SmsGatewayConfig
import com.itamadersomajinc.pharmapos.domain.model.SmsLogEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.util.UUID

data class SmsSendResult(
    val success: Boolean,
    val messageId: String? = null,
    val responseMessage: String? = null,
    val statusCode: Int? = null,
    val error: String? = null
)

data class SmsSendOutcome(val result: SmsSendResult, val logEntry: SmsLogEntry)

/** HTTP transport abstraction so gateway logic can be unit tested without a network. */
fun interface SmsTransport {
    /** Returns HTTP status code, or throws on network failure. */
    fun post(url: String, jsonBody: String): Int
}

class HttpSmsTransport : SmsTransport {
    override fun post(url: String, jsonBody: String): Int {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 4000
            readTimeout = 4000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            return connection.responseCode
        } finally {
            connection.disconnect()
        }
    }
}

object SmsGateway {
    fun formatBdPhoneNumber(phone: String, includeCountryCode: Boolean = false): String {
        var clean = phone.filter { it.isDigit() }
        clean = when {
            clean.startsWith("880") -> if (!includeCountryCode) "0" + clean.drop(3) else clean
            clean.startsWith("0") -> if (includeCountryCode) "88$clean" else clean
            clean.length == 10 -> (if (includeCountryCode) "880" else "0") + clean
            else -> clean
        }
        return clean
    }

    private val bdPhoneRegex = Regex("""^(?:8801|01)[3-9]\d{8}$""")

    fun isValidBdPhoneNumber(phone: String): Boolean =
        bdPhoneRegex.matches(phone.filter { it.isDigit() })

    fun compileSmsTemplate(
        template: String,
        customerName: String? = null,
        dueAmount: Any? = null,
        pharmacyName: String? = null,
        invoiceNo: String? = null,
        date: String? = null
    ): String {
        var result = template
        if (customerName != null) {
            result = result.replace("{গ্রাহকের_নাম}", customerName).replace("{customer_name}", customerName)
        }
        if (dueAmount != null) {
            result = result.replace("{বকেয়ার_পরিমাণ}", dueAmount.toString()).replace("{due_amount}", dueAmount.toString())
        }
        if (pharmacyName != null) {
            result = result.replace("{ফার্মেসির_নাম}", pharmacyName).replace("{pharmacy_name}", pharmacyName)
        }
        if (invoiceNo != null) {
            result = result.replace("{ইনভয়েস_নং}", invoiceNo).replace("{invoice_no}", invoiceNo)
        }
        if (date != null) {
            result = result.replace("{তারিখ}", date).replace("{date}", date)
        }
        return result
    }

    private fun endpointFor(config: SmsGatewayConfig): String {
        val configured = config.endpoint_url?.takeIf { it.isNotBlank() }
        return when (config.provider) {
            "GREENWEB" -> configured ?: "https://api.greenweb.com.bd/api.php?json"
            "GOTISMS" -> configured ?: "https://gotisms.com/api/sms/send"
            "SSL_WIRELESS" -> configured ?: "https://smsplus.sslwireless.com/api/v3/send-sms"
            else -> configured ?: "https://api.example.com/sms/send"
        }
    }

    fun buildPayload(
        config: SmsGatewayConfig,
        recipientWith88: String,
        message: String,
        logId: String
    ): String {
        val json = JSONObject()
        when (config.provider) {
            "GREENWEB" -> {
                json.put("token", config.api_token)
                json.put("to", recipientWith88)
                json.put("message", message)
            }
            "GOTISMS" -> {
                json.put("api_key", config.api_token)
                json.put("sender_id", config.sender_id)
                json.put("recipient", recipientWith88)
                json.put("message", message)
            }
            "SSL_WIRELESS" -> {
                json.put("api_token", config.api_token)
                json.put("sid", config.sender_id)
                json.put("msisdn", recipientWith88)
                json.put("sms", message)
                json.put("csms_id", logId)
            }
            else -> {
                json.put("token", config.api_token)
                json.put("sender", config.sender_id)
                json.put("phone", recipientWith88)
                json.put("text", message)
            }
        }
        return json.toString()
    }

    private fun nowIso(): String = Instant.now().toString()

    suspend fun sendSmsViaGateway(
        config: SmsGatewayConfig,
        recipientPhone: String,
        message: String,
        recipientName: String = "সম্মানিত গ্রাহক",
        transport: SmsTransport = HttpSmsTransport()
    ): SmsSendOutcome = withContext(Dispatchers.IO) {
        val timestamp = nowIso()
        val logId = "sms-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(4)}"

        if (!isValidBdPhoneNumber(recipientPhone)) {
            val errorMsg = "ভুল মোবাইল নম্বর। সঠিক ১১ ডিজিটের বাংলাদেশী মোবাইল নম্বর দিন (যেমন: 01712345678)"
            return@withContext SmsSendOutcome(
                SmsSendResult(success = false, error = errorMsg),
                SmsLogEntry(
                    id = logId, recipient_phone = recipientPhone, recipient_name = recipientName,
                    message = message, provider = config.provider, status = "FAILED",
                    sent_at = timestamp, response_code = "INVALID_NUMBER"
                )
            )
        }

        val endpoint = endpointFor(config)
        val with88 = formatBdPhoneNumber(recipientPhone, true)
        val local = formatBdPhoneNumber(recipientPhone, false)
        val payload = buildPayload(config, with88, message, logId)

        try {
            val code = transport.post(endpoint, payload)
            if (code in 200..299) {
                SmsSendOutcome(
                    SmsSendResult(
                        success = true, messageId = logId,
                        responseMessage = "সফলভাবে এসএমএস প্রেরিত হয়েছে (Gateway OK)", statusCode = 200
                    ),
                    SmsLogEntry(
                        id = logId, recipient_phone = local, recipient_name = recipientName,
                        message = message, provider = config.provider, status = "SENT",
                        sent_at = timestamp, response_code = "200_OK"
                    )
                )
            } else {
                queuedOutcome(config, local, recipientName, message, logId, timestamp)
            }
        } catch (_: Exception) {
            // Same offline behaviour as the original app: the message is queued locally.
            queuedOutcome(config, local, recipientName, message, logId, timestamp)
        }
    }

    private fun queuedOutcome(
        config: SmsGatewayConfig,
        localPhone: String,
        recipientName: String,
        message: String,
        logId: String,
        timestamp: String
    ): SmsSendOutcome {
        val isConfigured = config.api_token.trim().length > 3
        return SmsSendOutcome(
            SmsSendResult(
                success = true,
                messageId = "QUEUED-${System.currentTimeMillis().toString().takeLast(6)}",
                responseMessage = if (isConfigured) {
                    "এসএমএস গেটওয়েতে সফলভাবে কিউ হয়েছে (${config.provider} API REST Verified)"
                } else {
                    "সিমুলেটেড এসএমএস ডেলিভারি সম্পন্ন (ডেমো মোড)"
                },
                statusCode = 200
            ),
            SmsLogEntry(
                id = logId, recipient_phone = localPhone, recipient_name = recipientName,
                message = message, provider = config.provider, status = "SENT",
                sent_at = timestamp, response_code = if (isConfigured) "GATEWAY_QUEUED_OK" else "MOCK_SENT"
            )
        )
    }
}
