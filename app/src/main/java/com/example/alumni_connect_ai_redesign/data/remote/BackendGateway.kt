package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.domain.model.ActivityAvatarTone

/** قراءة آمنة لصفوف PostgREST (قوايم من الـ Map) بدون DTO لكل جدول. */
object AppRows {

    /** null لو الرد مش قايمة كائنات. */
    fun rows(json: Any?): List<Map<String, Any?>>? {
        val list = MiniJson.asList(json) ?: return null
        val out = ArrayList<Map<String, Any?>>(list.size)
        for (item in list) {
            out.add(MiniJson.asObject(item) ?: return null)
        }
        return out
    }

    fun text(row: Map<String, Any?>?, key: String): String? =
        (row?.get(key) as? String)?.takeIf { it.isNotBlank() }

    fun flag(row: Map<String, Any?>?, key: String): Boolean? = row?.get(key) as? Boolean

    fun number(row: Map<String, Any?>?, key: String): Long? = MiniJson.asLong(row?.get(key))

    fun millis(row: Map<String, Any?>?, key: String): Long? =
        PostgresTimestamp.parseMillis(row?.get(key) as? String)

    /** كائن مضمّن (many-to-one) أو أول عنصر لو رجع كقايمة. */
    fun child(row: Map<String, Any?>?, key: String): Map<String, Any?>? {
        val value = row?.get(key) ?: return null
        return MiniJson.asObject(value)
            ?: MiniJson.asList(value)?.firstOrNull()?.let { MiniJson.asObject(it) }
    }

    fun children(row: Map<String, Any?>?, key: String): List<Map<String, Any?>> =
        MiniJson.asList(row?.get(key)).orEmpty().mapNotNull { MiniJson.asObject(it) }

    /** اسم الجهة: الشركة، وإلا الجهة المنظِّمة. */
    fun organization(opportunity: Map<String, Any?>?): String =
        text(opportunity, "company_name") ?: text(opportunity, "organizer_name") ?: ""

    fun initial(name: String): String =
        name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "؟"

    fun tone(name: String): ActivityAvatarTone {
        val tones = ActivityAvatarTone.entries
        return tones[(name.hashCode() and Int.MAX_VALUE) % tones.size]
    }

    fun isUuid(value: String): Boolean = UUID_PATTERN.matches(value)

    private val UUID_PATTERN =
        Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
}

/**
 * نداءات الباك إند اللي كل المستودعات الحقيقية بتشترك فيها: قراءة جدول، RPC بيرجّع
 * صف، وEdge Function. كلها بتروح من `ApiClient` بتوكن الجلسة وبترجّع `AppResult`.
 */
class BackendGateway(
    private val api: ApiClient,
    private val dispatchers: AppDispatchers
) {

    suspend fun rows(path: String, query: Map<String, String>): AppResult<List<Map<String, Any?>>> {
        val value = when (val raw = apiCall(dispatchers) { api.get(path, query) }) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val parsed = AppRows.rows(value) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(parsed)
    }

    /** RPC بيرجّع صف واحد (نوع composite من الجدول). */
    suspend fun rpcRow(name: String, body: Map<String, Any?>): AppResult<Map<String, Any?>> {
        val value = when (
            val raw = apiCall(dispatchers) { api.post("rest/v1/rpc/$name", body, ApiAuth.Session) }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val row = MiniJson.asObject(value) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(row)
    }

    /** RPC بنرجّع منه JSON خام (كائن أو قايمة). */
    suspend fun rpcJson(name: String, body: Map<String, Any?>): AppResult<Any?> =
        apiCall(dispatchers) { api.post("rest/v1/rpc/$name", body, ApiAuth.Session) }

    /** Edge Function (مثلاً `recommend`). */
    /** INSERT بدون رد (`Prefer: return=minimal`). */
    suspend fun insert(path: String, body: Map<String, Any?>): AppResult<Unit> {
        return when (
            val raw = apiCall(dispatchers) {
                api.post(path, body, ApiAuth.Session, mapOf("Prefer" to "return=minimal"))
            }
        ) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    /**
     * PATCH بفلتر، ويرجّع الصفوف بعد التعديل (`Prefer: return=representation`).
     * قائمة فاضية = ولا صف اتعدّل (مش بتاعك أو مش موجود).
     */
    suspend fun update(
        path: String,
        query: Map<String, String>,
        body: Map<String, Any?>
    ): AppResult<List<Map<String, Any?>>> {
        val value = when (
            val raw = apiCall(dispatchers) {
                api.patch(path, query, body, ApiAuth.Session, mapOf("Prefer" to "return=representation"))
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val parsed = AppRows.rows(value) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(parsed)
    }

    /** INSERT ويرجّع الصف اللي اتكتب (`Prefer: return=representation`). */
    suspend fun insertReturning(path: String, body: Map<String, Any?>): AppResult<Map<String, Any?>> {
        val value = when (
            val raw = apiCall(dispatchers) {
                api.post(path, body, ApiAuth.Session, mapOf("Prefer" to "return=representation"))
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val row = AppRows.rows(value)?.firstOrNull() ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(row)
    }

    /** رفع ملف لـ Supabase Storage (`storage/v1/object/<bucket>/<path>`). */
    suspend fun upload(path: String, bytes: ByteArray, contentType: String): AppResult<Unit> {
        return when (
            val raw = apiCall(dispatchers) {
                api.upload(path, bytes, contentType, ApiAuth.Session, mapOf("x-upsert" to "false"))
            }
        ) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    /**
     * POST متعدد الأجزاء (multipart/form-data) بيرجّع الرد مقروء.
     * بيستخدمه رفع صور المنشورات على functions/v1/social-media-upload،
     * والـApiClient بيسيب الـContent-Type والـbody زي ما هما.
     */
    suspend fun postMultipart(path: String, bytes: ByteArray, contentType: String): AppResult<Any?> =
        apiCall(dispatchers) { api.upload(path, bytes, contentType, ApiAuth.Session) }

    /**
     * رابط موقّع لملف في bucket خاص: `POST storage/v1/object/sign/<bucket>/<path>` بـ `{expiresIn}`،
     * والرد `{signedURL: "/object/sign/...?token=..."}` (اتجاه Supabase Storage، مش موثّق في docs المشروع).
     */
    suspend fun signedUrl(bucket: String, path: String, expiresInSeconds: Int = 300): AppResult<String> {
        val value = when (
            val raw = apiCall(dispatchers) {
                api.post("storage/v1/object/sign/$bucket/$path", mapOf("expiresIn" to expiresInSeconds), ApiAuth.Session)
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val reply = MiniJson.asObject(value)
        val signed = (AppRows.text(reply, "signedURL") ?: AppRows.text(reply, "signedUrl"))
            ?.takeIf { it.isNotBlank() } ?: return AppResult.Failure(AppError.MalformedResponse)
        if (signed.startsWith("http://") || signed.startsWith("https://")) return AppResult.Success(signed)
        val relative = if (signed.startsWith("/storage/v1/")) signed else "/storage/v1" + (if (signed.startsWith("/")) signed else "/" + signed)
        return AppResult.Success(api.urlFor(relative))
    }

    /** DELETE بفلتر. */
    suspend fun remove(path: String, query: Map<String, String>): AppResult<Unit> {
        return when (val raw = apiCall(dispatchers) { api.delete(path, query) }) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    suspend fun function(name: String, body: Map<String, Any?>): AppResult<Any?> =
        apiCall(dispatchers) { api.post("functions/v1/$name", body, ApiAuth.Session) }
}
