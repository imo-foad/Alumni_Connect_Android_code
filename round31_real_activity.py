#!/usr/bin/env python3
"""
Round 31: apply / withdraw, applications + history, training registration, activity feed,
program + registration screens, and the Home dashboard, all from local Supabase.

Run from the project root (the folder that contains `app/`), AFTER rounds 29 and 30:
    python3 round31_real_activity.py

Idempotent. Static edit only: nothing compiled, nothing tested.
No new dependencies. Screens, ViewModels and repository interfaces are untouched.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

if not os.path.isdir("app/src/main"):
    sys.exit("run this from the project root (the folder that contains app/)")
if not os.path.exists(MAIN + "/data/repository/RealOpportunityRepository.kt"):
    sys.exit("round 30 (real opportunities) is not applied here: run round30_real_opportunities.py first")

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


def patch(path, marker, pairs):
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
    open(path, "w", encoding="utf-8").write(text)
    changed.append(path)
    print("patched  " + path)


# ------------------------------------------------------------ ApiClient: business error codes
patch(
    MAIN + "/core/network/ApiClient.kt",
    "val rawCode =",
    [
        (
            """        val code = (parsed?.get("error_code") as? String)
            ?: (parsed?.get("error") as? String)
            ?: (parsed?.get("code") as? String)
""",
            """        val rawCode = (parsed?.get("error_code") as? String)
            ?: (parsed?.get("error") as? String)
            ?: (parsed?.get("code") as? String)
        // PostgREST بيحط كود SQLSTATE المخصص (PT404، PT422...) في code، والكود الحقيقي
        // (CV_REQUIRED، NOT_ELIGIBLE...) في message.
        val code = if (rawCode != null && SQLSTATE_CUSTOM.matches(rawCode)) {
            (parsed?.get("message") as? String)?.takeIf { it.isNotBlank() } ?: rawCode
        } else {
            rawCode
        }
