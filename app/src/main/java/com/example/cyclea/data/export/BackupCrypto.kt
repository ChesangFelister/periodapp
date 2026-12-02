package com.example.cyclea.data.export

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Password-based encryption for backup files: PBKDF2-SHA256 + AES-256-GCM. */
object BackupCrypto {
    private val MAGIC = "PTB1".toByteArray()
    private const val ITERATIONS = 150_000
    private const val SALT_LEN = 16
    private const val IV_LEN = 12

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key(password, salt))
        return MAGIC + salt + cipher.iv + cipher.doFinal(plain)
    }

    /** Returns null for a wrong password or a corrupted / foreign file. */
    fun decrypt(data: ByteArray, password: CharArray): ByteArray? {
        val headerLen = MAGIC.size + SALT_LEN + IV_LEN
        if (data.size <= headerLen || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) return null
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = data.copyOfRange(MAGIC.size + SALT_LEN, headerLen)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(password, salt), GCMParameterSpec(128, iv))
            cipher.doFinal(data, headerLen, data.size - headerLen)
        } catch (e: GeneralSecurityException) {
            null
        }
    }

    private fun key(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
