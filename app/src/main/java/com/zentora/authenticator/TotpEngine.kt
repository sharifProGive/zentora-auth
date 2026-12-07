package com.zentora.authenticator

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Represents a persisted TOTP account.
 */
data class TotpAccount(
    @SerializedName("id")
    val id: String = UUID.randomUUID().toString(),
    @SerializedName("issuer")
    val issuer: String,
    @SerializedName("accountName")
    val accountName: String,
    @SerializedName("secret")
    val secret: String
)

/**
 * Universal RFC 6238 TOTP generator, RFC 4648 Base32 decoder, and otpauth://totp/ URI parser.
 * Uses standard HMAC-SHA1, 6-digit codes, and 30-second time steps.
 */
object TotpEngine {

    const val TIME_STEP_SECONDS: Long = 30L
    const val CODE_DIGITS: Int = 6
    private const val HMAC_ALGORITHM = "HmacSHA1"
    private const val OTP_MODULO = 1_000_000

    /**
     * Generates a 6-digit RFC 6238 TOTP code for the given Base32-encoded secret.
     *
     * @param base32Secret Base32 secret key (spaces, hyphens, lowercase, and missing '=' padding are handled).
     * @param timeMillis Unix timestamp in milliseconds (defaults to current system time).
     * @return Zero-padded 6-digit TOTP code string.
     * @throws IllegalArgumentException if the secret is blank or not valid Base32.
     */
    fun generateCode(
        base32Secret: String,
        timeMillis: Long = System.currentTimeMillis()
    ): String {
        val keyBytes = decodeBase32(base32Secret)
        val epochSeconds = Math.floorDiv(timeMillis, 1000L)
        val timeCounter = Math.floorDiv(epochSeconds, TIME_STEP_SECONDS)

        val counterBytes = ByteBuffer.allocate(8).putLong(timeCounter).array()

        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(keyBytes, HMAC_ALGORITHM))
        val hash = mac.doFinal(counterBytes)

