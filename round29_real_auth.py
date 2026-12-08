#!/usr/bin/env python3
"""
Round 29: real sign-in + real identities against local Supabase.

Run from the project root (the folder that contains `app/`):
    python3 round29_real_auth.py

Idempotent: new files are rewritten with the same content, patches to existing
files are skipped when already applied. Static analysis only, nothing compiled.
No new dependencies: HttpURLConnection + a small in-house JSON reader/writer.
"""
import os
import sys

P = "com.example.alumni_connect_ai_redesign"
MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

if not os.path.isdir("app/src/main"):
    sys.exit("run this from the project root (the folder that contains app/)")

changed = []


def put(path, content):
    content = content.lstrip("\n")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if os.path.exists(path) and open(path, encoding="utf-8").read() == content:
        print("same     " + path)
        return
    open(path, "w", encoding="utf-8").write(content)
    changed.append(path)
    print("wrote    " + path)


def patch(path, marker, pairs, append=None):
    if not os.path.exists(path):
        print("MISSING  " + path + "  (skipped)")
        return
    text = open(path, encoding="utf-8").read()
    if marker in text:
        print("already  " + path)
        return
    for old, new in pairs:
        if old not in text:
            sys.exit("PATCH FAILED: anchor not found in " + path + ":\n" + old)
        text = text.replace(old, new, 1)
    if append:
        text = text.rstrip("\n") + "\n" + append
    open(path, "w", encoding="utf-8").write(text)
    changed.append(path)
    print("patched  " + path)


# ----------------------------------------------------------------- domain/core
put(MAIN + "/core/common/AppClock.kt", r'''
package com.example.alumni_connect_ai_redesign.core.common

/** مصدر الوقت. بنحقنه عشان صلاحية التوكن تتجرب في الاختبارات بوقت ثابت. */
interface AppClock {
    fun nowEpochSeconds(): Long
}

class SystemAppClock : AppClock {
    override fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1_000L
}
''')

patch(
    MAIN + "/domain/model/AccountTokens.kt",
    "expiryState",
    [(
        "    fun hasRefreshToken(): Boolean = !refreshToken.isNullOrBlank()\n",
        "    fun hasRefreshToken(): Boolean = !refreshToken.isNullOrBlank()\n"
        "\n"
        "    /** صلاحية التوكن بالنسبة للوقت الحالي، بهامش [EXPIRY_SKEW_SECONDS] ثانية. */\n"
        "    fun expiryState(nowEpochSeconds: Long): TokenExpiry {\n"
        "        val expiresAt = expiresAtEpochSeconds ?: return TokenExpiry.UNKNOWN\n"
        "        return if (nowEpochSeconds + EXPIRY_SKEW_SECONDS >= expiresAt) {\n"
        "            TokenExpiry.EXPIRED\n"
        "        } else {\n"
        "            TokenExpiry.VALID\n"
        "        }\n"
        "    }\n"
        "\n"
        "    companion object {\n"
        "        const val EXPIRY_SKEW_SECONDS: Long = 30L\n"
        "    }\n",
    )],
    append="\n/** UNKNOWN = السيرفر ما بعتش وقت انتهاء، فبنعتبره صالح لحد ما يرفضه. */\n"
           "enum class TokenExpiry { VALID, EXPIRED, UNKNOWN }\n",
)

put(MAIN + "/core/json/MiniJson.kt", r'''
package com.example.alumni_connect_ai_redesign.core.json

class MiniJsonException(message: String) : Exception(message)

/**
 * قارئ/كاتب JSON صغير بدل مكتبة جديدة (مفيش kotlinx-serialization ولا Moshi).
 *
 * القراءة بترجّع: Map / List / String / Long / Double / Boolean / null.
 * الكتابة بتقبل نفس الأنواع. الهدف إن طبقة الشبكة تفضل من غير اعتمادية جديدة،
 * ولما نقرر نضيف مكتبة بنبدّل [MiniJson] بس.
 */
object MiniJson {

    fun parse(text: String): Any? {
        val reader = Reader(text)
        reader.skipWhitespace()
        val value = reader.readValue()
        reader.skipWhitespace()
        if (!reader.atEnd()) reader.fail("trailing characters")
        return value
    }

    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    fun asObject(value: Any?): Map<String, Any?>? =
        (value as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value }

    fun asList(value: Any?): List<Any?>? = (value as? List<*>)?.map { it }

    fun asLong(value: Any?): Long? = when (value) {
        is Long -> value
        is Double -> value.toLong()
        else -> null
    }

    private fun append(out: StringBuilder, value: Any?) {
        when (value) {
            null -> out.append("null")
            is Boolean -> out.append(value.toString())
            is Number -> out.append(value.toString())
            is String -> quote(out, value)
            is Map<*, *> -> {
                out.append('{')
                var first = true
                for ((key, item) in value) {
                    if (!first) out.append(',')
                    first = false
                    quote(out, key.toString())
                    out.append(':')
                    append(out, item)
                }
                out.append('}')
            }
            is List<*> -> {
                out.append('[')
                value.forEachIndexed { index, item ->
                    if (index > 0) out.append(',')
                    append(out, item)
                }
                out.append(']')
            }
            else -> quote(out, value.toString())
        }
    }

    private fun quote(out: StringBuilder, text: String) {
        out.append('"')
        for (c in text) {
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '\t' -> out.append("\\t")
                c < ' ' -> out.append("\\u%04x".format(c.code))
                else -> out.append(c)
            }
        }
        out.append('"')
    }

    private class Reader(private val s: String) {
        private var pos = 0

        fun atEnd(): Boolean = pos >= s.length

        fun fail(message: String): Nothing = throw MiniJsonException("$message at $pos")

        fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        private fun peek(): Char {
            if (pos >= s.length) fail("unexpected end")
            return s[pos]
        }

        private fun next(): Char {
            val c = peek()
            pos++
            return c
        }

        fun readValue(): Any? {
            skipWhitespace()
            val c = peek()
            return when {
                c == '{' -> readObject()
                c == '[' -> readArray()
                c == '"' -> readString()
                c == 't' -> literal("true", true)
                c == 'f' -> literal("false", false)
                c == 'n' -> literal("null", null)
                c == '-' || c.isDigit() -> readNumber()
                else -> fail("unexpected '$c'")
            }
        }

        private fun literal(word: String, value: Any?): Any? {
            if (!s.startsWith(word, pos)) fail("bad literal")
            pos += word.length
            return value
        }

        private fun readObject(): Map<String, Any?> {
            pos++
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') fail("expected key")
                val key = readString()
                skipWhitespace()
                if (next() != ':') fail("expected ':'")
                map[key] = readValue()
                skipWhitespace()
                when (next()) {
                    ',' -> Unit
                    '}' -> return map
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun readArray(): List<Any?> {
            pos++
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when (next()) {
                    ',' -> Unit
                    ']' -> return list
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun readString(): String {
            pos++
            val sb = StringBuilder()
            while (true) {
                val c = next()
                if (c == '"') return sb.toString()
                if (c != '\\') {
                    sb.append(c)
                    continue
                }
                when (next()) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (pos + 4 > s.length) fail("bad unicode escape")
                        val code = s.substring(pos, pos + 4).toIntOrNull(16) ?: fail("bad unicode escape")
                        pos += 4
                        sb.append(code.toChar())
                    }
                    else -> fail("bad escape")
                }
            }
        }

        private fun readNumber(): Any {
            val start = pos
            while (pos < s.length && s[pos] in "+-0123456789.eE") pos++
            val text = s.substring(start, pos)
            if (text.any { it == '.' || it == 'e' || it == 'E' }) {
                return text.toDoubleOrNull() ?: fail("bad number")
            }
            return text.toLongOrNull() ?: text.toDoubleOrNull() ?: fail("bad number")
        }
    }
}
''')

