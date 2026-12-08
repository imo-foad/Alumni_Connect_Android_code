package com.example.alumni_connect_ai_redesign.core.security

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens

/** تحويل التوكنات لنص قبل التشفير وبالعكس. منفصل عشان يتجرب على JVM من غير Keystore. */
object TokenCodec {

    fun encode(tokens: AccountTokens): String = MiniJson.write(
        mapOf(
            "access" to tokens.accessToken,
            "refresh" to tokens.refreshToken,
            "expires" to tokens.expiresAtEpochSeconds
        )
    )

    fun decode(text: String): AccountTokens? {
        val map = MiniJson.asObject(MiniJson.parse(text)) ?: return null
        val access = (map["access"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return AccountTokens(
            accessToken = access,
            refreshToken = map["refresh"] as? String,
            expiresAtEpochSeconds = MiniJson.asLong(map["expires"])
        )
    }
}