        // RFC 4226 Section 5.4 Dynamic Truncation
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binaryCode = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val otp = binaryCode % OTP_MODULO
        return otp.toString().padStart(CODE_DIGITS, '0')
    }

    /**
     * Returns the number of whole seconds remaining (1..30) in the current 30-second TOTP window.
     */
    fun getRemainingSeconds(timeMillis: Long = System.currentTimeMillis()): Int {
        val epochSeconds = Math.floorDiv(timeMillis, 1000L)
        val elapsedInStep = Math.floorMod(epochSeconds, TIME_STEP_SECONDS)
        return (TIME_STEP_SECONDS - elapsedInStep).toInt()
    }

    /**
     * Returns the fractional progress remaining (0f..1f) in the current 30-second TOTP window.
     */
    fun getRemainingProgress(timeMillis: Long = System.currentTimeMillis()): Float {
        val stepMillis = TIME_STEP_SECONDS * 1000L
        val elapsedMillis = Math.floorMod(timeMillis, stepMillis)
        return (stepMillis - elapsedMillis).toFloat() / stepMillis.toFloat()
    }

    /**
     * Cleans a Base32 secret by removing whitespace, hyphens, and trailing '=' padding,
     * and converting to uppercase ASCII.
     */
    fun normalizeSecret(secret: String): String {
        return secret
            .replace(Regex("[\\s-]"), "")
            .uppercase(Locale.US)
            .trimEnd('=')
    }

    /**
     * Validates whether the provided string can be decoded as a non-empty RFC 4648 Base32 secret.
     */
    fun isValidSecret(secret: String): Boolean {
        return try {
            decodeBase32(secret).isNotEmpty()
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    /**
     * Decodes an RFC 4648 Base32 string into raw key bytes.
     * Gracefully handles spaces, hyphens, lowercase characters, and missing '=' padding.
     *
     * @throws IllegalArgumentException if the input is empty, too short, or contains non-Base32 characters.
     */
    fun decodeBase32(input: String): ByteArray {
        val cleaned = normalizeSecret(input)
        if (cleaned.isEmpty()) {
            throw IllegalArgumentException("Secret key cannot be empty.")
        }

        val output = ByteArrayOutputStream((cleaned.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0

        for (char in cleaned) {
            val value = when (char) {
                in 'A'..'Z' -> char.code - 'A'.code
                in '2'..'7' -> char.code - '2'.code + 26
                else -> throw IllegalArgumentException("Invalid Base32 character: '$char'.")
            }

            buffer = (buffer shl 5) or value
            bitsLeft += 5

            if (bitsLeft >= 8) {
                bitsLeft -= 8
                output.write((buffer ushr bitsLeft) and 0xFF)
                buffer = buffer and ((1 shl bitsLeft) - 1)
            }
        }

        val decoded = output.toByteArray()
        if (decoded.isEmpty()) {
            throw IllegalArgumentException("Secret key is too short to produce a valid key.")
        }
        return decoded
    }

    /**
     * Parses a universal `otpauth://totp/...` URI (typically scanned from a 2FA QR code)
     * into a [TotpAccount].
     *
     * Handles standard formats:
     * - `otpauth://totp/Issuer:account@example.com?secret=BASE32&issuer=Issuer`
     * - `otpauth://totp/account@example.com?secret=BASE32&issuer=Issuer`
     * - `otpauth://totp/Issuer:account@example.com?secret=BASE32`
     * - `otpauth://totp/account@example.com?secret=BASE32`
     *
     * @throws IllegalArgumentException if the URI is not a valid `otpauth://totp/` URI or lacks a valid Base32 secret.
     */
    fun parseOtpAuthUri(rawUri: String): TotpAccount {
        val trimmed = rawUri.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("QR code content is empty.")
        }

        val uri = Uri.parse(trimmed)
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "otpauth") {
            throw IllegalArgumentException("Unsupported URI scheme: expected 'otpauth'.")
        }

        val type = uri.host?.lowercase(Locale.US)
        if (type != "totp") {
            throw IllegalArgumentException("Unsupported OTP type '$type': only 'totp' is supported.")
        }

        val rawSecret = uri.getQueryParameter("secret")
            ?: throw IllegalArgumentException("Missing 'secret' parameter in otpauth URI.")
        val normalizedSecret = normalizeSecret(rawSecret)
        // Verify Base32 validity immediately so invalid keys are rejected at scan time
        decodeBase32(normalizedSecret)

        val rawLabel = uri.path?.removePrefix("/")?.trim().orEmpty()
        val labelIssuer: String
        val labelAccount: String
        val colonIndex = rawLabel.indexOf(':')
        if (colonIndex >= 0) {
            labelIssuer = rawLabel.substring(0, colonIndex).trim()
            labelAccount = rawLabel.substring(colonIndex + 1).trim()
        } else {
            labelIssuer = ""
            labelAccount = rawLabel
        }

        val queryIssuer = uri.getQueryParameter("issuer")?.trim().orEmpty()
        val resolvedIssuer = queryIssuer.ifBlank { labelIssuer }.ifBlank { "Unknown" }
        val resolvedAccount = labelAccount.ifBlank {
            if (resolvedIssuer != "Unknown") resolvedIssuer else "Account"
        }

        return TotpAccount(
            id = UUID.randomUUID().toString(),
            issuer = resolvedIssuer,
            accountName = resolvedAccount,
            secret = normalizedSecret
        )
    }
}

/**
 * Persistent on-device storage manager for [TotpAccount] items using SharedPreferences and Gson.
 * 100% offline with zero network or cloud dependencies.
 */
class AccountStorage(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val gson: Gson = Gson()
    private val accountListType = object : TypeToken<List<TotpAccount>>() {}.type

    @Synchronized
    fun loadAccounts(): List<TotpAccount> {
        val json = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        if (json.isBlank()) return emptyList()
        return try {
            val parsed: List<TotpAccount>? = gson.fromJson(json, accountListType)
            parsed?.filter {
                it.id.isNotBlank() && it.secret.isNotBlank()
            } ?: emptyList()
        } catch (_: JsonSyntaxException) {
            emptyList()
        }
    }

    @Synchronized
    fun saveAccounts(accounts: List<TotpAccount>) {
        val json = gson.toJson(accounts, accountListType)
        prefs.edit().putString(KEY_ACCOUNTS, json).apply()
    }

    @Synchronized
    fun addAccount(account: TotpAccount): List<TotpAccount> {
        val normalizedAccount = account.copy(
            id = account.id.ifBlank { UUID.randomUUID().toString() },
            issuer = account.issuer.trim().ifBlank { "Unknown" },
            accountName = account.accountName.trim().ifBlank { "Account" },
            secret = TotpEngine.normalizeSecret(account.secret)
        )
        // Validate secret before persisting
        TotpEngine.decodeBase32(normalizedAccount.secret)

        val updated = loadAccounts() + normalizedAccount
        saveAccounts(updated)
        return updated
    }

    @Synchronized
    fun deleteAccount(accountId: String): List<TotpAccount> {
        val updated = loadAccounts().filterNot { it.id == accountId }
        saveAccounts(updated)
        return updated
    }

    companion object {
        private const val PREFS_NAME = "zentora_auth_storage"
        private const val KEY_ACCOUNTS = "saved_totp_accounts"
    }
}