# ------------------------------------------------------------- token storage
put(MAIN + "/core/security/TokenStore.kt", r'''
package com.example.alumni_connect_ai_redesign.core.security

import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens

/**
 * تخزين التوكنات على الجهاز. التنفيذ الحقيقي [KeystoreTokenStore] مشفّر؛
 * الاختبارات بتستخدم تنفيذ في الذاكرة.
 *
 * - [read]: بيرجّع null لو مفيش جلسة أو لو المخزّن اتلف (وبيمسحه).
 * - [write]: بيرمي [SecureStorageException] لو الكتابة المشفّرة فشلت.
 */
interface TokenStore {
    fun read(): AccountTokens?

    fun write(tokens: AccountTokens)

    fun clear()
}

class SecureStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)
''')

put(MAIN + "/core/security/TokenCodec.kt", r'''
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
''')

put(MAIN + "/core/security/KeystoreTokenStore.kt", r'''
package com.example.alumni_connect_ai_redesign.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * تخزين مشفّر: AES-256-GCM بمفتاح جوه AndroidKeyStore (المفتاح نفسه ما بيطلعش
 * من الجهاز)، والنص المشفّر في SharedPreferences. بدون مكتبة جديدة.
 *
 * أي قيمة مش قابلة للفك (مفتاح اتغيّر، نسخة احتياطية اترجعت، تلف) = مفيش جلسة،
 * والقيمة بتتمسح ويدخل المستخدم من جديد.
 */
class KeystoreTokenStore(context: Context) : TokenStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): AccountTokens? {
        val stored = prefs.getString(KEY_TOKENS, null) ?: return null
        return try {
            TokenCodec.decode(decrypt(stored))
        } catch (failure: Exception) {
            clear()
            null
        }
    }

    override fun write(tokens: AccountTokens) {
        try {
            val encrypted = encrypt(TokenCodec.encode(tokens))
            if (!prefs.edit().putString(KEY_TOKENS, encrypted).commit()) {
                throw SecureStorageException("could not persist the session")
            }
        } catch (failure: SecureStorageException) {
            throw failure
        } catch (failure: Exception) {
            throw SecureStorageException("could not encrypt the session", failure)
        }
    }

    override fun clear() {
        prefs.edit().remove(KEY_TOKENS).commit()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        return String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES), Charsets.UTF_8)
    }

    companion object {
        /** اسم الملف مذكور في backup_rules و data_extraction_rules (مستبعد من النسخ الاحتياطي). */
        const val PREFS_NAME = "alumni_session"
        private const val KEY_TOKENS = "tokens"
        private const val KEY_ALIAS = "alumni_connect_session_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }
}
''')

# ------------------------------------------------------------------- network
put(MAIN + "/core/network/SupabaseConfig.kt", r'''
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
''')

put(MAIN + "/core/network/HttpTransport.kt", r'''
package com.example.alumni_connect_ai_redesign.core.network

import java.net.HttpURLConnection
import java.net.URL

class HttpRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String>,
    val body: String?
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
            val body = request.body
            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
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
''')

put(MAIN + "/core/network/ApiClient.kt", r'''
package com.example.alumni_connect_ai_redesign.core.network

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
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
    suspend fun post(path: String, body: Map<String, Any?>, auth: ApiAuth = ApiAuth.None): Any? {
        val headers = linkedMapOf(
            "apikey" to config.anonKey,
            "Content-Type" to "application/json",
            "Accept" to "application/json"
        )
        when (auth) {
            ApiAuth.None -> Unit
            is ApiAuth.Bearer -> headers["Authorization"] = "Bearer " + auth.token
            ApiAuth.Session -> {
                val token = sessionToken() ?: throw TransportFailure(TransportError.Unauthorized)
                headers["Authorization"] = "Bearer $token"
            }
        }
        val response = transport.execute(
            HttpRequest("POST", config.urlFor(path), headers, MiniJson.write(body))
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

    private fun failureFor(response: HttpResponse): TransportError {
        val parsed = try {
            MiniJson.asObject(MiniJson.parse(response.body))
        } catch (failure: MiniJsonException) {
            null
        }
        val code = (parsed?.get("error_code") as? String)
            ?: (parsed?.get("error") as? String)
            ?: (parsed?.get("code") as? String)
        val retryAfter = response.headers["retry-after"]?.trim()?.toLongOrNull()
            ?: MiniJson.asLong(parsed?.get("retry_after_seconds"))
        return when (response.status) {
            401 -> TransportError.Unauthorized
            403 -> TransportError.Forbidden(code)
            404 -> TransportError.NotFound(code)
            408 -> TransportError.Timeout
            409 -> TransportError.Conflict(code)
            429 -> TransportError.RateLimited(retryAfter)
            in 500..599 -> TransportError.Server(response.status)
            else -> TransportError.Validation(code)
        }
    }
}
''')

# ------------------------------------------------------------------ data layer
put(MAIN + "/data/remote/dto/AuthDtos.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote.dto

import com.example.alumni_connect_ai_redesign.core.json.MiniJson

/** رد `auth/v1/token`. كل الحقول nullable: الـ mapper هو اللي بيحكم على الصلاحية. */
data class AuthSessionDto(
    val access_token: String?,
    val refresh_token: String?,
    val expires_in: Long?,
    val expires_at: Long?,
    /** موجود = لازم finalize-registration قبل حفظ الجلسة. */
    val registration_synthetic_digest: String?
)

/** صف من `rpc/list_my_identities`. مفيش id ولا برنامج ولا is_active من السيرفر. */
data class RemoteIdentityDto(
    val identity_type: String?,
    val status: String?,
    val verification_source: String?,
    val verified_at: String?
)

/** قراءة الـ JSON العام لـ DTOs. بترجّع null لو الشكل مش المتوقع. */
object AuthDtoParser {

    fun session(json: Any?): AuthSessionDto? {
        val root = MiniJson.asObject(json) ?: return null
        val appMetadata = MiniJson.asObject(MiniJson.asObject(root["user"])?.get("app_metadata"))
        return AuthSessionDto(
            access_token = root["access_token"] as? String,
            refresh_token = root["refresh_token"] as? String,
            expires_in = MiniJson.asLong(root["expires_in"]),
            expires_at = MiniJson.asLong(root["expires_at"]),
            registration_synthetic_digest = appMetadata?.get("registration_synthetic_digest") as? String
        )
    }

    fun identities(json: Any?): List<RemoteIdentityDto>? {
        val rows = MiniJson.asList(json) ?: return null
        return rows.map { row ->
            val item = MiniJson.asObject(row) ?: return null
            RemoteIdentityDto(
                identity_type = item["identity_type"] as? String,
                status = item["status"] as? String,
                verification_source = item["verification_source"] as? String,
                verified_at = item["verified_at"] as? String
            )
        }
    }
}
''')

put(MAIN + "/data/mapper/AuthMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthSessionDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RemoteIdentityDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityNote
import com.example.alumni_connect_ai_redesign.domain.model.IdentityPermission

/** التحويل الوحيد من ردود Supabase لنماذج الدومين. */
object AuthMapper {

    /** null لو الرد ناقص توكن الوصول أو توكن التجديد (= رد مش سليم). */
    fun toTokens(dto: AuthSessionDto, nowEpochSeconds: Long): AccountTokens? {
        val access = dto.access_token?.takeIf { it.isNotBlank() } ?: return null
        val refresh = dto.refresh_token?.takeIf { it.isNotBlank() } ?: return null
        val expiresAt = dto.expires_at ?: dto.expires_in?.let { nowEpochSeconds + it }
        return AccountTokens(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSeconds = expiresAt
        )
    }

    /**
     * الهويات الموثّقة بس (VERIFIED) ومن الأنواع اللي السيرفر بيرجّعها
     * (طالب/خريج/هيئة تدريس). أي نوع أو حالة غير معروفة بتتجاهل، ومحدش بيتخمّن
     * دوره من البريد. الهوية `isActive = false`؛ التفعيل قرار الجهاز.
     */
    fun toIdentities(dtos: List<RemoteIdentityDto>): List<Identity> =
        dtos.filter { it.status == STATUS_VERIFIED }
            .mapNotNull { dto -> kindOf(dto.identity_type)?.let { kind -> toIdentity(kind, dto) } }
            .distinctBy { it.kind }

    private fun kindOf(type: String?): IdentityKind? = when (type) {
        "STUDENT" -> IdentityKind.STUDENT
        "GRADUATE" -> IdentityKind.GRADUATE
        "FACULTY" -> IdentityKind.FACULTY
        else -> null
    }

    private fun toIdentity(kind: IdentityKind, dto: RemoteIdentityDto): Identity = Identity(
        id = idFor(kind),
        kind = kind,
        // السيرفر ما بيرجّعش البرنامج الدراسي.
        program = "",
        verifiedAtEpochMillis = dto.verified_at?.let { Iso8601.parseMillisOrNull(it) } ?: 0L,
        isActive = false,
        permissions = when (kind) {
            IdentityKind.GRADUATE -> listOf(
                IdentityPermission.VIEW_OPPORTUNITIES,
                IdentityPermission.APPLY,
                IdentityPermission.RECOMMENDATIONS
            )
            IdentityKind.STUDENT -> listOf(
                IdentityPermission.VIEW_OPPORTUNITIES,
                IdentityPermission.TRAINING
            )
            else -> listOf(IdentityPermission.VIEW_OPPORTUNITIES)
        },
        note = if (kind == IdentityKind.STUDENT) IdentityNote.NO_NEW_ACCOUNT else null,
        avatarInitial = when (kind) {
            IdentityKind.GRADUATE -> "خ"
            IdentityKind.STUDENT -> "ط"
            else -> "م"
        },
        avatarTint = if (kind == IdentityKind.STUDENT) 0xFFE2DACA else null
    )

    fun idFor(kind: IdentityKind): String = "identity-" + kind.name.lowercase()

    private const val STATUS_VERIFIED = "VERIFIED"
}
''')

