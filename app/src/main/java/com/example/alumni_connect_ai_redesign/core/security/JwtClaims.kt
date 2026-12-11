package com.example.alumni_connect_ai_redesign.core.security

import android.util.Base64
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.json.MiniJsonException

/**
 * قراءة معرّف المستخدم (`sub`) من توكن الوصول. بدون تحقق من التوقيع: السيرفر هو
 * اللي بيتحقق، ونحن بنستخدم القيمة بس كـ `graduate_id` في الحفظ (والـ RLS بيتأكد
 * إنها نفس `auth.uid()`).
 */
object JwtClaims {

    fun subject(token: String): String? {
        val parts = token.split('.')
        if (parts.size < 2) return null
        val bytes = decodeBase64Url(parts[1]) ?: return null
        val claims = try {
            MiniJson.asObject(MiniJson.parse(String(bytes, Charsets.UTF_8)))
        } catch (failure: MiniJsonException) {
            null
        }
        return (claims?.get("sub") as? String)?.takeIf { it.isNotBlank() }
    }

    @Suppress("NewApi")
    private fun decodeBase64Url(text: String): ByteArray? {
        return try {
            val sanitized = text.trim()
            try {
                Base64.decode(
                    sanitized,
                    Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
                )
            } catch (_: Throwable) {
                val padded = when (sanitized.length % 4) {
                    2 -> "$sanitized=="
                    3 -> "$sanitized="
                    else -> sanitized
                }
                java.util.Base64.getUrlDecoder().decode(padded.replace('-', '+').replace('_', '/'))
            }
        } catch (_: Exception) {
            null
        }
    }
}
