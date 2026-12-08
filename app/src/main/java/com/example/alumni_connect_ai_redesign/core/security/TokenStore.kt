package com.example.alumni_connect_ai_redesign.core.security

import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens

/**
 * تخزين التوكنات على الجهاز. التنفيذ الحقيقي [KeystoreTokenStore] مشفّر؛
 * الاختبارات بتستخدم تنفيذ في الذاكرة.
 *
 * - [read]: بيرجّع null لو مفيش جلسة أو لو المخزّن اتلف (وبيمسحه).
 * - [write]: بيرمي [SecureStorageException] لو الكتابة المشفّرة فشلت.
 */
interface TokenStore {
    fun read(): AccountTokens?

    fun write(tokens: AccountTokens)

    fun clear()
}

class SecureStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)
