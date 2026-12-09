package com.example.alumni_connect_ai_redesign.domain.repository

/**
 * قراءة بايتات مرفق من URI اختار المستخدم من منتقي النظام.
 *
 * المستودع الحقيقي مش عارف حاجة عن ContentResolver، فبياخد البايتات من هنا.
 * بيرجّع null لو الملف مش مقروء أو أكبر من الحد.
 */
interface MediaByteSource {

    suspend fun read(uri: String, maxBytes: Int): ByteArray?
}
