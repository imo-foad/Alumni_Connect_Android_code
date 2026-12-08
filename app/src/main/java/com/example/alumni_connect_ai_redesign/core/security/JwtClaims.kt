package com.example.alumni_connect_ai_redesign.core.security

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.json.MiniJsonException
import java.io.ByteArrayOutputStream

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

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private fun decodeBase64Url(text: String): ByteArray? {
        val out = ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (c in text.trimEnd('=')) {
            val value = ALPHABET.indexOf(c)
            if (value < 0) return null
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}