put(MAIN + "/data/remote/AuthRejection.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.error.AppError

/**
 * GoTrue بيرد بـ 400 + كود لما بيرفض البيانات. الكودات دي معناها "الجلسة أو
 * البيانات مرفوضة" فبنحوّلها لـ [AppError.Unauthorized] (اللي شاشة الدخول
 * بتعرضه كـ "بيانات غلط" والجلسة بتتمسح بسببه).
 */
private val REJECTION_CODES = setOf(
    "invalid_credentials",
    "invalid_grant",
    "refresh_token_not_found",
    "refresh_token_already_used"
)

fun AppError.asAuthRejection(): AppError {
    if (this is AppError.Validation) {
        val rejected = code
        if (rejected != null && rejected in REJECTION_CODES) return AppError.Unauthorized
    }
    return this
}
''')

put(MAIN + "/data/session/TokenRefresher.kt", r'''
package com.example.alumni_connect_ai_redesign.data.session

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.asAuthRejection
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens

/** تجديد التوكن. الفشل المرفوض نهائياً = [AppError.Unauthorized]؛ أي فشل تاني مؤقت. */
interface TokenRefresher {
    suspend fun refresh(refreshToken: String): AppResult<AccountTokens>
}

class SupabaseTokenRefresher(
    private val api: ApiClient,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers
) : TokenRefresher {

    override suspend fun refresh(refreshToken: String): AppResult<AccountTokens> {
        val raw = apiCall(dispatchers) {
            api.post(REFRESH_PATH, mapOf("refresh_token" to refreshToken))
        }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error.asAuthRejection())
            is AppResult.Success -> raw.value
        }
        val tokens = AuthDtoParser.session(json)?.let { AuthMapper.toTokens(it, clock.nowEpochSeconds()) }
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(tokens)
    }

    private companion object {
        const val REFRESH_PATH = "auth/v1/token?grant_type=refresh_token"
    }
}
''')

put(MAIN + "/data/session/DefaultSessionRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.session

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.security.SecureStorageException
import com.example.alumni_connect_ai_redesign.core.security.TokenStore
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.domain.model.TokenExpiry
import com.example.alumni_connect_ai_redesign.domain.model.tokensOrNull
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * الجلسة الحقيقية: تخزين مشفّر + تجديد تلقائي.
 *
 * - التجديد single-flight: [Mutex] واحد، ولو نداءين طلبوا توكن منتهي مع بعض
 *   بيحصل تجديد واحد والتاني بياخد النتيجة.
 * - نجاح التجديد بيبدّل زوج التوكنات كله.
 * - رفض نهائي (Unauthorized، أو Forbidden `ACCOUNT_UNAVAILABLE`) = مسح الجلسة.
 * - خطأ شبكة أو سيرفر = الزوج المخزّن يفضل، والحالة `RefreshRequired`.
 * - تسجيل الخروج محلي فقط: مفيش نداء سيرفر.
 * - [onCleared] بيتنادى بعد أي مسح (عشان كاش الهويات يتصفّر).
 */
class DefaultSessionRepository(
    private val store: TokenStore,
    private val clock: AppClock,
    private val refresher: TokenRefresher,
    private val dispatchers: AppDispatchers,
    private val onCleared: () -> Unit = {}
) : SessionRepository {

    private val mutableState = MutableStateFlow<SessionState>(SessionState.SignedOut)
    override val state: StateFlow<SessionState> = mutableState.asStateFlow()

    private val lock = Mutex()

    override suspend fun restore() {
        lock.withLock {
            val stored = try {
                withContext(dispatchers.io) { store.read() }
            } catch (failure: Exception) {
                // جلسة غير مقروءة = مفيش جلسة.
                clearLocked()
                return
            }
            if (stored == null) {
                mutableState.value = SessionState.SignedOut
                return
            }
            if (stored.expiryState(clock.nowEpochSeconds()) == TokenExpiry.EXPIRED) {
                refreshLocked(stored)
            } else {
                mutableState.value = SessionState.Authenticated(stored)
            }
        }
    }

    override suspend fun save(tokens: AccountTokens) {
        lock.withLock {
            // لو الكتابة فشلت بيطلع SecureStorageException والحالة ما بتتغيّرش.
            withContext(dispatchers.io) { store.write(tokens) }
            mutableState.value = SessionState.Authenticated(tokens)
        }
    }

    override suspend fun clear() {
        lock.withLock { clearLocked() }
    }

    override suspend fun currentAccessToken(): String? {
        usableToken()?.let { return it }
        return lock.withLock {
            // نداء تاني ممكن يكون جدّد وإحنا مستنيين الـ lock.
            usableToken() ?: mutableState.value.tokensOrNull()?.let { refreshLocked(it)?.accessToken }
        }
    }

    private fun usableToken(): String? {
        val current = mutableState.value as? SessionState.Authenticated ?: return null
        if (current.tokens.expiryState(clock.nowEpochSeconds()) == TokenExpiry.EXPIRED) return null
        return current.tokens.accessToken.takeIf { it.isNotBlank() }
    }

    private suspend fun refreshLocked(stale: AccountTokens): AccountTokens? {
        val refreshToken = stale.refreshToken?.takeIf { it.isNotBlank() }
        if (refreshToken == null) {
            clearLocked()
            return null
        }
        return when (val result = refresher.refresh(refreshToken)) {
            is AppResult.Success -> {
                val fresh = result.value
                try {
                    withContext(dispatchers.io) { store.write(fresh) }
                } catch (failure: SecureStorageException) {
                    // الزوج القديم اتحرق على السيرفر، فبنكمّل بالجديد في الذاكرة بس.
                }
                mutableState.value = SessionState.Authenticated(fresh)
                fresh
            }

            is AppResult.Failure -> {
                if (isFinalRejection(result.error)) {
                    clearLocked()
                } else {
                    mutableState.value = SessionState.RefreshRequired(stale)
                }
                null
            }
        }
    }

    private fun isFinalRejection(error: AppError): Boolean =
        error == AppError.Unauthorized ||
            (error is AppError.Forbidden && error.code == ACCOUNT_UNAVAILABLE)

    private suspend fun clearLocked() {
        try {
            withContext(dispatchers.io) { store.clear() }
        } catch (failure: Exception) {
            // المسح من الذاكرة كفاية؛ الجلسة مش هتتقرا تاني.
        }
        mutableState.value = SessionState.SignedOut
        onCleared()
    }

    private companion object {
        const val ACCOUNT_UNAVAILABLE = "ACCOUNT_UNAVAILABLE"
    }
}
''')

