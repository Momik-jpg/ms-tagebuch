package app.ruhepol.sync

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Verschlüsselung für den Abgleich im WLAN.
 * Einmal-Code (12 Zeichen, ca. 59 Bit) -> PBKDF2-HMAC-SHA256 (310 000 Runden, zufälliges Salz pro Sitzung) -> AES-256-GCM.
 * Ohne den Code, der nur auf dem Bildschirm steht, kann niemand im WLAN mitlesen oder etwas einschleusen.
 */
object SyncCrypto {
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789" // ohne leicht verwechselbare Zeichen (I, L, O, 0, 1)
    const val CODE_LEN = 12
    private const val ITERATIONS = 310_000
    private val rnd = SecureRandom()

    fun newCode(): String = (1..CODE_LEN).map { ALPHABET[rnd.nextInt(ALPHABET.length)] }.joinToString("")

    fun formatCode(c: String): String = c.chunked(4).joinToString("-")

    /** Grossbuchstaben, ohne Leer- und Trennzeichen. */
    fun normalize(input: String): String = input.uppercase().filter { it in ALPHABET }

    fun newSalt(): ByteArray = ByteArray(16).also(rnd::nextBytes)

    fun key(code: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(code.toCharArray(), salt, ITERATIONS, 256)
        val k = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(k, "AES")
    }

    fun seal(key: SecretKeySpec, aad: ByteArray, plain: ByteArray): ByteArray {
        val iv = ByteArray(12).also(rnd::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        c.updateAAD(aad)
        return iv + c.doFinal(plain)
    }

    /** Wirft eine Ausnahme bei falschem Code oder veränderten Daten. */
    fun open(key: SecretKeySpec, aad: ByteArray, data: ByteArray): ByteArray {
        require(data.size > 28)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data.copyOfRange(0, 12)))
        c.updateAAD(aad)
        return c.doFinal(data.copyOfRange(12, data.size))
    }
}
