package com.example.alumni_connect_ai_redesign.core.network

/**
 * عنوان Supabase والمفتاح العام (anon). القيم بتيجي من BuildConfig
 * (`SUPABASE_URL` و`SUPABASE_ANON_KEY` من gradle property أو متغير بيئة أو
 * local.properties). لو أي واحدة فاضية [fromBuildValues] بترجّع null والتطبيق
 * بيفضل على التنفيذ الوهمي.
 */
class SupabaseConfig private constructor(val baseUrl: String, val anonKey: String) {

    fun urlFor(path: String): String = baseUrl + "/" + path.trimStart('/')

    companion object {
        fun fromBuildValues(url: String, anonKey: String): SupabaseConfig? {
            val cleanUrl = url.trim().trimEnd('/')
            val cleanKey = anonKey.trim()
            val hasScheme = cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")
            if (!hasScheme || cleanKey.isEmpty()) return null
            return SupabaseConfig(cleanUrl, cleanKey)
        }
    }
}
