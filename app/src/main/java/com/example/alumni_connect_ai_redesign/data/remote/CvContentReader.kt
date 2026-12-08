package com.example.alumni_connect_ai_redesign.data.remote

/**
 * بيقرا محتوى الملف اللي المستخدم اختاره. [source] مرجع معتم جاي من الشاشة (في أندرويد
 * هو Uri كنص)، فطبقة البيانات والدومين مش بيعرفوا حاجة عن Android.
 * بيرجّع null لو الملف مش مقروء. التنفيذ مسموح يرمي استثناء: المستودع بيمسكه.
 */
interface CvContentReader {
    fun read(source: String): ByteArray?

    companion object {
        /** حد bucket `cv-documents` (٥ ميجا). */
        const val MAX_BYTES = 5 * 1024 * 1024
    }
}
