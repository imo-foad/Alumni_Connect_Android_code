package com.example.alumni_connect_ai_redesign.core.network

import java.net.HttpURLConnection
import java.net.URL

class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: String?,
    /** جسم ثنائي (رفع ملف). لو موجود بيتبعت بدل [body]. */
    val bodyBytes: ByteArray? = null
)

/** [headers] بأسماء lowercase. */
class HttpResponse(
    val status: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap()
)

/**
 * النقل الخام. بيرمي IOException لو الشبكة فشلت (بيتحوّل لخطأ تطبيق في
 * `apiCall`). بيتنفّذ دايماً جوه `Dispatchers.IO`.
 */
interface HttpTransport {
    fun execute(request: HttpRequest): HttpResponse
}

class UrlConnectionTransport(private val timeoutMillis: Int = 15_000) : HttpTransport {

    override fun execute(request: HttpRequest): HttpResponse {
        val connection = URL(request.url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = request.method
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.instanceFollowRedirects = false
            request.headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            val payload = request.bodyBytes ?: request.body?.toByteArray(Charsets.UTF_8)
            if (payload != null) {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(payload.size)
                connection.outputStream.use { it.write(payload) }
            }
            val status = connection.responseCode
            val stream = if (status >= 400) connection.errorStream else connection.inputStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val headers = HashMap<String, String>()
            for ((name, values) in connection.headerFields) {
                if (name != null) headers[name.lowercase()] = values.joinToString(",")
            }
            return HttpResponse(status, text, headers)
        } finally {
            connection.disconnect()
        }
    }
}