""",
        ),
        (
            "    private fun failureFor(response: HttpResponse): TransportError {",
            """    private val SQLSTATE_CUSTOM = Regex("PT\\\\d{3}")

    private fun failureFor(response: HttpResponse): TransportError {""",
        ),
    ],
)

# ---------------------------------------------------------------- gateway + row helpers
put(MAIN + "/data/remote/BackendGateway.kt", r'''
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
    suspend fun function(name: String, body: Map<String, Any?>): AppResult<Any?> =
        apiCall(dispatchers) { api.post("functions/v1/$name", body, ApiAuth.Session) }
}
''')

# ------------------------------------------------------------ mappers (rows -> domain)
put(MAIN + "/data/mapper/ApplicationRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationEvent
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import java.util.Locale

/**
 * صفوف `applications` و`event_registrations` (PostgREST) لنماذج الدومين.
 *
 * الحالة بتتقرا كنص حر من الباك إند: `SHORTLISTED` و`INTERVIEW` مالهمش قيمة في
 * [ApplicationStatus] فبيتعرضوا "قيد المراجعة"، وأي نص غير معروف كمان. الحالات
 * `SAMPLE_*` (بيانات تجريبية) بتتعامل زي أخواتها.
 */
object ApplicationRowMapper {

    const val TARGET_SELECT = "id,type,title,company_name,organizer_name,requires_cv"
    const val CV_SELECT = "id,storage_path,size_bytes,is_active,parse_status,uploaded_at"
    const val APPLICATION_SELECT =
        "id,status,applied_at,opportunity_id,cv_document_id," +
            "opportunities(id,type,title,company_name,organizer_name,requires_cv)," +
            "cv_documents(id,storage_path,size_bytes,is_active,parse_status,uploaded_at)," +
            "application_status_history(new_status,changed_at)"
    const val REGISTRATION_SELECT =
        "id,status,registered_at,opportunity_id," +
            "opportunities(id,type,title,company_name,organizer_name,requires_cv)," +
            "event_registration_status_history(new_status,changed_at)"

    fun kind(type: String?): OpportunityKind? = when (type) {
        "JOB" -> OpportunityKind.JOB
        "INTERNSHIP" -> OpportunityKind.INTERNSHIP
        "TRAINING" -> OpportunityKind.PROGRAM
        else -> null
    }

    fun status(raw: String?): ApplicationStatus = when (raw) {
        "SUBMITTED" -> ApplicationStatus.SUBMITTED
        "WITHDRAWN" -> ApplicationStatus.WITHDRAWN
        "ACCEPTED", "SAMPLE_ACCEPTED" -> ApplicationStatus.ACCEPTED
        "REJECTED", "SAMPLE_REJECTED" -> ApplicationStatus.REJECTED
        else -> ApplicationStatus.UNDER_REVIEW
    }

    /** تسجيل التدريب بيتعرض في شاشة الطلب كـ "تم التقديم"، والإلغاء كـ "تم السحب". */
    fun registrationStatus(raw: String?): ApplicationStatus = when (raw) {
        "CANCELLED" -> ApplicationStatus.WITHDRAWN
        else -> ApplicationStatus.SUBMITTED
    }

    fun target(opportunity: Map<String, Any?>?): ApplicationTarget? {
        val id = AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val kind = kind(AppRows.text(opportunity, "type")) ?: return null
        return ApplicationTarget(
            opportunityId = id,
            title = title,
            organizationName = AppRows.organization(opportunity),
            kind = kind,
            referenceCode = "#" + id.take(8).uppercase(Locale.US),
            requiresCv = AppRows.flag(opportunity, "requires_cv") == true
        )
    }

    fun cv(row: Map<String, Any?>?): CvDocument? {
        val id = AppRows.text(row, "id") ?: return null
        val path = AppRows.text(row, "storage_path") ?: return null
        return CvDocument(
            id = id,
            fileName = path.substringAfterLast('/'),
            uploadedAtEpochMillis = AppRows.millis(row, "uploaded_at") ?: 0L,
            sizeKb = kilobytes(AppRows.number(row, "size_bytes")),
            isActive = AppRows.flag(row, "is_active") == true,
            isParsed = AppRows.text(row, "parse_status") == "DONE"
        )
    }

    fun application(row: Map<String, Any?>): Application? {
        val id = AppRows.text(row, "id") ?: return null
        val target = target(AppRows.child(row, "opportunities")) ?: return null
        val submittedAt = AppRows.millis(row, "applied_at") ?: return null
        val history = events(AppRows.children(row, "application_status_history")) { status(it) }
        return Application(
            id = id,
            target = target,
            status = status(AppRows.text(row, "status")),
            submittedAtEpochMillis = submittedAt,
            attachedCv = cv(AppRows.child(row, "cv_documents")),
            events = history.ifEmpty {
                listOf(ApplicationEvent(ApplicationStatus.SUBMITTED, submittedAt))
            }
        )
    }

    /** تسجيل في تدريب كطلب: الجسر لحد ما شاشة التسجيل الناجح تتوصل بمسارها. */
    fun registration(row: Map<String, Any?>): Application? {
        val id = AppRows.text(row, "id") ?: return null
        val target = target(AppRows.child(row, "opportunities")) ?: return null
        val registeredAt = AppRows.millis(row, "registered_at") ?: return null
        val history = events(AppRows.children(row, "event_registration_status_history")) {
            registrationStatus(it)
        }
        return Application(
            id = id,
            target = target,
            status = registrationStatus(AppRows.text(row, "status")),
            submittedAtEpochMillis = registeredAt,
            attachedCv = null,
            events = history.ifEmpty {
                listOf(ApplicationEvent(ApplicationStatus.SUBMITTED, registeredAt))
            }
        )
    }

    private fun events(
        rows: List<Map<String, Any?>>,
        map: (String?) -> ApplicationStatus
    ): List<ApplicationEvent> {
        val ordered = rows.mapNotNull { row ->
            val at = AppRows.millis(row, "changed_at") ?: return@mapNotNull null
            ApplicationEvent(map(AppRows.text(row, "new_status")), at)
        }.sortedBy { it.atEpochMillis }
        val out = ArrayList<ApplicationEvent>()
        for (event in ordered) {
            if (out.lastOrNull()?.status != event.status) out.add(event)
        }
        return out
    }

    private fun kilobytes(bytes: Long?): Int = (((bytes ?: 0L) + 1023L) / 1024L).toInt()
}
''')

put(MAIN + "/data/mapper/ProgramRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.Program
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEvent
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventBody
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/** فرصة TRAINING وتسجيلاتها لنماذج البرنامج. */
object ProgramRowMapper {

    const val PROGRAM_SELECT =
        "id,type,title,company_name,organizer_name,attendance_mode,location,start_at," +
            "deadline,end_at,capacity,registered_count,waitlist_enabled," +
            "opportunity_skills(skill_id,skills(canonical_name))"
    const val REGISTRATION_SELECT =
        "id,status,registered_at,opportunity_id," +
            "opportunities($PROGRAM_SELECT)," +
            "event_registration_status_history(new_status,changed_at)"

    fun status(raw: String?): RegistrationStatus? = when (raw) {
        "REGISTERED" -> RegistrationStatus.REGISTERED
        "WAITLISTED" -> RegistrationStatus.WAITLISTED
        "CANCELLED" -> RegistrationStatus.CANCELLED
        else -> null
    }

    /** null لو الصف مش TRAINING أو ناقص id/title. */
    fun program(
        opportunity: Map<String, Any?>?,
        registration: RegistrationStatus?,
        nowMillis: Long
    ): Program? {
        if (AppRows.text(opportunity, "type") != "TRAINING") return null
        val id = AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val organization = AppRows.organization(opportunity)
        val location = AppRows.text(opportunity, "location")
        val (place, mode) = when (AppRows.text(opportunity, "attendance_mode")) {
            "ONLINE" -> "عن بُعد · Online" to "Online"
            "HYBRID" -> (if (location != null) "هجين · $location" else "هجين") to "Hybrid"
            else -> (location ?: "") to "Onsite"
        }
        val skills = AppRows.children(opportunity, "opportunity_skills").mapNotNull {
            AppRows.text(AppRows.child(it, "skills"), "canonical_name")
        }
        return Program(
            id = id,
            title = title,
            organizationName = organization,
            organizationShortName = organization,
            organizationInitial = AppRows.initial(organization),
            kind = ProgramKind.TRAINING,
            date = AppInstant(
                AppRows.millis(opportunity, "start_at")
                    ?: AppRows.millis(opportunity, "deadline")
                    ?: AppRows.millis(opportunity, "end_at")
                    ?: nowMillis
            ),
            place = place,
            modeShort = mode,
            seatsNote = seatsNote(opportunity),
            seatsConfirmed = registration == RegistrationStatus.REGISTERED,
            skills = skills
        )
    }

    fun registration(row: Map<String, Any?>, nowMillis: Long): ProgramRegistration? {
        val id = AppRows.text(row, "id") ?: return null
        val current = status(AppRows.text(row, "status")) ?: return null
        val program = program(AppRows.child(row, "opportunities"), current, nowMillis) ?: return null
        val events = AppRows.children(row, "event_registration_status_history").mapNotNull { entry ->
            val at = AppRows.millis(entry, "changed_at") ?: return@mapNotNull null
            event(status(AppRows.text(entry, "new_status")), at)
        }.sortedBy { it.at.epochMillis }
        val registeredAt = AppRows.millis(row, "registered_at") ?: nowMillis
        return ProgramRegistration(
            id = id,
            program = program,
            status = current,
            events = events.ifEmpty { listOfNotNull(event(current, registeredAt)) },
            canCancel = current != RegistrationStatus.CANCELLED
        )
    }

    private fun event(status: RegistrationStatus?, at: Long): RegistrationEvent? = when (status) {
        RegistrationStatus.REGISTERED -> RegistrationEvent(
            RegistrationEventTitle.CONFIRMED, RegistrationEventBody.SEAT_RESERVED, AppInstant(at)
        )
        RegistrationStatus.WAITLISTED -> RegistrationEvent(
            RegistrationEventTitle.WAITLISTED, RegistrationEventBody.AWAITING_CONFIRMATION, AppInstant(at)
        )
        RegistrationStatus.CANCELLED -> RegistrationEvent(
            RegistrationEventTitle.CANCELLED, RegistrationEventBody.CANCELLED_BY_USER, AppInstant(at)
        )
        null -> null
    }

    private fun seatsNote(opportunity: Map<String, Any?>?): String {
        val capacity = AppRows.number(opportunity, "capacity") ?: return "المقاعد مفتوحة"
        val taken = AppRows.number(opportunity, "registered_count") ?: 0L
        if (taken >= capacity) {
            return if (AppRows.flag(opportunity, "waitlist_enabled") == true) {
                "مكتملة · قائمة الانتظار متاحة"
            } else {
                "مكتملة"
            }
        }
        return "متاح " + (capacity - taken) + " من " + capacity + " مقعد"
    }
}
''')

# ------------------------------------------------------------ repositories
put(MAIN + "/data/repository/RealApplicationRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ApplicationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository

/**
 * التقديم من Supabase المحلي.
 *
 * - JOB وINTERNSHIP: `rpc/apply_for_job` ثم قراءة الطلب بسجل حالاته. السحب `rpc/withdraw_application`.
 * - TRAINING: شاشة التقديم هي نفسها، فالإرسال بيعمل `rpc/register_for_event` والإلغاء
 *   `rpc/cancel_event_registration`. التسجيل بيتعرض كطلب (معرّفه هو معرّف التسجيل).
 * - السير: `cv_documents` (الأحدث الأول). الباك إند بيقبل بس سيرة نشطة ومملوكة للمستخدم.
 * - أكواد الأخطاء (CV_REQUIRED، NOT_ELIGIBLE، ALREADY_APPLIED...) بتطلع في `AppError.code`.
 */
class RealApplicationRepository(
    private val gateway: BackendGateway
) : ApplicationRepository {

    override suspend fun loadTarget(opportunityId: String): AppResult<ApplicationTarget> {
        val row = when (val result = fetchTargetRow(opportunityId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val target = ApplicationRowMapper.target(row) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(target)
    }

    override suspend fun loadCvLibrary(): AppResult<List<CvDocument>> {
        val rows = when (
            val result = gateway.rows(
                CV_PATH,
                mapOf("select" to ApplicationRowMapper.CV_SELECT, "order" to "uploaded_at.desc")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val documents = rows.map { ApplicationRowMapper.cv(it) ?: return AppResult.Failure(AppError.MalformedResponse) }
        return AppResult.Success(documents)
    }

    override suspend fun submit(draft: ApplicationDraft): AppResult<Application> {
        val row = when (val result = fetchTargetRow(draft.opportunityId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val kind = ApplicationRowMapper.kind(AppRows.text(row, "type"))
            ?: return AppResult.Failure(AppError.Validation(code = "NOT_APPLICATION_OPPORTUNITY"))
        val created = if (kind == OpportunityKind.PROGRAM) {
            gateway.rpcRow("register_for_event", mapOf("p_opportunity_id" to draft.opportunityId))
        } else {
            val body = linkedMapOf<String, Any?>("p_opportunity_id" to draft.opportunityId)
            if (draft.cvDocumentId != null) body["p_cv_document_id"] = draft.cvDocumentId
            if (draft.note.isNotBlank()) body["p_note"] = draft.note
            gateway.rpcRow("apply_for_job", body)
        }
        val createdRow = when (created) {
            is AppResult.Failure -> return created
            is AppResult.Success -> created.value
        }
        val id = AppRows.text(createdRow, "id") ?: return AppResult.Failure(AppError.MalformedResponse)
        return loadApplication(id)
    }

    override suspend fun loadApplication(applicationId: String): AppResult<Application> {
        val found = when (val result = locate(applicationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val application = when (found) {
            is Located.Applied -> ApplicationRowMapper.application(found.row)
            is Located.Registered -> ApplicationRowMapper.registration(found.row)
        } ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(application)
    }

    override suspend fun withdraw(applicationId: String): AppResult<Application> {
        val found = when (val result = locate(applicationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val done = when (found) {
            is Located.Applied ->
                gateway.rpcRow("withdraw_application", mapOf("p_application_id" to applicationId))
            is Located.Registered -> {
                val opportunityId = AppRows.text(found.row, "opportunity_id")
                    ?: return AppResult.Failure(AppError.MalformedResponse)
                gateway.rpcRow("cancel_event_registration", mapOf("p_opportunity_id" to opportunityId))
            }
        }
        if (done is AppResult.Failure) return done
        return loadApplication(applicationId)
    }

    private suspend fun fetchTargetRow(opportunityId: String): AppResult<Map<String, Any?>> {
        if (!AppRows.isUuid(opportunityId)) return notFound(OPPORTUNITY_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                OPPORTUNITIES_PATH,
                mapOf(
                    "select" to ApplicationRowMapper.TARGET_SELECT,
                    "id" to "eq.$opportunityId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(OPPORTUNITY_NOT_FOUND_CODE)
        return AppResult.Success(row)
    }

    /** الطلب بالمعرّف: جدول applications أول، وبعده event_registrations. */
    private suspend fun locate(id: String): AppResult<Located> {
        if (!AppRows.isUuid(id)) return notFound(APPLICATION_NOT_FOUND_CODE)
        val applications = when (
            val result = gateway.rows(
                APPLICATIONS_PATH,
                mapOf("select" to ApplicationRowMapper.APPLICATION_SELECT, "id" to "eq.$id", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        applications.firstOrNull()?.let { return AppResult.Success(Located.Applied(it)) }
        val registrations = when (
            val result = gateway.rows(
                REGISTRATIONS_PATH,
                mapOf("select" to ApplicationRowMapper.REGISTRATION_SELECT, "id" to "eq.$id", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        registrations.firstOrNull()?.let { return AppResult.Success(Located.Registered(it)) }
        return notFound(APPLICATION_NOT_FOUND_CODE)
    }

    internal sealed interface Located {
        data class Applied(val row: Map<String, Any?>) : Located
        data class Registered(val row: Map<String, Any?>) : Located
    }

    private fun notFound(code: String): AppResult.Failure = AppResult.Failure(AppError.Validation(code = code))

    companion object {
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
        const val APPLICATION_NOT_FOUND_CODE = "application_not_found"
        private const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        private const val APPLICATIONS_PATH = "rest/v1/applications"
        private const val REGISTRATIONS_PATH = "rest/v1/event_registrations"
        private const val CV_PATH = "rest/v1/cv_documents"
    }
}
''')

put(MAIN + "/data/repository/RealActivityRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ActivityFeed
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecord
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository

/**
 * نشاطي من Supabase المحلي: `applications` و`event_registrations` و`saved_opportunities`
 * (الأحدث الأول، حد أقصى ١٠٠ في كل واحدة). الـ RLS بيقصرها على صاحب الحساب.
 *
 * - الطلبات: معرّف الصف = معرّف الطلب. SHORTLISTED وINTERVIEW ليهم قيمهم هنا.
 * - التسجيلات: REGISTERED = مقبول، WAITLISTED = قيد المراجعة، CANCELLED = تم السحب.
 * - المحفوظات: معرّف الصف = معرّف الفرصة، والحالة "قيد المراجعة" زي النسخة الوهمية.
 */
class RealActivityRepository(
    private val gateway: BackendGateway
) : ActivityRepository {

    override suspend fun loadFeed(): AppResult<ActivityFeed> {
        val applications = when (
            val result = gateway.rows(
                "rest/v1/applications",
                mapOf(
                    "select" to "id,status,applied_at,opportunities(title,company_name,organizer_name)",
                    "order" to "applied_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registrations = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf(
                    "select" to "id,status,registered_at,opportunities(title,company_name,organizer_name)",
                    "order" to "registered_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (
            val result = gateway.rows(
                "rest/v1/saved_opportunities",
                mapOf(
                    "select" to "opportunity_id,saved_at,opportunities(title,company_name,organizer_name)",
                    "order" to "saved_at.desc",
                    "limit" to LIMIT
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val feed = ActivityFeed(
            applications = applications.mapNotNull {
                record(it, idKey = "id", timeKey = "applied_at", status = applicationStatus(AppRows.text(it, "status")))
            },
            registrations = registrations.mapNotNull {
                record(it, idKey = "id", timeKey = "registered_at", status = registrationStatus(AppRows.text(it, "status")))
            },
            saved = saved.mapNotNull {
                record(it, idKey = "opportunity_id", timeKey = "saved_at", status = ActivityRecordStatus.UNDER_REVIEW)
            }
        )
        return AppResult.Success(feed)
    }

    private fun record(
        row: Map<String, Any?>,
        idKey: String,
        timeKey: String,
        status: ActivityRecordStatus
    ): ActivityRecord? {
        val id = AppRows.text(row, idKey) ?: return null
        val opportunity = AppRows.child(row, "opportunities")
        val title = AppRows.text(opportunity, "title") ?: return null
        val organization = AppRows.organization(opportunity)
        return ActivityRecord(
            id = id,
            title = title,
            organizationName = organization,
            organizationInitial = AppRows.initial(organization),
            avatarTone = AppRows.tone(organization),
            sinceEpochMillis = AppRows.millis(row, timeKey) ?: return null,
            status = status
        )
    }

    private fun applicationStatus(raw: String?): ActivityRecordStatus = when (raw) {
        "SHORTLISTED" -> ActivityRecordStatus.SHORTLISTED
        "INTERVIEW", "SAMPLE_INTERVIEW" -> ActivityRecordStatus.INTERVIEW
        "ACCEPTED", "SAMPLE_ACCEPTED" -> ActivityRecordStatus.ACCEPTED
        "REJECTED", "SAMPLE_REJECTED" -> ActivityRecordStatus.REJECTED
        "WITHDRAWN" -> ActivityRecordStatus.WITHDRAWN
        else -> ActivityRecordStatus.UNDER_REVIEW
    }

    private fun registrationStatus(raw: String?): ActivityRecordStatus = when (raw) {
        "REGISTERED" -> ActivityRecordStatus.ACCEPTED
        "CANCELLED" -> ActivityRecordStatus.WITHDRAWN
        else -> ActivityRecordStatus.UNDER_REVIEW
    }

    private companion object {
        const val LIMIT = "100"
    }
}
''')

put(MAIN + "/data/repository/RealProgramRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProgramRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ProgramDetail
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository

/**
 * البرامج (فرص TRAINING) وتسجيلاتها من Supabase المحلي.
 *
 * - `loadProgram(id)`: id = معرّف الفرصة. بنقرا الفرصة وتسجيل المستخدم فيها (لو فيه).
 *   لو مفيش تسجيل، الحالة بترجع CANCELLED ومعرّف التسجيل null (النموذج مفيهوش "غير مسجّل").
 * - `loadRegistration(id)`: id = معرّف صف `event_registrations`، مع سجل `event_registration_status_history`.
 * - الإلغاء: `rpc/cancel_event_registration` (بياخد معرّف الفرصة) وبعده قراءة التسجيل من جديد.
 */
class RealProgramRepository(
    private val gateway: BackendGateway,
    private val clock: AppClock
) : ProgramRepository {

    override suspend fun loadProgram(programId: String): AppResult<ProgramDetail> {
        if (!AppRows.isUuid(programId)) return notFound(PROGRAM_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                "rest/v1/opportunities",
                mapOf(
                    "select" to ProgramRowMapper.PROGRAM_SELECT,
                    "id" to "eq.$programId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(PROGRAM_NOT_FOUND_CODE)
        val registrations = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf("select" to "id,status", "opportunity_id" to "eq.$programId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registration = registrations.firstOrNull()
        val status = ProgramRowMapper.status(AppRows.text(registration, "status"))
        val program = ProgramRowMapper.program(row, status, nowMillis())
            ?: return notFound(PROGRAM_NOT_FOUND_CODE)
        return AppResult.Success(
            ProgramDetail(
                program = program,
                status = status ?: RegistrationStatus.CANCELLED,
                registrationId = if (status == null) null else AppRows.text(registration, "id")
            )
        )
    }

    override suspend fun loadRegistration(registrationId: String): AppResult<ProgramRegistration> {
        val row = when (val result = fetchRegistrationRow(registrationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val registration = ProgramRowMapper.registration(row, nowMillis())
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(registration)
    }

    override suspend fun cancelRegistration(registrationId: String): AppResult<ProgramRegistration> {
        val row = when (val result = fetchRegistrationRow(registrationId)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val opportunityId = AppRows.text(row, "opportunity_id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        val cancelled = gateway.rpcRow("cancel_event_registration", mapOf("p_opportunity_id" to opportunityId))
        if (cancelled is AppResult.Failure) return cancelled
        return loadRegistration(registrationId)
    }

    private suspend fun fetchRegistrationRow(registrationId: String): AppResult<Map<String, Any?>> {
        if (!AppRows.isUuid(registrationId)) return notFound(REGISTRATION_NOT_FOUND_CODE)
        val rows = when (
            val result = gateway.rows(
                "rest/v1/event_registrations",
                mapOf(
                    "select" to ProgramRowMapper.REGISTRATION_SELECT,
                    "id" to "eq.$registrationId",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound(REGISTRATION_NOT_FOUND_CODE)
        return AppResult.Success(row)
    }

    private fun nowMillis(): Long = clock.nowEpochSeconds() * 1_000L

    private fun notFound(code: String): AppResult.Failure = AppResult.Failure(AppError.Validation(code = code))

    companion object {
        const val PROGRAM_NOT_FOUND_CODE = "program_not_found"
        const val REGISTRATION_NOT_FOUND_CODE = "registration_not_found"
    }
}
''')

put(MAIN + "/data/repository/RealHomeRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.domain.model.ActivityEntry
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.ProfileCompletion
import com.example.alumni_connect_ai_redesign.domain.model.Recommendation
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository

/**
 * لوحة الخريج من Supabase المحلي. مفيش endpoint واحد للوحة، فبتتركّب من:
 * - `profiles` (الاسم) و`graduate_profiles` (التخصص) للحساب الحالي.
 * - `rpc/get_my_insights` لنسبة اكتمال الملف، و`projects` و`certifications` لعناصر
 *   "ينقصك" (المهارات من `skills_count`). الصورة غير متاحة في الباك إند فمش بتتحسب.
 * - `recommendations` (الأعلى درجة، ٥). لو فاضية بننادي `functions/v1/recommend` مرة
 *   واحدة (لو فشلت بنكمّل) ونقرا تاني.
 * - آخر طلب غير مسحوب من `applications`.
 */
class RealHomeRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : HomeRepository {

    override suspend fun loadHome(): AppResult<HomeSnapshot> {
        val userId = currentUserId()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Unauthorized)

        val profile = when (
            val result = gateway.rows(
                "rest/v1/profiles",
                mapOf("select" to "full_name", "id" to "eq.$userId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }
        val name = AppRows.text(profile, "full_name") ?: return AppResult.Failure(AppError.MalformedResponse)

        val graduate = when (
            val result = gateway.rows(
                "rest/v1/graduate_profiles",
                mapOf("select" to "major,department", "profile_id" to "eq.$userId", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }
        val program = AppRows.text(graduate, "major") ?: AppRows.text(graduate, "department") ?: ""

        val insights = when (val result = gateway.rpcJson("get_my_insights", emptyMap())) {
            is AppResult.Failure -> return result
            is AppResult.Success -> MiniJson.asObject(result.value)
                ?: return AppResult.Failure(AppError.MalformedResponse)
        }
        val percent = AppRows.number(MiniJson.asObject(insights["profile_completion"]), "percent")
            ?.toInt()?.coerceIn(0, 100) ?: return AppResult.Failure(AppError.MalformedResponse)
        val skillsCount = MiniJson.asLong(insights["skills_count"]) ?: 0L
        val hasProject = when (val result = anyRow("rest/v1/projects")) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val hasCertificate = when (val result = anyRow("rest/v1/certifications")) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val missing = buildList {
            if (!hasProject) add(CompletionItem.PROJECT)
            if (!hasCertificate) add(CompletionItem.CERTIFICATE)
            if (skillsCount == 0L) add(CompletionItem.SKILL)
        }

        var recommendationRows = when (val result = fetchRecommendations()) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (recommendationRows.isEmpty() && gateway.function("recommend", emptyMap()) is AppResult.Success) {
            recommendationRows = when (val result = fetchRecommendations()) {
                is AppResult.Failure -> return result
                is AppResult.Success -> result.value
            }
        }

        val latest = when (
            val result = gateway.rows(
                "rest/v1/applications",
                mapOf(
                    "select" to "id,status,applied_at,opportunities(title)",
                    "status" to "neq.WITHDRAWN",
                    "order" to "applied_at.desc",
                    "limit" to "1"
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.firstOrNull()
        }

        return AppResult.Success(
            HomeSnapshot(
                displayName = name,
                avatarInitial = AppRows.initial(name),
                identityKind = IdentityKind.GRADUATE,
                program = program,
                completion = ProfileCompletion(percent = percent, missingItems = missing),
                recommendations = recommendationRows.mapNotNull { recommendation(it) },
                latestActivity = latest?.let { activity(it) }
            )
        )
    }

    private suspend fun anyRow(path: String): AppResult<Boolean> {
        val rows = when (val result = gateway.rows(path, mapOf("select" to "id", "limit" to "1"))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(rows.isNotEmpty())
    }

    private suspend fun fetchRecommendations(): AppResult<List<Map<String, Any?>>> = gateway.rows(
        "rest/v1/recommendations",
        mapOf(
            "select" to "opportunity_id,score,opportunities(id,type,title,company_name,organizer_name)",
            "order" to "score.desc",
            "limit" to "5"
        )
    )

    private fun recommendation(row: Map<String, Any?>): Recommendation? {
        val opportunity = AppRows.child(row, "opportunities")
        val id = AppRows.text(row, "opportunity_id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val kind = when (AppRows.text(opportunity, "type")) {
            "JOB", "INTERNSHIP" -> RecommendationKind.JOB
            "TRAINING" -> RecommendationKind.TRAINING_PROGRAM
            else -> return null
        }
        val score = (row["score"] as? Number)?.toDouble() ?: return null
        val organization = AppRows.organization(opportunity)
        return Recommendation(
            id = id,
            title = title,
            source = organization,
            kind = kind,
            score = Math.round(score).toInt().coerceIn(0, 100),
            avatarInitial = AppRows.initial(organization)
        )
    }

    private fun activity(row: Map<String, Any?>): ActivityEntry? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(AppRows.child(row, "opportunities"), "title") ?: return null
        return ActivityEntry(
            id = id,
            title = title,
            submittedAtEpochMillis = AppRows.millis(row, "applied_at") ?: return null,
            status = when (AppRows.text(row, "status")) {
                "ACCEPTED", "SAMPLE_ACCEPTED" -> ActivityStatus.ACCEPTED
                "REJECTED", "SAMPLE_REJECTED" -> ActivityStatus.REJECTED
                else -> ActivityStatus.UNDER_REVIEW
            }
        )
    }
}
''')

# ------------------------------------------------------------- container switch
patch(
    MAIN + "/core/di/AppContainer.kt",
    "RealApplicationRepository",
    [
        (
            "import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository\n",
            "import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealActivityRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealApplicationRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealHomeRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealProgramRepository\n",
        ),
        (
            "        FakeHomeRepository(dispatchers = dispatchers)\n    }\n",
            "        if (supabase == null) {\n"
            "            FakeHomeRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            RealHomeRepository(\n"
            "                gateway = backend,\n"
            "                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }\n"
            "            )\n"
            "        }\n"
            "    }\n\n"
            "    /** نداءات الجداول والـ RPC المشتركة بين المستودعات الحقيقية. */\n"
            "    private val backend: BackendGateway by lazy { BackendGateway(apiClient, dispatchers) }\n",
        ),
        (
            "        FakeApplicationRepository(dispatchers = dispatchers)\n",
            "        if (supabase == null) {\n"
            "            FakeApplicationRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            RealApplicationRepository(gateway = backend)\n"
            "        }\n",
        ),
        (
            "        FakeActivityRepository(dispatchers = dispatchers)\n",
            "        if (supabase == null) {\n"
            "            FakeActivityRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            RealActivityRepository(gateway = backend)\n"
            "        }\n",
        ),
        (
            "        FakeProgramRepository(dispatchers = dispatchers)\n",
            "        if (supabase == null) {\n"
            "            FakeProgramRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            RealProgramRepository(gateway = backend, clock = clock)\n"
            "        }\n",
        ),
    ],
)

# ------------------------------------------------------------------------ tests
put(TEST + "/repository/RealApplicationRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.data.repository.RealApplicationRepository
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealApplicationRepositoryTest {

    private val feature = "RealApplication"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val app1 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val reg1 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
    private val cv1 = "cccccccc-cccc-cccc-cccc-cccccccccccc"

    private fun repo(transport: ScriptedTransport) = RealApplicationRepository(
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)
    )

    private fun opp(type: String = "JOB", requiresCv: Boolean = false) =
        """{"id":"$idA","type":"$type","title":"Junior Android Developer","company_name":"Nile Apps (sample)",
        "organizer_name":null,"requires_cv":$requiresCv}"""

    private fun appRow(status: String) =
        """{"id":"$app1","status":"$status","applied_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "cv_document_id":"$cv1","opportunities":${opp()},
        "cv_documents":{"id":"$cv1","storage_path":"u/CV.pdf","size_bytes":1024,"is_active":true,
        "parse_status":"DONE","uploaded_at":"2026-11-19T10:00:00+00:00"},
        "application_status_history":[
        {"new_status":"UNDER_REVIEW","changed_at":"2026-11-21T10:00:00+00:00"},
        {"new_status":"SUBMITTED","changed_at":"2026-11-20T10:00:00+00:00"},
        {"new_status":"SHORTLISTED","changed_at":"2026-11-22T10:00:00+00:00"}]}"""

    private fun regRow(status: String) =
        """{"id":"$reg1","status":"$status","registered_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "opportunities":${opp("TRAINING")},
        "event_registration_status_history":[{"new_status":"REGISTERED","changed_at":"2026-11-20T10:00:00+00:00"}]}"""

    private fun draft(cv: String?, note: String) = ApplicationDraft(idA, cv, note, consentAccepted = true)

    @Test
    fun targetMapsTheOpportunityRow() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[" + opp(requiresCv = true) + "]")
        val target = TerminalReport.expectSuccess(feature, repo(transport).loadTarget(idA))
        TerminalReport.expectEquals(feature, OpportunityKind.JOB, target.kind)
        TerminalReport.expectEquals(feature, "Nile Apps (sample)", target.organizationName)
        TerminalReport.expectEquals(feature, "#11111111", target.referenceCode)
        TerminalReport.expectEquals(feature, true, target.requiresCv)
        val url = transport.requests[0].url
        TerminalReport.expectTrue(feature, url.startsWith("http://10.0.2.2:54321/rest/v1/opportunities?"), "path")
        TerminalReport.expectTrue(feature, url.contains("id=eq.$idA"), "id filter")
        TerminalReport.step(feature, "target")
    }

    @Test
    fun cvLibraryMapsFiles() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(
            200,
            """[{"id":"$cv1","storage_path":"u/CV_Sara.pdf","size_bytes":219136,"is_active":true,
            "parse_status":"DONE","uploaded_at":"2026-11-20T10:00:00.123456+00:00"},
            {"id":"dddddddd-dddd-dddd-dddd-dddddddddddd","storage_path":"u/CV_Data.docx","size_bytes":98304,
            "is_active":false,"parse_status":"PENDING","uploaded_at":"2026-11-12T10:00:00+00:00"}]"""
        )
        val library = TerminalReport.expectSuccess(feature, repo(transport).loadCvLibrary())
        TerminalReport.expectEquals(feature, listOf("CV_Sara.pdf", "CV_Data.docx"), library.map { it.fileName })
        TerminalReport.expectEquals(feature, listOf(214, 96), library.map { it.sizeKb })
        TerminalReport.expectEquals(feature, listOf(true, false), library.map { it.isActive })
        TerminalReport.expectEquals(feature, listOf(true, false), library.map { it.isParsed })
        TerminalReport.expectEquals(feature, PostgresTimestamp.parseMillis("2026-11-20T10:00:00.123456+00:00"), library[0].uploadedAtEpochMillis)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("order=uploaded_at.desc"), "order")
        TerminalReport.step(feature, "cv library")
    }

    @Test
    fun submitJobCallsTheRpcThenReadsTheApplication() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(200, """{"id":"$app1","status":"SUBMITTED"}""")
            .respond(200, "[" + appRow("SHORTLISTED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).submit(draft(cv1, "hello")))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "POST", rpc.method)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/apply_for_job", rpc.url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_opportunity_id\":\"$idA\",\"p_cv_document_id\":\"$cv1\",\"p_note\":\"hello\"}",
            rpc.body
        )
        TerminalReport.expectEquals(feature, app1, application.id)
        TerminalReport.expectEquals(feature, ApplicationStatus.UNDER_REVIEW, application.status)
        TerminalReport.expectEquals(
            feature,
            listOf(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW),
            application.events.map { it.status }
        )
        TerminalReport.expectEquals(feature, cv1, application.attachedCv?.id)
        TerminalReport.step(feature, "submit job, history sorted and collapsed")

        val bare = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(200, """{"id":"$app1"}""")
            .respond(200, "[" + appRow("SUBMITTED") + "]")
        TerminalReport.expectSuccess(feature, repo(bare).submit(draft(null, "")))
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", bare.requests[1].body)
        TerminalReport.step(feature, "no cv and no note are omitted")
    }

    @Test
    fun submitTrainingRegistersForTheEvent() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + opp("TRAINING") + "]")
            .respond(200, """{"id":"$reg1","status":"REGISTERED"}""")
            .respond(200, "[]")
            .respond(200, "[" + regRow("REGISTERED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).submit(draft(null, "")))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/register_for_event", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, reg1, application.id)
        TerminalReport.expectEquals(feature, OpportunityKind.PROGRAM, application.target.kind)
        TerminalReport.expectEquals(feature, ApplicationStatus.SUBMITTED, application.status)
        TerminalReport.step(feature, "training registration shown as an application")
    }

    @Test
    fun serverRuleErrorsKeepTheirCode() = runBlocking<Unit> {
        val missingCv = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(422, """{"code":"PT422","message":"CV_REQUIRED","details":null}""")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "CV_REQUIRED")),
            repo(missingCv).submit(draft(null, ""))
        )
        val again = ScriptedTransport()
            .respond(200, "[" + opp() + "]")
            .respond(409, """{"code":"PT409","message":"ALREADY_APPLIED"}""")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Conflict(code = "ALREADY_APPLIED")),
            repo(again).submit(draft(cv1, ""))
        )
        TerminalReport.step(feature, "CV_REQUIRED and ALREADY_APPLIED codes")
    }

    @Test
    fun withdrawApplicationCallsTheRpc() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + appRow("SUBMITTED") + "]")
            .respond(200, """{"id":"$app1","status":"WITHDRAWN"}""")
            .respond(200, "[" + appRow("WITHDRAWN") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).withdraw(app1))
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/withdraw_application", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_application_id\":\"$app1\"}", rpc.body)
        TerminalReport.expectEquals(feature, ApplicationStatus.WITHDRAWN, application.status)
        TerminalReport.step(feature, "withdraw application")
    }

    @Test
    fun withdrawRegistrationCancelsTheEventRegistration() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[]")
            .respond(200, "[" + regRow("REGISTERED") + "]")
            .respond(200, """{"id":"$reg1","status":"CANCELLED"}""")
            .respond(200, "[]")
            .respond(200, "[" + regRow("CANCELLED") + "]")
        val application = TerminalReport.expectSuccess(feature, repo(transport).withdraw(reg1))
        val rpc = transport.requests[2]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/cancel_event_registration", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, ApplicationStatus.WITHDRAWN, application.status)
        TerminalReport.step(feature, "withdraw registration")
    }

    @Test
    fun unknownAndNonUuidIdsAreNotFound() = runBlocking<Unit> {
        val none = ScriptedTransport()
        val repository = repo(none)
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "application_not_found")),
            repository.loadApplication("app-data-analyst")
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "opportunity_not_found")),
            repository.loadTarget("opp-data-analyst")
        )
        TerminalReport.expectEquals(feature, 0, none.requests.size)
        val empty = ScriptedTransport().respond(200, "[]").respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "application_not_found")),
            repo(empty).loadApplication(app1)
        )
        TerminalReport.step(feature, "not found without a request, and not found after two empty reads")
    }
}
''')

put(TEST + "/repository/RealActivityProgramHomeTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealActivityRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealHomeRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProgramRepository
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealActivityProgramHomeTest {

    private val feature = "RealActivityProgramHome"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val app1 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val app2 = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"
    private val reg1 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"

    private fun gateway(transport: ScriptedTransport) =
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)

    private fun titleOf(name: String) =
        """{"title":"$name","company_name":"Nile Analytics","organizer_name":null}"""

    @Test
    fun activityFeedMapsAllThreeLists() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(
                200,
                """[{"id":"$app1","status":"INTERVIEW","applied_at":"2026-11-20T10:00:00+00:00","opportunities":${titleOf("Data Analyst")}},
                {"id":"$app2","status":"SAMPLE_ACCEPTED","applied_at":"2026-11-10T10:00:00+00:00","opportunities":${titleOf("BI Intern")}}]"""
            )
            .respond(
                200,
                """[{"id":"$reg1","status":"WAITLISTED","registered_at":"2026-11-18T10:00:00+00:00","opportunities":${titleOf("SQL Foundations")}},
                {"id":"$idA","status":"CANCELLED","registered_at":"2026-11-17T10:00:00+00:00","opportunities":${titleOf("Power BI")}},
                {"id":"$app2","status":"REGISTERED","registered_at":"2026-11-16T10:00:00+00:00","opportunities":${titleOf("Excel")}}]"""
            )
            .respond(
                200,
                """[{"opportunity_id":"$idA","saved_at":"2026-11-19T10:00:00+00:00","opportunities":${titleOf("Graduate Program")}}]"""
            )
        val feed = TerminalReport.expectSuccess(feature, RealActivityRepository(gateway(transport)).loadFeed())
        TerminalReport.expectEquals(
            feature,
            listOf(ActivityRecordStatus.INTERVIEW, ActivityRecordStatus.ACCEPTED),
            feed.applications.map { it.status }
        )
        TerminalReport.expectEquals(
            feature,
            listOf(ActivityRecordStatus.UNDER_REVIEW, ActivityRecordStatus.WITHDRAWN, ActivityRecordStatus.ACCEPTED),
            feed.registrations.map { it.status }
        )
        TerminalReport.expectEquals(feature, listOf(idA), feed.saved.map { it.id })
        TerminalReport.expectEquals(feature, "N", feed.applications[0].organizationInitial)
        TerminalReport.expectEquals(feature, "Data Analyst", feed.applications[0].title)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("order=applied_at.desc"), "order")
        TerminalReport.step(feature, "applications, registrations and saved")

        val failing = ScriptedTransport().respond(200, "[]").fail(java.io.IOException("down"))
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.NoInternet),
            RealActivityRepository(gateway(failing)).loadFeed()
        )
        TerminalReport.step(feature, "offline")
    }

    private fun program(type: String = "TRAINING") =
        """{"id":"$idA","type":"$type","title":"Python Basics","company_name":null,"organizer_name":"Academy",
        "attendance_mode":"ONLINE","location":null,"start_at":"2026-12-05T09:00:00+00:00","deadline":null,
        "end_at":null,"capacity":20,"registered_count":18,"waitlist_enabled":true,
        "opportunity_skills":[{"skill_id":"PYTHON","skills":{"canonical_name":"Python"}}]}"""

    private val clock = FixedClock(1_795_000_000L)

    @Test
    fun programDetailShowsMyRegistration() = runBlocking<Unit> {
        val registered = ScriptedTransport()
            .respond(200, "[" + program() + "]")
            .respond(200, """[{"id":"$reg1","status":"WAITLISTED"}]""")
        val detail = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(registered), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(feature, RegistrationStatus.WAITLISTED, detail.status)
        TerminalReport.expectEquals(feature, reg1, detail.registrationId)
        TerminalReport.expectEquals(feature, "Online", detail.program.modeShort)
        TerminalReport.expectEquals(feature, "متاح 2 من 20 مقعد", detail.program.seatsNote)
        TerminalReport.expectEquals(feature, listOf("Python"), detail.program.skills)
        TerminalReport.expectEquals(feature, "Academy", detail.program.organizationName)
        TerminalReport.expectEquals(feature, false, detail.program.seatsConfirmed)
        TerminalReport.step(feature, "registered program")

        val none = ScriptedTransport().respond(200, "[" + program() + "]").respond(200, "[]")
        val unregistered = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(none), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(feature, RegistrationStatus.CANCELLED, unregistered.status)
        TerminalReport.expectEquals(feature, null, unregistered.registrationId)
        TerminalReport.step(feature, "no registration")

        val job = ScriptedTransport().respond(200, "[" + program("JOB") + "]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "program_not_found")),
            RealProgramRepository(gateway(job), clock).loadProgram(idA)
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Validation(code = "program_not_found")),
            RealProgramRepository(gateway(ScriptedTransport()), clock).loadProgram("prog-python")
        )
        TerminalReport.step(feature, "not a training, and non-UUID id")
    }

    private fun registration(status: String, history: String) =
        """{"id":"$reg1","status":"$status","registered_at":"2026-11-20T10:00:00+00:00","opportunity_id":"$idA",
        "opportunities":${program()},"event_registration_status_history":[$history]}"""

    @Test
    fun cancelRegistrationCallsTheRpcAndRereads() = runBlocking<Unit> {
        val registeredEvent = """{"new_status":"REGISTERED","changed_at":"2026-11-20T10:00:00+00:00"}"""
        val cancelledEvent = """{"new_status":"CANCELLED","changed_at":"2026-11-21T10:00:00+00:00"}"""
        val transport = ScriptedTransport()
            .respond(200, "[" + registration("REGISTERED", registeredEvent) + "]")
            .respond(200, """{"id":"$reg1","status":"CANCELLED"}""")
            .respond(200, "[" + registration("CANCELLED", "$cancelledEvent,$registeredEvent") + "]")
        val result = TerminalReport.expectSuccess(
            feature,
            RealProgramRepository(gateway(transport), clock).cancelRegistration(reg1)
        )
        val rpc = transport.requests[1]
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/cancel_event_registration", rpc.url)
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", rpc.body)
        TerminalReport.expectEquals(feature, RegistrationStatus.CANCELLED, result.status)
        TerminalReport.expectEquals(feature, false, result.canCancel)
        TerminalReport.expectEquals(
            feature,
            listOf(RegistrationEventTitle.CONFIRMED, RegistrationEventTitle.CANCELLED),
            result.events.map { it.titleRes }
        )
        TerminalReport.step(feature, "cancel registration")
    }

    private fun homeRecommendation() =
        """{"opportunity_id":"$idA","score":88.5,"opportunities":{"id":"$idA","type":"JOB","title":"Data Analyst",
        "company_name":"Nile Analytics","organizer_name":null}}"""

    private fun homeScript(recommendations: String) = ScriptedTransport()
        .respond(200, """[{"full_name":"Sara Hassan (demo)"}]""")
        .respond(200, """[{"major":"Information Systems","department":null}]""")
        .respond(200, """{"profile_completion":{"percent":78,"missing_fields":["skills"]},"skills_count":0}""")
        .respond(200, "[]")
        .respond(200, """[{"id":"$app1"}]""")
        .respond(200, recommendations)

    private val latestApplication =
        """[{"id":"$app1","status":"ACCEPTED","applied_at":"2026-11-20T10:00:00+00:00","opportunities":{"title":"Data Analyst"}}]"""

    @Test
    fun homeIsComposedFromProfileInsightsRecommendationsAndActivity() = runBlocking<Unit> {
        val transport = homeScript("[" + homeRecommendation() + "]").respond(200, latestApplication)
        val repository = RealHomeRepository(gateway(transport)) { "user-1" }
        val home = TerminalReport.expectSuccess(feature, repository.loadHome())
        TerminalReport.expectEquals(feature, "Sara Hassan (demo)", home.displayName)
        TerminalReport.expectEquals(feature, "S", home.avatarInitial)
        TerminalReport.expectEquals(feature, "Information Systems", home.program)
        TerminalReport.expectEquals(feature, 78, home.completion.percent)
        TerminalReport.expectEquals(feature, listOf(CompletionItem.PROJECT, CompletionItem.SKILL), home.completion.missingItems)
        val recommendation = home.recommendations.single()
        TerminalReport.expectEquals(feature, idA, recommendation.id)
        TerminalReport.expectEquals(feature, 89, recommendation.score)
        TerminalReport.expectEquals(feature, RecommendationKind.JOB, recommendation.kind)
        TerminalReport.expectEquals(feature, "Nile Analytics", recommendation.source)
        TerminalReport.expectEquals(feature, ActivityStatus.ACCEPTED, home.latestActivity?.status)
        TerminalReport.expectEquals(feature, app1, home.latestActivity?.id)
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("id=eq.user-1"), "profile filter")
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/rpc/get_my_insights", transport.requests[2].url)
        TerminalReport.expectTrue(feature, transport.requests[6].url.contains("status=neq.WITHDRAWN"), "skip withdrawn")
        TerminalReport.step(feature, "home composed")
    }

    @Test
    fun emptyRecommendationsTriggerTheRecommendFunctionOnce() = runBlocking<Unit> {
        val transport = homeScript("[]")
            .respond(200, "{}")
            .respond(200, "[" + homeRecommendation() + "]")
            .respond(200, "[]")
        val home = TerminalReport.expectSuccess(
            feature,
            RealHomeRepository(gateway(transport)) { "user-1" }.loadHome()
        )
        TerminalReport.expectEquals(feature, 1, home.recommendations.size)
        TerminalReport.expectEquals(feature, null, home.latestActivity)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/functions/v1/recommend", transport.requests[6].url)
        TerminalReport.expectEquals(feature, "POST", transport.requests[6].method)
        TerminalReport.step(feature, "recommend called, then re-read")

        val failing = homeScript("[]").respond(500, "{}").respond(200, "[]")
        val still = TerminalReport.expectSuccess(
            feature,
            RealHomeRepository(gateway(failing)) { "user-1" }.loadHome()
        )
        TerminalReport.expectEquals(feature, 0, still.recommendations.size)
        TerminalReport.step(feature, "recommend failure does not break home")
    }

    @Test
    fun homeNeedsASession() = runBlocking<Unit> {
        val transport = ScriptedTransport()
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            RealHomeRepository(gateway(transport)) { null }.loadHome()
        )
        TerminalReport.expectEquals(feature, 0, transport.requests.size)
        TerminalReport.step(feature, "no session")
    }
}
''')

# ------------------------------------------------------------------------ README
README = "README.txt"
BODY = r'''
== Round 31: applications, activity, programs and Home from local Supabase ==
Real only when SUPABASE_URL and SUPABASE_ANON_KEY are set (see round 29). Otherwise fakes.
Shared plumbing: BackendGateway (table reads, RPC rows, Edge Functions) and AppRows.
ApiClient now puts the business code of a PostgREST error (PT404/PT409/PT422 carry it in
`message`) into AppError.code: CV_REQUIRED, NOT_ELIGIBLE, ALREADY_APPLIED, CANNOT_WITHDRAW, ...

Per-screen contract:
- Apply (12): target from opportunities (requires_cv). CV library = cv_documents (the backend
  accepts only an ACTIVE CV of the same account). JOB / INTERNSHIP: rpc/apply_for_job. TRAINING:
  rpc/register_for_event (the registration is shown as an application, id = registration id).
- Application detail (13): applications + application_status_history. SHORTLISTED / INTERVIEW and
  unknown statuses show as "under review" (ApplicationStatus has no value for them).
  Withdraw: rpc/withdraw_application, or rpc/cancel_event_registration for a registration.
- Activity (14): applications, event_registrations, saved_opportunities, newest first (max 100 each).
  Registration: REGISTERED = accepted, WAITLISTED = under review, CANCELLED = withdrawn.
- Program (15/16): id = opportunity id (TRAINING only). No registration = status CANCELLED and
  registrationId null. Registration (17/18): event_registrations + event_registration_status_history,
  cancel = rpc/cancel_event_registration.
- Home (07): profiles + graduate_profiles + rpc/get_my_insights (percent) + recommendations
  (top 5; if empty, functions/v1/recommend is called once) + the latest non-withdrawn application.
- Non-UUID ids (from screens still on fakes) show "not found" without a request.
- Still fake: CV screens (upload needs Storage + a file picker), profile, skills, notifications,
  insights, settings, recommendations list, community, company, faculty and admin screens.
'''
if not os.path.exists(README):
    print("README   README.txt not found: section skipped")
else:
    text = open(README, encoding="utf-8").read()
    if "Round 31: applications" in text:
        print("already  README.txt")
    else:
        open(README, "w", encoding="utf-8").write(text.rstrip("\n") + "\n" + BODY)
        changed.append(README)
        print("patched  README.txt")

print("")
print("Done. %d file(s) written or patched. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("Then reinstall and sign in with graduate.demo@alumni.test.")
