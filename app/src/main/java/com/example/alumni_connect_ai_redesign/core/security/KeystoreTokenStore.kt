package com.example.alumni_connect_ai_redesign.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * تخزين مشفّر: AES-256-GCM بمفتاح جوه AndroidKeyStore (المفتاح نفسه ما بيطلعش
 * من الجهاز)، والنص المشفّر في SharedPreferences. بدون مكتبة جديدة.
 *
 * أي قيمة مش قابلة للفك (مفتاح اتغيّر، نسخة احتياطية اترجعت، تلف) = مفيش جلسة،
 * والقيمة بتتمسح ويدخل المستخدم من جديد.
 */
class KeystoreTokenStore(context: Context) : TokenStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): AccountTokens? {
        val stored = prefs.getString(KEY_TOKENS, null) ?: return null
        return try {
            TokenCodec.decode(decrypt(stored))
        } catch (failure: Exception) {
            clear()
            null
        }
    }

    override fun write(tokens: AccountTokens) {
        try {
            val encrypted = encrypt(TokenCodec.encode(tokens))
            if (!prefs.edit().putString(KEY_TOKENS, encrypted).commit()) {
                throw SecureStorageException("could not persist the session")
            }
        } catch (failure: SecureStorageException) {
            throw failure
        } catch (failure: Exception) {
            throw SecureStorageException("could not encrypt the session", failure)
        }
    }

    override fun clear() {
        prefs.edit().remove(KEY_TOKENS).commit()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    companion object {
        /** اسم الملف مذكور في backup_rules و data_extraction_rules (مستبعد من النسخ الاحتياطي). */
        const val PREFS_NAME = "alumni_session"
        private const val KEY_TOKENS = "tokens"
        private const val KEY_ALIAS = "alumni_connect_session_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }
}