put(MAIN + "/data/repository/RealAuthRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.asAuthRejection
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository

/**
 * تسجيل الدخول الحقيقي على Supabase (GoTrue password grant).
 *
 * - البريد: `{email, password}`. غير كده: الرقم بيتحوّل E.164 ويتبعت `{phone, password}`.
 * - مفيش Authorization على نداء الدخول، و`apikey` بس.
 * - لو الرد فيه `registration_synthetic_digest` بننادي finalize-registration
 *   بتوكن صريح، ومش بنرجّع التوكنات (يعني الـ ViewModel مش هيحفظها) إلا لو نجح.
 * - الحفظ بيعمله `LoginViewModel` عبر `SessionRepository.save`.
 * - التسجيل والتحقق وإعادة الإرسال لسه على [delegate] (الوهمي) في الجولة دي.
 */
class RealAuthRepository(
    private val api: ApiClient,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers,
    private val delegate: AuthRepository
) : AuthRepository {

    override suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens> {
        val trimmed = identifier.trim()
        val body: Map<String, Any?> = if (trimmed.contains('@')) {
            mapOf("email" to trimmed, "password" to password)
        } else {
            mapOf("phone" to toE164(trimmed), "password" to password)
        }

        val raw = apiCall(dispatchers) { api.post(PASSWORD_GRANT_PATH, body) }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error.asAuthRejection())
            is AppResult.Success -> raw.value
        }

        val dto = AuthDtoParser.session(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        val tokens = AuthMapper.toTokens(dto, clock.nowEpochSeconds())
            ?: return AppResult.Failure(AppError.MalformedResponse)

        if (dto.registration_synthetic_digest != null) {
            val finalized = apiCall(dispatchers) {
                api.post(FINALIZE_PATH, emptyMap(), ApiAuth.Bearer(tokens.accessToken))
            }
            if (finalized is AppResult.Failure) return AppResult.Failure(finalized.error)
        }
        return AppResult.Success(tokens)
    }

    override suspend fun register(request: RegisterRequest): AppResult<Unit> =
        delegate.register(request)

    override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> =
        delegate.checkEmailVerification(email)

    override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> =
        delegate.resendVerificationEmail(email)

    companion object {
        const val PASSWORD_GRANT_PATH = "auth/v1/token?grant_type=password"
        const val FINALIZE_PATH = "functions/v1/finalize-registration"

        /** `01012345678` ← `+201012345678`. اللي بادئ بـ + أو 00 بيتحافظ عليه. */
        fun toE164(raw: String): String {
            val digits = raw.filter { it.isDigit() || it == '+' }
            return when {
                digits.startsWith("+") -> digits
                digits.startsWith("00") -> "+" + digits.drop(2)
                digits.startsWith("0") -> "+20" + digits.drop(1)
                digits.startsWith("20") -> "+$digits"
                else -> "+$digits"
            }
        }
    }
}
''')

put(MAIN + "/data/repository/RealIdentityRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.AuthMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.AuthDtoParser
import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.repository.AccountEntryRepository
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository

/**
 * الهويات الحقيقية من `rpc/list_my_identities`.
 *
 * السيرفر بيرجّع النوع والحالة بس. مفيش id ولا برنامج ولا هوية نشطة ولا endpoint
 * للتفعيل، فالهوية النشطة قرار محلي على الجهاز:
 * - هوية موثّقة واحدة = هي النشطة.
 * - أكتر من واحدة = مفيش نشطة لحد ما المستخدم يختار ([activateIdentity]).
 * - [reset] بيتنادى عند تسجيل الخروج.
 */
class RealIdentityRepository(
    private val api: ApiClient,
    private val dispatchers: AppDispatchers
) : IdentityRepository, AccountEntryRepository {

    @Volatile
    private var activeId: String? = null

    fun reset() {
        activeId = null
    }

    override suspend fun loadIdentities(): AppResult<List<Identity>> = fetch().let { result ->
        when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(withActive(result.value))
        }
    }

    override suspend fun activateIdentity(identityId: String): AppResult<List<Identity>> {
        val fetched = fetch()
        if (fetched is AppResult.Failure) return fetched
        val identities = (fetched as AppResult.Success).value
        if (identities.none { it.id == identityId }) {
            return AppResult.Failure(AppError.Validation(code = IDENTITY_NOT_FOUND_CODE))
        }
        activeId = identityId
        return AppResult.Success(withActive(identities))
    }

    override suspend fun loadAccountIdentities(): AppResult<AccountIdentities> {
        val fetched = fetch()
        if (fetched is AppResult.Failure) return fetched
        val identities = withActive((fetched as AppResult.Success).value)
        return AppResult.Success(
            AccountIdentities(
                identities = identities,
                defaultIdentityId = identities.firstOrNull { it.isActive }?.id
            )
        )
    }

    private suspend fun fetch(): AppResult<List<Identity>> {
        val raw = apiCall(dispatchers) { api.post(LIST_PATH, emptyMap(), ApiAuth.Session) }
        val json = when (raw) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val rows = AuthDtoParser.identities(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(AuthMapper.toIdentities(rows))
    }

    private fun withActive(identities: List<Identity>): List<Identity> {
        val chosen = when {
            identities.size == 1 -> identities.first().id
            else -> identities.firstOrNull { it.id == activeId }?.id
        }
        return identities.map { it.copy(isActive = it.id == chosen) }
    }

    companion object {
        const val LIST_PATH = "rest/v1/rpc/list_my_identities"
        const val IDENTITY_NOT_FOUND_CODE = "identity_not_found"
    }
}
''')

