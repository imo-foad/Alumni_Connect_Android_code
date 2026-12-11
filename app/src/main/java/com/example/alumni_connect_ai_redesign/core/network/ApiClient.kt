package com.example.alumni_connect_ai_redesign.core.network

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import java.net.URLEncoder
import com.example.alumni_connect_ai_redesign.core.json.MiniJsonException
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure

/** مين بيوقّع النداء. */
sealed interface ApiAuth {
    /** نداء عام (تسجيل الدخول، التسجيل): ما بنبعتش أي Authorization. */
    data object None : ApiAuth

    /** نداء محمي بتوكن الجلسة. لو مفيش توكن صالح: Unauthorized من غير ما نبعت حاجة. */
    data object Session : ApiAuth

    /** توكن صريح (مثلاً finalize-registration قبل ما الجلسة تتحفظ). */
    data class Bearer(val token: String) : ApiAuth
}

/**
 * عميل Supabase الوحيد. `apikey` على كل نداء. أي رد مش 2xx بيتحوّل لـ
 * [TransportFailure] وبعدين `apiCall` بيحوّله لـ `AppError`.
 */
class ApiClient(
    private val config: SupabaseConfig,
    private val transport: HttpTransport,
    private val sessionToken: suspend () -> String?
) {

    /** بيرجّع الـ JSON المقروء (أو null لو الرد فاضي). */
    suspend fun post(
        path: String,
        body: Map<String, Any?>,
        auth: ApiAuth = ApiAuth.None,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? = request("POST", path, body, auth, extraHeaders)

    /** قراءة PostgREST. [query] بيتشفّر هنا، فمتبعتش قيم مشفّرة. */
    suspend fun get(
        path: String,
        query: Map<String, String> = emptyMap(),
        auth: ApiAuth = ApiAuth.Session
    ): Any? = request("GET", path + queryString(query), null, auth, emptyMap())

    /** حذف PostgREST. لازم [query] فيه فلتر دايماً. */
    suspend fun delete(
        path: String,
        query: Map<String, String>,
        auth: ApiAuth = ApiAuth.Session
    ): Any? = request("DELETE", path + queryString(query), null, auth, emptyMap())

    suspend fun patch(
        path: String,
        query: Map<String, String>,
        body: Map<String, Any?>,
        auth: ApiAuth = ApiAuth.Session,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? = request("PATCH", path + queryString(query), body, auth, extraHeaders)

    /** رفع ملف ثنائي (Storage). [contentType] بيحل محل `application/json`. */
    suspend fun upload(
        path: String,
        bytes: ByteArray,
        contentType: String,
        auth: ApiAuth = ApiAuth.Session,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? = request("POST", path, null, auth, extraHeaders + ("Content-Type" to contentType), bytes)

    /** Absolute URL for a backend path (used to build the signed Storage link). */
    fun urlFor(path: String): String = config.urlFor(path)

    private fun queryString(query: Map<String, String>): String {
        if (query.isEmpty()) return ""
        return "?" + query.entries.joinToString("&") { (name, value) ->
            URLEncoder.encode(name, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8")
        }
    }

    private suspend fun request(
        method: String,
        path: String,
        body: Map<String, Any?>?,
        auth: ApiAuth,
        extraHeaders: Map<String, String>,
        bodyBytes: ByteArray? = null
    ): Any? {
        val headers = linkedMapOf(
            "apikey" to config.anonKey,
            "Content-Type" to "application/json",
            "Accept" to "application/json"
        )
        headers.putAll(extraHeaders)
        when (auth) {
            ApiAuth.None -> Unit
            is ApiAuth.Bearer -> headers["Authorization"] = "Bearer " + auth.token
            ApiAuth.Session -> {
                val token = sessionToken() ?: throw TransportFailure(TransportError.Unauthorized)
                headers["Authorization"] = "Bearer $token"
            }
        }
        val response = transport.execute(
            HttpRequest(method, config.urlFor(path), headers, body?.let { MiniJson.write(it) }, bodyBytes)
        )
        if (response.status in 200..299) {
            if (response.body.isBlank()) return null
            return try {
                MiniJson.parse(response.body)
            } catch (failure: MiniJsonException) {
                throw TransportFailure(TransportError.Parse)
            }
        }
        throw TransportFailure(failureFor(response))
    }

    private val SQLSTATE_CUSTOM = Regex("PT\\d{3}")

    private fun failureFor(response: HttpResponse): TransportError {
        val parsed = try {
            MiniJson.asObject(MiniJson.parse(response.body))
        } catch (failure: MiniJsonException) {
            null
        }
        val rawCode = (parsed?.get("error_code") as? String)
            ?: (parsed?.get("error") as? String)
            ?: (parsed?.get("code") as? String)
        // PostgREST بيحط كود SQLSTATE المخصص (PT404، PT422...) في code، والكود الحقيقي
        // (CV_REQUIRED، NOT_ELIGIBLE...) في message.
        val code = if (rawCode != null && SQLSTATE_CUSTOM.matches(rawCode)) {
            (parsed?.get("message") as? String)?.takeIf { it.isNotBlank() } ?: rawCode
        } else {
            rawCode
        }
        val retryAfter = response.headers["retry-after"]?.trim()?.toLongOrNull()
            ?: MiniJson.asLong(parsed?.get("retry_after_seconds"))
        return when (response.status) {
            401 -> TransportError.Unauthorized
            403 -> TransportError.Forbidden(code)
            404 -> TransportError.NotFound(code)
            408 -> TransportError.Timeout
            409 -> TransportError.Conflict(code)
            429 -> TransportError.RateLimited(retryAfter, code)
            in 500..599 -> TransportError.Server(response.status, code)
            else -> TransportError.Validation(code)
        }
    }
}
