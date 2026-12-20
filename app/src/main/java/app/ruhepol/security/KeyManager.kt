package app.ruhepol.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Verwaltet den Datenbankschlüssel.
 *
 * - Ein zufälliger 256-Bit-Schlüssel verschlüsselt die Datenbank (SQLCipher, AES-256).
 * - Dieser Schlüssel liegt nur verschlüsselt auf dem Gerät. Er wird mit einem
 *   AES-256-GCM-Schlüssel aus dem Android Keystore umhüllt. Der Keystore-Schlüssel
 *   ist hardwaregebunden (TEE bzw. StrongBox, falls vorhanden) und nicht exportierbar.
 */
object KeyManager {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "ruhepol_db_wrap_v1"
    private const val FILE = "db.key"
    private const val GCM_TAG_BITS = 128

    fun getOrCreateDbPassphrase(context: Context): ByteArray {
        val file = File(context.noBackupFilesDir, FILE)
        if (file.exists()) {
            val bytes = file.readBytes()
            val iv = bytes.copyOfRange(1, 1 + bytes[0].toInt())
            val ct = bytes.copyOfRange(1 + bytes[0].toInt(), bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, wrappingKey(context), GCMParameterSpec(GCM_TAG_BITS, iv))
            return cipher.doFinal(ct)
        }
        val passphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey(context))
        val iv = cipher.iv
        val ct = cipher.doFinal(passphrase)
        val tmp = File(context.noBackupFilesDir, "$FILE.tmp")
        tmp.writeBytes(byteArrayOf(iv.size.toByte()) + iv + ct)
        tmp.renameTo(file)
        return passphrase
    }

    /** Löscht Schlüssel unwiderruflich: danach ist die alte Datenbank nicht mehr lesbar. */
    fun destroy(context: Context) {
        File(context.noBackupFilesDir, FILE).delete()
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
            ks.deleteEntry(ALIAS)
        }
    }

    private fun wrappingKey(context: Context): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        fun spec(strongBox: Boolean) = KeyGenParameterSpec.Builder(
            ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .apply { if (strongBox && Build.VERSION.SDK_INT >= 28) setIsStrongBoxBacked(true) }
            .build()

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        val hasStrongBox = Build.VERSION.SDK_INT >= 28 &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE)
        if (hasStrongBox) {
            try {
                gen.init(spec(true)); return gen.generateKey()
            } catch (_: StrongBoxUnavailableException) { /* Fallback auf TEE */ }
        }
        gen.init(spec(false))
        return gen.generateKey()
    }
}