# ------------------------------------------------------------- container switch
CONTAINER = MAIN + "/core/di/AppContainer.kt"
patch(
    CONTAINER,
    "RealAuthRepository",
    [
        (
            "import android.content.Context\n",
            "import android.content.Context\n"
            "import com.example.alumni_connect_ai_redesign.BuildConfig\n"
            "import com.example.alumni_connect_ai_redesign.core.common.AppClock\n"
            "import com.example.alumni_connect_ai_redesign.core.common.SystemAppClock\n"
            "import com.example.alumni_connect_ai_redesign.core.network.ApiClient\n"
            "import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig\n"
            "import com.example.alumni_connect_ai_redesign.core.network.UrlConnectionTransport\n"
            "import com.example.alumni_connect_ai_redesign.core.security.KeystoreTokenStore\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealIdentityRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.session.DefaultSessionRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.session.SupabaseTokenRefresher\n",
        ),
        (
            "    override val authRepository: AuthRepository by lazy {\n"
            "        FakeAuthRepository(dispatchers = dispatchers, demoAccount = demoAccount)\n"
            "    }\n"
            "\n"
            "    override val sessionRepository: SessionRepository by lazy {\n"
            "        FakeSessionRepository(dispatchers = dispatchers)\n"
            "    }\n",
            "    /**\n"
            "     * الدخول والهويات الحقيقيين على Supabase المحلي: بيشتغلوا بس لو `SUPABASE_URL`\n"
            "     * و`SUPABASE_ANON_KEY` متظبطين (BuildConfig). غير كده كل حاجة وهمية زي الأول.\n"
            "     */\n"
            "    private val supabase: SupabaseConfig? by lazy {\n"
            "        SupabaseConfig.fromBuildValues(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)\n"
            "    }\n"
            "\n"
            "    private val clock: AppClock = SystemAppClock()\n"
            "\n"
            "    private val apiClient: ApiClient by lazy {\n"
            "        ApiClient(requireNotNull(supabase), UrlConnectionTransport()) {\n"
            "            sessionRepository.currentAccessToken()\n"
            "        }\n"
            "    }\n"
            "\n"
            "    private val realIdentityRepository: RealIdentityRepository? by lazy {\n"
            "        if (supabase == null) null else RealIdentityRepository(apiClient, dispatchers)\n"
            "    }\n"
            "\n"
            "    override val authRepository: AuthRepository by lazy {\n"
            "        val fake = FakeAuthRepository(dispatchers = dispatchers, demoAccount = demoAccount)\n"
            "        if (supabase == null) fake else RealAuthRepository(apiClient, clock, dispatchers, fake)\n"
            "    }\n"
            "\n"
            "    override val sessionRepository: SessionRepository by lazy {\n"
            "        if (supabase == null) {\n"
            "            FakeSessionRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            DefaultSessionRepository(\n"
            "                store = KeystoreTokenStore(appContext),\n"
            "                clock = clock,\n"
            "                refresher = SupabaseTokenRefresher(apiClient, clock, dispatchers),\n"
            "                dispatchers = dispatchers,\n"
            "                onCleared = { realIdentityRepository?.reset() }\n"
            "            )\n"
            "        }\n"
            "    }\n",
        ),
        (
            "    override val identityRepository: IdentityRepository get() = fakeIdentityRepository\n",
            "    override val identityRepository: IdentityRepository\n"
            "        get() = realIdentityRepository ?: fakeIdentityRepository\n",
        ),
        (
            "    override val accountEntryRepository: AccountEntryRepository get() = fakeIdentityRepository\n",
            "    override val accountEntryRepository: AccountEntryRepository\n"
            "        get() = realIdentityRepository ?: fakeIdentityRepository\n",
        ),
    ],
)

# -------------------------------------------------- gradle / manifest / backup
patch(
    "app/build.gradle.kts",
    "SUPABASE_ANON_KEY",
    [
        (
            "android {\n    namespace",
            "// ---- Supabase المحلي: القيم من gradle property أو متغير بيئة أو local.properties ----\n"
            "val localProperties = java.util.Properties().apply {\n"
            "    val file = rootProject.file(\"local.properties\")\n"
            "    if (file.exists()) file.inputStream().use { load(it) }\n"
            "}\n"
            "\n"
            "fun supabaseSetting(name: String, default: String = \"\"): String =\n"
            "    (project.findProperty(name) as String?)\n"
            "        ?: System.getenv(name)\n"
            "        ?: localProperties.getProperty(name)\n"
            "        ?: default\n"
            "\n"
            "fun buildConfigString(value: String): String =\n"
            "    \"\\\"\" + value.replace(\"\\\\\", \"\\\\\\\\\").replace(\"\\\"\", \"\\\\\\\"\") + \"\\\"\"\n"
            "\n"
            "android {\n    namespace",
        ),
        (
            "        testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\"\n    }\n",
            "        testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\"\n"
            "\n"
            "        buildConfigField(\"String\", \"SUPABASE_URL\", buildConfigString(supabaseSetting(\"SUPABASE_URL\")))\n"
            "        buildConfigField(\"String\", \"SUPABASE_ANON_KEY\", buildConfigString(supabaseSetting(\"SUPABASE_ANON_KEY\")))\n"
            "    }\n",
        ),
        (
            "    buildTypes {\n        release {",
            "    buildTypes {\n"
            "        debug {\n"
            "            // الإيمولاتور بيشوف جهاز التطوير على 10.0.2.2. من غير المفتاح التطبيق بيفضل وهمي.\n"
            "            buildConfigField(\n"
            "                \"String\",\n"
            "                \"SUPABASE_URL\",\n"
            "                buildConfigString(supabaseSetting(\"SUPABASE_URL\", \"http://10.0.2.2:54321\"))\n"
            "            )\n"
            "        }\n"
            "        release {",
        ),
        (
            "    buildFeatures {\n        compose = true\n",
            "    buildFeatures {\n        compose = true\n        buildConfig = true\n",
        ),
    ],
)

patch(
    "app/src/main/AndroidManifest.xml",
    "android.permission.INTERNET",
    [(
        "    <application\n",
        "    <uses-permission android:name=\"android.permission.INTERNET\" />\n\n    <application\n",
    )],
)

if os.path.exists("app/src/debug/AndroidManifest.xml") and \
        "networkSecurityConfig" not in open("app/src/debug/AndroidManifest.xml", encoding="utf-8").read():
    print("WARNING  app/src/debug/AndroidManifest.xml already exists without networkSecurityConfig: "
          "add android:networkSecurityConfig=\"@xml/network_security_config\" to its <application> by hand")
