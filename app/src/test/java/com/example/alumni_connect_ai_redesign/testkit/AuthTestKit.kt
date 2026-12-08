package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.network.HttpRequest
import com.example.alumni_connect_ai_redesign.core.network.HttpResponse
import com.example.alumni_connect_ai_redesign.core.network.HttpTransport
import com.example.alumni_connect_ai_redesign.core.security.TokenStore
import com.example.alumni_connect_ai_redesign.data.session.TokenRefresher
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import java.io.IOException

class FixedClock(var seconds: Long = 1_000_000L) : AppClock {
    override fun nowEpochSeconds(): Long = seconds
}

class InMemoryTokenStore(var stored: AccountTokens? = null) : TokenStore {
    var failReads = false
    var failWrites = false
    var clearCount = 0
    var writeCount = 0

    override fun read(): AccountTokens? {
        if (failReads) throw IllegalStateException("unreadable")
        return stored
    }

    override fun write(tokens: AccountTokens) {
        if (failWrites) throw com.example.alumni_connect_ai_redesign.core.security.SecureStorageException("disk")
        writeCount++
        stored = tokens
    }

    override fun clear() {
        clearCount++
        stored = null
    }
}

/** نقل مبرمج: كل نداء بياخد الرد التالي، وبنسجّل كل طلب اتبعت. */
class ScriptedTransport : HttpTransport {
    val requests = mutableListOf<HttpRequest>()
    private val script = ArrayDeque<() -> HttpResponse>()

    fun respond(status: Int, body: String, headers: Map<String, String> = emptyMap()): ScriptedTransport {
        script.addLast { HttpResponse(status, body, headers) }
        return this
    }

    fun fail(failure: IOException): ScriptedTransport {
        script.addLast { throw failure }
        return this
    }

    override fun execute(request: HttpRequest): HttpResponse {
        requests += request
        val next = script.removeFirstOrNull()
            ?: throw AssertionError("no scripted response left for " + request.url)
        return next()
    }
}

/** مجدِّد مبرمج. [gate] لو موجود بيوقف التجديد لحد ما الاختبار يفتحه. */
class ScriptedRefresher(
    private val outcome: () -> AppResult<AccountTokens>
) : TokenRefresher {
    var calls = 0
    var gate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override suspend fun refresh(refreshToken: String): AppResult<AccountTokens> {
        calls++
        gate?.await()
        return outcome()
    }
}
