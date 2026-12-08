package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.json.MiniJsonException
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.core.security.TokenCodec
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.TokenExpiry
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

class MiniJsonAndTokensTest {

    private val feature = "AuthCore"

    @Test
    fun parsesNestedValuesAndTypes() = TerminalReport.case(feature, "MiniJson parses nested values") {
        val parsed = MiniJson.asObject(
            MiniJson.parse("""{"a":1,"b":[true,null,"x"],"c":{"d":2.5},"e":-3}""")
        )!!
        TerminalReport.expectEquals(feature, 1L, parsed["a"])
        TerminalReport.expectEquals(feature, listOf<Any?>(true, null, "x"), parsed["b"])
        TerminalReport.expectEquals(feature, 2.5, MiniJson.asObject(parsed["c"])!!["d"])
        TerminalReport.expectEquals(feature, -3L, parsed["e"])
    }

    @Test
    fun handlesEscapesAndArabic() = TerminalReport.case(feature, "MiniJson escapes and Arabic") {
        val text = "مرحبا \"x\" \\ \n"
        val round = MiniJson.parse(MiniJson.write(mapOf("t" to text)))
        TerminalReport.expectEquals(feature, text, MiniJson.asObject(round)!!["t"])
        TerminalReport.expectEquals(feature, "A", MiniJson.parse("\"\\u0041\""))
    }

    @Test
    fun rejectsMalformedInput() = TerminalReport.case(feature, "MiniJson rejects malformed input") {
        for (bad in listOf("", "{", "{\"a\":}", "[1,]", "nul", "{} x", "\"abc")) {
            val failed = try {
                MiniJson.parse(bad)
                false
            } catch (failure: MiniJsonException) {
                true
            }
            TerminalReport.expectTrue(feature, failed, "must reject <$bad>")
        }
    }

    @Test
    fun tokenCodecRoundTrips() = TerminalReport.case(feature, "TokenCodec round trip") {
        val tokens = AccountTokens("a", "r", 123L)
        TerminalReport.expectEquals(feature, tokens, TokenCodec.decode(TokenCodec.encode(tokens)))
        val bare = AccountTokens("a", null, null)
        TerminalReport.expectEquals(feature, bare, TokenCodec.decode(TokenCodec.encode(bare)))
        TerminalReport.expectTrue(feature, TokenCodec.decode("{\"access\":\"\"}") == null, "blank access is no session")
    }

    @Test
    fun expiryStateUsesA30SecondSkew() = TerminalReport.case(feature, "AccountTokens expiry state") {
        val now = 1_000L
        TerminalReport.expectEquals(feature, TokenExpiry.UNKNOWN, AccountTokens("a").expiryState(now))
        TerminalReport.expectEquals(feature, TokenExpiry.VALID, AccountTokens("a", "r", now + 31).expiryState(now))
        TerminalReport.expectEquals(feature, TokenExpiry.EXPIRED, AccountTokens("a", "r", now + 30).expiryState(now))
        TerminalReport.expectEquals(feature, TokenExpiry.EXPIRED, AccountTokens("a", "r", now - 5).expiryState(now))
    }

    @Test
    fun supabaseConfigNeedsUrlAndKey() = TerminalReport.case(feature, "SupabaseConfig") {
        TerminalReport.expectTrue(feature, SupabaseConfig.fromBuildValues("", "k") == null, "blank url")
        TerminalReport.expectTrue(feature, SupabaseConfig.fromBuildValues("http://h", " ") == null, "blank key")
        TerminalReport.expectTrue(feature, SupabaseConfig.fromBuildValues("h:1", "k") == null, "no scheme")
        val config = SupabaseConfig.fromBuildValues(" http://10.0.2.2:54321/ ", " key ")!!
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/auth/v1/x", config.urlFor("/auth/v1/x"))
        TerminalReport.expectEquals(feature, "key", config.anonKey)
    }
}