else:
    put("app/src/debug/AndroidManifest.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- debug فقط: HTTP لـ 10.0.2.2 (Supabase المحلي). نسخة release تفضل HTTPS بس. -->
    <application android:networkSecurityConfig="@xml/network_security_config" />

</manifest>
''')
put("app/src/debug/res/xml/network_security_config.xml", r'''
<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">10.0.2.2</domain>
    </domain-config>
</network-security-config>
''')

patch(
    "app/src/main/res/xml/backup_rules.xml",
    "alumni_session",
    [("<full-backup-content>\n",
      "<full-backup-content>\n    <exclude domain=\"sharedpref\" path=\"alumni_session.xml\" />\n")],
)
patch(
    "app/src/main/res/xml/data_extraction_rules.xml",
    "alumni_session",
    [
        ("    <cloud-backup>\n",
         "    <cloud-backup>\n        <exclude domain=\"sharedpref\" path=\"alumni_session.xml\" />\n"),
        ("</data-extraction-rules>",
         "    <device-transfer>\n        <exclude domain=\"sharedpref\" path=\"alumni_session.xml\" />\n"
         "    </device-transfer>\n</data-extraction-rules>"),
    ],
)

# BuildConfig is generated by Gradle, like R: tell the dangling checker.
patch(
    "tools/checks/danglingcheck.py",
    "'BuildConfig'",
    [("GENERATED = {'R'}", "GENERATED = {'R', 'BuildConfig'}")],
)

# ------------------------------------------------------------------------ tests
put(TEST + "/testkit/AuthTestKit.kt", r'''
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
''')

put(TEST + "/domain/MiniJsonAndTokensTest.kt", r'''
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
''')

put(TEST + "/repository/ApiClientTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.runBlocking
import org.junit.Test

class ApiClientTest {

    private val feature = "ApiClient"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private fun client(transport: ScriptedTransport, token: String? = null) =
        ApiClient(config, transport) { token }

    private suspend fun errorOf(api: ApiClient): TransportError {
        val failure = runCatching { api.post("x", emptyMap()) }.exceptionOrNull()
        return (failure as TransportFailure).error
    }

    @Test
    fun apikeyOnEveryRequestAndNoBearerForPublicCalls() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "{}").respond(200, "{}").respond(200, "{}")
        val api = client(transport, token = "session-token")
        api.post("auth/v1/token", mapOf("a" to 1))
        api.post("rest/v1/rpc/x", emptyMap(), ApiAuth.Session)
        api.post("functions/v1/y", emptyMap(), ApiAuth.Bearer("explicit"))
        val (publicCall, sessionCall, explicitCall) = transport.requests
        TerminalReport.expectTrue(feature, transport.requests.all { it.headers["apikey"] == "anon-key" }, "apikey")
        TerminalReport.step(feature, "apikey on all three requests")
        TerminalReport.expectTrue(feature, "Authorization" !in publicCall.headers, "public call has no Authorization")
        TerminalReport.expectEquals(feature, "Bearer session-token", sessionCall.headers["Authorization"])
        TerminalReport.expectEquals(feature, "Bearer explicit", explicitCall.headers["Authorization"])
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/auth/v1/token", publicCall.url)
        TerminalReport.expectEquals(feature, "{\"a\":1}", publicCall.body)
        TerminalReport.step(feature, "bearer rules")
    }

    @Test
    fun protectedCallWithoutATokenSendsNothing() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        val failure = runCatching { client(transport).post("x", emptyMap(), ApiAuth.Session) }.exceptionOrNull()
        TerminalReport.expectEquals(feature, TransportError.Unauthorized, (failure as TransportFailure).error)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no token = Unauthorized, nothing sent")
    }

    @Test
    fun httpStatusesMapToTransportErrors() = runBlocking<Unit> {
        val cases = listOf(
            Triple(401, "{}", TransportError.Unauthorized),
            Triple(403, "{\"error_code\":\"ACCOUNT_UNAVAILABLE\"}", TransportError.Forbidden("ACCOUNT_UNAVAILABLE")),
            Triple(404, "{}", TransportError.NotFound(null)),
            Triple(408, "{}", TransportError.Timeout),
            Triple(409, "{\"code\":\"dup\"}", TransportError.Conflict("dup")),
            Triple(500, "oops", TransportError.Server(500)),
            Triple(503, "", TransportError.Server(503)),
            Triple(400, "{\"error\":\"bad\",\"error_code\":\"invalid_credentials\"}", TransportError.Validation("invalid_credentials")),
            Triple(422, "{\"error\":\"weak\"}", TransportError.Validation("weak"))
        )
        for ((status, body, expected) in cases) {
            val api = client(ScriptedTransport().respond(status, body))
            TerminalReport.expectEquals(feature, expected, errorOf(api))
            TerminalReport.step(feature, "status $status")
        }
    }

    @Test
    fun rateLimitHonoursRetryAfterHeaderThenBody() = runBlocking<Unit> {
        val header = client(ScriptedTransport().respond(429, "{}", mapOf("retry-after" to "12")))
        TerminalReport.expectEquals(feature, TransportError.RateLimited(12L), errorOf(header))
        val body = client(ScriptedTransport().respond(429, "{\"retry_after_seconds\":7}"))
        TerminalReport.expectEquals(feature, TransportError.RateLimited(7L), errorOf(body))
        TerminalReport.step(feature, "429 retry-after")
    }

    @Test
    fun malformedSuccessBodyIsAParseError() = runBlocking<Unit> {
        val api = client(ScriptedTransport().respond(200, "<html>"))
        TerminalReport.expectEquals(feature, TransportError.Parse, errorOf(api))
        val empty = client(ScriptedTransport().respond(204, "")).post("x", emptyMap())
        TerminalReport.expectTrue(feature, empty == null, "empty body is null")
        TerminalReport.step(feature, "parse error and empty body")
    }
}
''')

