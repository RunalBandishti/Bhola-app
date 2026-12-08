package com.ola.companion.sola

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * In-app simulated ECU and the three security demonstrations from the design's
 * Security console. Nothing here touches a real vehicle: it replays the UDS/
 * seed-key logic and the login crypto recovered from the shipped APKs so the
 * weaknesses can be shown and the fixes contrasted, entirely on device.
 */
object SolaEngine {

    // Hardcoded login key found in LoginWithPasswordActivity (AES-128-ECB).
    private const val SHIPPED_AES_KEY = "PRODKEYPRODKEY12"
    private const val DEMO_SEED = "3E8A1104"

    fun targetInfo(ecu: SeedKey.Ecu): List<String> = listOf(
        "${ecu.label}   rx=0x%03X  tx=0x%03X".format(ecu.rxId, ecu.txId),
        "lvl01 table = ${ecu.vigLevel01.toList()}",
    )

    data class SeedKeyResult(val key: String, val lines: List<String>)

    fun computeSeedKey(ecu: SeedKey.Ecu, seedHex: String): SeedKeyResult {
        val key = runCatching { SeedKey.fromHex(ecu, "01", seedHex) }.getOrElse { "----" }
        return SeedKeyResult(
            key,
            listOf("seed = ${seedHex.uppercase()}", "key  = $key   (derived from APK constants)"),
        )
    }

    /** UDS transcript for the console; `fixed` gates security access with a per-vehicle secret. */
    fun udsTranscript(ecu: SeedKey.Ecu, fixed: Boolean): List<String> {
        val e = ecu.label
        val seed = DEMO_SEED
        val key = SeedKey.fromHex(ecu, "01", seed)
        return if (!fixed) listOf(
            "$e <- 10 03",
            "$e -> 50 03 00 32 01 F4",
            "$e <- 27 01",
            "$e -> 67 01 $seed",
            "$e <- 27 02 $key",
            "$e -> 67 02    unlocked (no per-vehicle secret)",
        ) else listOf(
            "$e <- 10 03",
            "$e -> 50 03 00 32 01 F4",
            "$e <- 27 01",
            "$e -> 67 01 $seed",
            "$e <- 27 02 $key",
            "$e -> 7F 27 35    invalidKey (per-vehicle HMAC + lockout)",
        )
    }

    fun readVin(): List<String> = listOf(
        "sent  22 F1 90",
        "resp  62 F1 90 4F 4C 41 30 30 ...",
        "   = \"OLA0000000000001\"",
    )

    // ---- Security console findings ----

    data class Finding(
        val number: String,
        val title: String,
        val subtitle: String,
        val fix: String,
        val shipped: List<String>,
        val fixed: List<String>,
    )

    fun findings(): List<Finding> = listOf(
        Finding(
            "01", "Login password is reversible", "AES-128-ECB under PRODKEYPRODKEY12",
            "FIX  Send the password only inside TLS; store PBKDF2 with a per-user salt.",
            shipped = reversiblePassword("Rider@123"),
            fixed = pbkdf2Password("Rider@123"),
        ),
        Finding(
            "02", "BLE unlock key is in the app", "seed-key computed from APK constants",
            "FIX  Per-vehicle secret + random challenge (HMAC) + lockout.",
            shipped = bleUnlockShipped(),
            fixed = bleUnlockFixed(),
        ),
        Finding(
            "03", "Diagnostics reachable without auth", "ClearDTC (0x14) runs with no session",
            "FIX  Gate every write/clear behind an authenticated session; pin TLS.",
            shipped = listOf("sent 14 FF FF FF  (no session / no unlock)", "VCU -> 54    erased, no auth"),
            fixed = listOf("sent 14 FF FF FF  (no session)", "VCU -> 7F 14 33    securityAccessDenied"),
        ),
    )

    private fun reversiblePassword(plaintext: String): List<String> {
        val key = SecretKeySpec(SHIPPED_AES_KEY.toByteArray(), "AES")
        val enc = Cipher.getInstance("AES/ECB/PKCS5Padding").apply { init(Cipher.ENCRYPT_MODE, key) }
        val cipherText = Base64.encodeToString(enc.doFinal(plaintext.toByteArray()), Base64.NO_WRAP)
        val dec = Cipher.getInstance("AES/ECB/PKCS5Padding").apply { init(Cipher.DECRYPT_MODE, key) }
        val recovered = String(dec.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)))
        return listOf(
            "plaintext : $plaintext",
            "key       : $SHIPPED_AES_KEY  (in the APK)",
            "cipher    : ${cipherText.take(24)}…",
            "recovered : $recovered",
        )
    }

    private fun pbkdf2Password(plaintext: String): List<String> {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val spec = PBEKeySpec(plaintext.toCharArray(), salt, 120_000, 256)
        val hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return listOf(
            "plaintext : $plaintext  (sent only inside TLS)",
            "salt      : ${hex(salt).take(16)}…",
            "stored    : ${hex(hash).take(24)}…",
            "recovered : not possible (one-way)",
        )
    }

    private fun bleUnlockShipped(): List<String> {
        val key = SeedKey.fromHex(SeedKey.Ecu.BMS, "01", DEMO_SEED)
        return listOf(
            "seed  : $DEMO_SEED",
            "key   : $key  (from APK constants)",
            "RESULT: unlocked + wrote config, no secret",
        )
    }

    private fun bleUnlockFixed(): List<String> {
        val challenge = ByteArray(4).also { SecureRandom().nextBytes(it) }
        return listOf(
            "challenge : ${hex(challenge)}  (random, per session)",
            "key       : HMAC(vehicleSecret, challenge)",
            "RESULT    : rejected — secret never leaves the vehicle",
        )
    }

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02X".format(it) }
}