put(TEST + "/repository/RealAuthRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome
import com.example.alumni_connect_ai_redesign.domain.repository.AuthRepository
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

class RealAuthRepositoryTest {

    private val feature = "RealAuth"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val clock = FixedClock(1_000L)
    private val sessionJson =
        """{"access_token":"a1","refresh_token":"r1","token_type":"bearer","expires_in":3600,"user":{"app_metadata":{}}}"""
    private val digestJson =
        """{"access_token":"a1","refresh_token":"r1","expires_in":3600,"user":{"app_metadata":{"registration_synthetic_digest":"d"}}}"""

    private class RecordingDelegate : AuthRepository {
        var calls = 0
        override suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun register(request: RegisterRequest): AppResult<Unit> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun checkEmailVerification(email: String): AppResult<EmailVerification> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
        override suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome> {
            calls++
            return AppResult.Failure(AppError.Unknown)
        }
    }

    private fun repo(transport: ScriptedTransport, delegate: AuthRepository = RecordingDelegate()) =
        RealAuthRepository(ApiClient(config, transport) { "unused" }, clock, TestDispatchers, delegate)

    @Test
    fun emailSignInUsesThePasswordGrant() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, sessionJson)
        val result = repo(transport).signIn(" user@mail.com ", "secret1")
        val tokens = TerminalReport.expectSuccess(feature, result)
        TerminalReport.expectEquals(feature, AccountTokens("a1", "r1", 1_000L + 3_600L), tokens)
        val request = transport.requests.single()
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/auth/v1/token?grant_type=password", request.url)
        TerminalReport.expectEquals(feature, "{\"email\":\"user@mail.com\",\"password\":\"secret1\"}", request.body)
        TerminalReport.expectEquals(feature, "anon-key", request.headers["apikey"])
        TerminalReport.expectTrue(feature, "Authorization" !in request.headers, "sign-in sends no Authorization")
        TerminalReport.step(feature, "email grant, headers, expiry")
    }

    @Test
    fun egyptianMobileIsSentAsE164Phone() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, sessionJson)
        repo(transport).signIn("01012345678", "secret1")
        TerminalReport.expectEquals(
            feature,
            "{\"phone\":\"+201012345678\",\"password\":\"secret1\"}",
            transport.requests.single().body
        )
        TerminalReport.expectEquals(feature, "+201012345678", RealAuthRepository.toE164("+20 101 234 5678"))
        TerminalReport.expectEquals(feature, "+201012345678", RealAuthRepository.toE164("00201012345678"))
        TerminalReport.step(feature, "phone grant")
    }

    @Test
    fun wrongCredentialsBecomeUnauthorized() = runBlocking<Unit> {
        for (body in listOf(
            """{"error_code":"invalid_credentials","msg":"Invalid login credentials"}""",
            """{"error":"invalid_grant"}"""
        )) {
            val result = repo(ScriptedTransport().respond(400, body)).signIn("a@b.co", "secret1")
            TerminalReport.expectEquals(feature, AppResult.Failure(AppError.Unauthorized), result)
        }
        TerminalReport.step(feature, "invalid_credentials and invalid_grant")
    }

    @Test
    fun transportFailuresKeepTheirMeaning() = runBlocking<Unit> {
        val offline = repo(ScriptedTransport().fail(IOException("down"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.NoInternet), offline)
        val dns = repo(ScriptedTransport().fail(UnknownHostException("h"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.DnsFailure), dns)
        val server = repo(ScriptedTransport().respond(502, "")).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.ServerError(502)), server)
        val limited = repo(ScriptedTransport().respond(429, "{}", mapOf("retry-after" to "9"))).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.RateLimited(9L)), limited)
        TerminalReport.step(feature, "offline, dns, 5xx, 429")
    }

    @Test
    fun incompleteSessionIsMalformed() = runBlocking<Unit> {
        for (body in listOf("""{"access_token":"a1"}""", "[]", "{}", """{"refresh_token":"r"}""")) {
            val result = repo(ScriptedTransport().respond(200, body)).signIn("a@b.co", "secret1")
            TerminalReport.expectEquals(feature, AppResult.Failure(AppError.MalformedResponse), result)
        }
        TerminalReport.step(feature, "missing tokens")
    }

    @Test
    fun syntheticRegistrationIsFinalizedBeforeTokensAreReturned() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, digestJson).respond(200, "{}")
        val result = repo(transport).signIn("a@b.co", "secret1")
        TerminalReport.expectSuccess(feature, result)
        val finalize = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/functions/v1/finalize-registration", finalize.url)
        TerminalReport.expectEquals(feature, "Bearer a1", finalize.headers["Authorization"])
        TerminalReport.expectEquals(feature, "{}", finalize.body)
        TerminalReport.step(feature, "finalize success")

        val failing = ScriptedTransport().respond(200, digestJson).respond(500, "")
        val failed = repo(failing).signIn("a@b.co", "secret1")
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.ServerError(500)), failed)
        TerminalReport.step(feature, "finalize failure returns no tokens")
    }

    @Test
    fun verificationFlowsStayOnTheDelegate() = runBlocking<Unit> {
        val delegate = RecordingDelegate()
        val transport = ScriptedTransport()
        val repo = repo(transport, delegate)
        repo.checkEmailVerification("a@b.co")
        repo.resendVerificationEmail("a@b.co")
        TerminalReport.expectEquals(feature, 2, delegate.calls)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "verify and resend are still delegated")
    }
}
''')

put(TEST + "/repository/RealIdentityRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealIdentityRepository
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.EntryRules
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealIdentityRepositoryTest {

    private val feature = "RealIdentity"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private fun row(type: String, status: String) =
        """{"identity_type":"$type","status":"$status","verification_source":"admin","verified_at":"2026-11-12T09:00:00Z"}"""

    private fun repo(transport: ScriptedTransport, token: String? = "tok") =
        RealIdentityRepository(ApiClient(config, transport) { token }, TestDispatchers)

    @Test
    fun callsTheRpcWithTheSessionToken() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[" + row("STUDENT", "VERIFIED") + "]")
        repo(transport).loadIdentities()
        val request = transport.requests.single()
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/list_my_identities", request.url)
        TerminalReport.expectEquals(feature, "Bearer tok", request.headers["Authorization"])
        TerminalReport.expectEquals(feature, "anon-key", request.headers["apikey"])
        TerminalReport.expectEquals(feature, "{}", request.body)
        TerminalReport.step(feature, "rpc request")
    }

    @Test
    fun withoutASessionNothingIsSent() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        val result = repo(transport, token = null).loadIdentities()
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.Unauthorized), result)
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no token")
    }

    @Test
    fun onlyVerifiedKnownKindsAreKept() = runBlocking<Unit> {
        val body = "[" + listOf(
            row("STUDENT", "VERIFIED"), row("GRADUATE", "PENDING"),
            row("FACULTY", "REVOKED"), row("ADMIN", "VERIFIED"), row("STUDENT", "VERIFIED")
        ).joinToString(",") + "]"
        val list = TerminalReport.expectSuccess(feature, repo(ScriptedTransport().respond(200, body)).loadIdentities())
        TerminalReport.expectEquals(feature, listOf("identity-student"), list.map { it.id })
        TerminalReport.expectTrue(feature, list.single().isActive, "a single identity is the active one")
        TerminalReport.expectEquals(feature, "", list.single().program)
        TerminalReport.step(feature, "filtering and single active")
    }

    @Test
    fun singleIdentityEntersHomeDirectly() = runBlocking<Unit> {
        val body = "[" + row("FACULTY", "VERIFIED") + "]"
        val account = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, body)).loadAccountIdentities()
        )
        TerminalReport.expectEquals(feature, EntryDestination.Home(IdentityKind.FACULTY), EntryRules.resolve(account))
        TerminalReport.expectEquals(feature, "identity-faculty", account.defaultIdentityId)
        TerminalReport.step(feature, "entry: single identity")
    }

    @Test
    fun twoIdentitiesNeedAChoiceAndActivationIsLocal() = runBlocking<Unit> {
        val body = "[" + row("STUDENT", "VERIFIED") + "," + row("GRADUATE", "VERIFIED") + "]"
        val transport = ScriptedTransport().respond(200, body).respond(200, body).respond(200, body).respond(200, body)
        val repo = repo(transport)

        val before = TerminalReport.expectSuccess(feature, repo.loadAccountIdentities())
        TerminalReport.expectEquals(feature, EntryDestination.ChooseIdentity, EntryRules.resolve(before))
        TerminalReport.expectEquals(feature, null, before.defaultIdentityId)

        val activated = TerminalReport.expectSuccess(feature, repo.activateIdentity("identity-graduate"))
        TerminalReport.expectEquals(feature, listOf("identity-graduate"), activated.filter { it.isActive }.map { it.id })

        val after = TerminalReport.expectSuccess(feature, repo.loadAccountIdentities())
        TerminalReport.expectEquals(feature, "identity-graduate", after.defaultIdentityId)

        val unknown = repo.activateIdentity("identity-admin")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(RealIdentityRepository.IDENTITY_NOT_FOUND_CODE)),
            unknown
        )
        TerminalReport.step(feature, "two identities, local activation")

        repo.reset()
        transport.respond(200, body)
        val reset = TerminalReport.expectSuccess(feature, repo.loadIdentities())
        TerminalReport.expectTrue(feature, reset.none { it.isActive }, "reset clears the active identity")
        TerminalReport.step(feature, "reset on sign-out")
    }

    @Test
    fun badShapesAndServerErrors() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.MalformedResponse),
            repo(ScriptedTransport().respond(200, "{}")).loadIdentities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.ServerError(500)),
            repo(ScriptedTransport().respond(500, "")).loadIdentities()
        )
        val empty = TerminalReport.expectSuccess(feature, repo(ScriptedTransport().respond(200, "[]")).loadIdentities())
        TerminalReport.expectTrue(feature, empty.isEmpty(), "no verified identity = empty list")
        TerminalReport.step(feature, "malformed, 5xx, empty")
    }
}
''')

put(TEST + "/repository/DefaultSessionRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.security.SecureStorageException
import com.example.alumni_connect_ai_redesign.data.session.DefaultSessionRepository
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.InMemoryTokenStore
import com.example.alumni_connect_ai_redesign.testkit.ScriptedRefresher
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Test

class DefaultSessionRepositoryTest {

    private val feature = "RealSession"
    private val now = 1_000L
    private val valid = AccountTokens("access-ok", "refresh-ok", now + 3_600L)
    private val expired = AccountTokens("access-old", "refresh-old", now - 10L)
    private val fresh = AccountTokens("access-new", "refresh-new", now + 20_000L)

    private class Rig(
        val store: InMemoryTokenStore,
        val refresher: ScriptedRefresher,
        val clock: FixedClock
    ) {
        var cleared = 0
        val repo = DefaultSessionRepository(store, clock, refresher, TestDispatchers) { cleared++ }
    }

    private fun rig(
        stored: AccountTokens?,
        outcome: () -> AppResult<AccountTokens> = { AppResult.Failure(AppError.Unknown) }
    ) = Rig(InMemoryTokenStore(stored), ScriptedRefresher(outcome), FixedClock(now))

    @Test
    fun restoreWithoutAndWithAValidSession() = runBlocking<Unit> {
        val empty = rig(null)
        empty.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, empty.repo.state.value)
        val ok = rig(valid)
        ok.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.Authenticated(valid), ok.repo.state.value)
        TerminalReport.expectEquals(feature, "access-ok", ok.repo.currentAccessToken())
        TerminalReport.expectEquals(feature, 0, ok.refresher.calls)
        TerminalReport.step(feature, "restore empty and valid")
    }

    @Test
    fun unreadableStorageMeansSignedOut() = runBlocking<Unit> {
        val rig = rig(valid)
        rig.store.failReads = true
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectEquals(feature, 1, rig.store.clearCount)
        TerminalReport.step(feature, "unreadable storage")
    }

    @Test
    fun expiredSessionIsRefreshedOnRestore() = runBlocking<Unit> {
        val rig = rig(expired) { AppResult.Success(fresh) }
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.Authenticated(fresh), rig.repo.state.value)
        TerminalReport.expectEquals(feature, fresh, rig.store.stored)
        TerminalReport.step(feature, "refresh replaces the whole pair")
    }

    @Test
    fun invalidGrantClearsTheSession() = runBlocking<Unit> {
        val rig = rig(expired) { AppResult.Failure(AppError.Unauthorized) }
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectTrue(feature, rig.store.stored == null, "stored pair removed")
        TerminalReport.expectEquals(feature, 1, rig.cleared)

        val unavailable = rig(expired) { AppResult.Failure(AppError.Forbidden("ACCOUNT_UNAVAILABLE")) }
        unavailable.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, unavailable.repo.state.value)
        TerminalReport.step(feature, "unauthorized and ACCOUNT_UNAVAILABLE clear")
    }

    @Test
    fun networkOrServerErrorKeepsTheStoredPair() = runBlocking<Unit> {
        for (error in listOf(AppError.NoInternet, AppError.ServerError(503), AppError.Forbidden("other"))) {
            val rig = rig(expired) { AppResult.Failure(error) }
            rig.repo.restore()
            TerminalReport.expectEquals(feature, SessionState.RefreshRequired(expired), rig.repo.state.value)
            TerminalReport.expectEquals(feature, expired, rig.store.stored)
            TerminalReport.expectEquals(feature, 0, rig.cleared)
        }
        TerminalReport.step(feature, "transient failures keep the pair")
    }

    @Test
    fun expiredWithoutARefreshTokenIsSignedOut() = runBlocking<Unit> {
        val rig = rig(AccountTokens("a", null, now - 1L))
        rig.repo.restore()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectEquals(feature, 0, rig.refresher.calls)
        TerminalReport.step(feature, "no refresh token")
    }

    @Test
    fun anExpiredTokenIsNeverReturned() = runBlocking<Unit> {
        val rig = rig(valid) { AppResult.Success(fresh) }
        rig.repo.restore()
        rig.clock.seconds = now + 7_200L
        TerminalReport.expectEquals(feature, "access-new", rig.repo.currentAccessToken())
        TerminalReport.expectEquals(feature, 1, rig.refresher.calls)

        val failing = rig(valid) { AppResult.Failure(AppError.NoInternet) }
        failing.repo.restore()
        failing.clock.seconds = now + 7_200L
        TerminalReport.expectTrue(feature, failing.repo.currentAccessToken() == null, "no stale token")
        TerminalReport.step(feature, "currentAccessToken refreshes or returns null")
    }

    @Test
    fun concurrentCallersShareOneRefresh() = runBlocking<Unit> {
        val rig = rig(valid) { AppResult.Success(fresh) }
        rig.repo.restore()
        rig.clock.seconds = now + 7_200L
        val gate = CompletableDeferred<Unit>()
        rig.refresher.gate = gate
        val first = async(start = CoroutineStart.UNDISPATCHED) { rig.repo.currentAccessToken() }
        val second = async(start = CoroutineStart.UNDISPATCHED) { rig.repo.currentAccessToken() }
        gate.complete(Unit)
        TerminalReport.expectEquals(feature, "access-new", first.await())
        TerminalReport.expectEquals(feature, "access-new", second.await())
        TerminalReport.expectEquals(feature, 1, rig.refresher.calls)
        TerminalReport.step(feature, "single-flight refresh")
    }

    @Test
    fun saveAndClear() = runBlocking<Unit> {
        val rig = rig(null)
        rig.repo.save(valid)
        TerminalReport.expectEquals(feature, SessionState.Authenticated(valid), rig.repo.state.value)
        TerminalReport.expectEquals(feature, valid, rig.store.stored)

        rig.repo.clear()
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.expectTrue(feature, rig.store.stored == null, "store cleared")
        TerminalReport.expectEquals(feature, 1, rig.cleared)
        TerminalReport.step(feature, "save then local clear")
    }

    @Test
    fun aFailedWriteThrowsAndKeepsTheOldState() = runBlocking<Unit> {
        val rig = rig(null)
        rig.store.failWrites = true
        val failure = runCatching { rig.repo.save(valid) }.exceptionOrNull()
        TerminalReport.expectTrue(feature, failure is SecureStorageException, "save must surface the failure")
        TerminalReport.expectEquals(feature, SessionState.SignedOut, rig.repo.state.value)
        TerminalReport.step(feature, "failed write")
    }
}
''')

# ------------------------------------------------------------------------ README
README = "README.txt"
README_BODY = r'''
== Round 29: real sign-in and identities (local Supabase only) ==
Real: POST auth/v1/token (password grant, email or +20 phone), finalize-registration
when the session carries registration_synthetic_digest, token refresh, and
rpc/list_my_identities. Everything else (register, verify, resend, all other
screens) stays on fakes. Logout is local only; the email-link callback is not configured.

Switch: real mode turns on only when SUPABASE_URL and SUPABASE_ANON_KEY are set
(gradle property -P, environment variable, or local.properties). The debug build
defaults SUPABASE_URL to http://10.0.2.2:54321, so only the anon key is needed:
    SUPABASE_ANON_KEY=<anon key from `supabase status`>
With either value blank the app behaves exactly as before (all fakes).

Per-screen contract:
- Login: signIn returns tokens; LoginViewModel saves them (encrypted, AndroidKeyStore AES-GCM).
  invalid_credentials / invalid_grant map to AppError.Unauthorized (shows "wrong credentials").
- Splash: restore() reads the store, refreshes an expired pair once (single flight).
  Final rejection clears the session; network errors keep it (RefreshRequired -> sign-in).
- Identities / entry: only VERIFIED STUDENT / GRADUATE / FACULTY rows. The server returns no
  id, program or active flag, so ids are identity-<kind>, program is empty, and the active
  identity is chosen on the device. No COMPANY or ADMIN identities exist server-side.
- Debug build allows cleartext HTTP to 10.0.2.2 only (src/debug network_security_config.xml).
  Release stays HTTPS-only. Token preferences (alumni_session) are excluded from backups.
'''


def append_readme():
    if not os.path.exists(README):
        print("README   README.txt not found: section skipped")
        return
    text = open(README, encoding="utf-8").read()
    if "Round 29: real sign-in" in text:
        print("already  README.txt")
        return
    open(README, "w", encoding="utf-8").write(text.rstrip("\n") + "\n" + README_BODY)
    changed.append(README)
    print("patched  README.txt")


append_readme()

print("")
print("Done. %d file(s) written or patched. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("To try the real backend: add SUPABASE_ANON_KEY=<key> to local.properties, run `supabase start`, launch the debug build on an emulator.")
