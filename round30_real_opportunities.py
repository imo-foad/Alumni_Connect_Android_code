#!/usr/bin/env python3
"""
Round 30: opportunities (list, detail, save/unsave) from local Supabase.

Run from the project root (the folder that contains `app/`), AFTER round 29:
    python3 round30_real_opportunities.py

Idempotent. Static edit only: nothing compiled, nothing tested.
No new dependencies. Everything outside OpportunityRepository stays on fakes.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

if not os.path.isdir("app/src/main"):
    sys.exit("run this from the project root (the folder that contains app/)")
if not os.path.exists(MAIN + "/core/network/ApiClient.kt") or \
        not os.path.exists(MAIN + "/data/repository/RealAuthRepository.kt"):
    sys.exit("round 29 (real sign-in) is not applied here: run round29_real_auth.py first")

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


# ------------------------------------------------------------ ApiClient: GET/DELETE
patch(
    MAIN + "/core/network/ApiClient.kt",
    "suspend fun get(",
    [
        (
            "import com.example.alumni_connect_ai_redesign.core.json.MiniJson\n",
            "import com.example.alumni_connect_ai_redesign.core.json.MiniJson\n"
            "import java.net.URLEncoder\n",
        ),
        (
            "    /** بيرجّع الـ JSON المقروء (أو null لو الرد فاضي). */\n"
            "    suspend fun post(path: String, body: Map<String, Any?>, auth: ApiAuth = ApiAuth.None): Any? {\n"
            "        val headers = linkedMapOf(\n",
            "    /** بيرجّع الـ JSON المقروء (أو null لو الرد فاضي). */\n"
            "    suspend fun post(\n"
            "        path: String,\n"
            "        body: Map<String, Any?>,\n"
            "        auth: ApiAuth = ApiAuth.None,\n"
            "        extraHeaders: Map<String, String> = emptyMap()\n"
            "    ): Any? = request(\"POST\", path, body, auth, extraHeaders)\n"
            "\n"
            "    /** قراءة PostgREST. [query] بيتشفّر هنا، فمتبعتش قيم مشفّرة. */\n"
            "    suspend fun get(\n"
            "        path: String,\n"
            "        query: Map<String, String> = emptyMap(),\n"
            "        auth: ApiAuth = ApiAuth.Session\n"
            "    ): Any? = request(\"GET\", path + queryString(query), null, auth, emptyMap())\n"
            "\n"
            "    /** حذف PostgREST. لازم [query] فيه فلتر دايماً. */\n"
            "    suspend fun delete(\n"
            "        path: String,\n"
            "        query: Map<String, String>,\n"
            "        auth: ApiAuth = ApiAuth.Session\n"
            "    ): Any? = request(\"DELETE\", path + queryString(query), null, auth, emptyMap())\n"
            "\n"
            "    private fun queryString(query: Map<String, String>): String {\n"
            "        if (query.isEmpty()) return \"\"\n"
            "        return \"?\" + query.entries.joinToString(\"&\") { (name, value) ->\n"
            "            URLEncoder.encode(name, \"UTF-8\") + \"=\" + URLEncoder.encode(value, \"UTF-8\")\n"
            "        }\n"
            "    }\n"
            "\n"
            "    private suspend fun request(\n"
            "        method: String,\n"
            "        path: String,\n"
            "        body: Map<String, Any?>?,\n"
            "        auth: ApiAuth,\n"
            "        extraHeaders: Map<String, String>\n"
            "    ): Any? {\n"
            "        val headers = linkedMapOf(\n",
        ),
        (
            "        when (auth) {\n            ApiAuth.None -> Unit",
            "        headers.putAll(extraHeaders)\n        when (auth) {\n            ApiAuth.None -> Unit",
        ),
        (
            "            HttpRequest(\"POST\", config.urlFor(path), headers, MiniJson.write(body))\n",
            "            HttpRequest(method, config.urlFor(path), headers, body?.let { MiniJson.write(it) })\n",
        ),
    ],
)

# ------------------------------------------------------------------ small helpers
put(MAIN + "/core/security/JwtClaims.kt", r'''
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
''')

put(MAIN + "/data/remote/PostgresTimestamp.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote

/**
 * PostgREST بيرجّع `2026-12-31T10:00:00.123456+00:00` (ميكروثانية). `Iso8601`
 * بيقرأ مللي ثانية بس، فبنقصّ الكسر لـ ٣ أرقام قبل القراءة.
 */
object PostgresTimestamp {

    private val fraction = Regex("\\.(\\d+)")

    fun parseMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim().replace(' ', 'T')
        val normalized = fraction.replace(text) { match ->
            "." + match.groupValues[1].padEnd(3, '0').take(3)
        }
        return Iso8601.parseMillisOrNull(normalized)
    }
}
''')

# ---------------------------------------------------------------------- DTOs
put(MAIN + "/data/remote/dto/OpportunityDtos.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote.dto

import com.example.alumni_connect_ai_redesign.core.json.MiniJson

/** صف من `rest/v1/opportunities` مع job_details و opportunity_skills المضمّنين. */
data class OpportunityRowDto(
    val id: String,
    val type: String?,
    val title: String,
    val company_name: String?,
    val organizer_name: String?,
    val company_verification_status: String?,
    val description: String?,
    val status: String?,
    val location: String?,
    val attendance_mode: String?,
    val deadline: String?,
    val start_at: String?,
    val end_at: String?,
    val created_at: String?,
    /** null = العمود مش موجود في الرد. */
    val requires_cv: Boolean?,
    val employment_type: String?,
    val skills: List<OpportunitySkillRowDto>
)

data class OpportunitySkillRowDto(
    val skill_id: String,
    val is_required: Boolean,
    val name: String?
)

object OpportunityDtoParser {

    /** null لو الرد مش قايمة صفوف سليمة (id و title لازم يكونوا موجودين). */
    fun rows(json: Any?): List<OpportunityRowDto>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { item ->
            val obj = MiniJson.asObject(item) ?: return null
            row(obj) ?: return null
        }
    }

    /** عمود نصي من كل صف (مثلاً `opportunity_id` أو `skill_id`). */
    fun column(json: Any?, name: String): List<String>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { item ->
            (MiniJson.asObject(item)?.get(name) as? String) ?: return null
        }
    }

    fun strings(json: Any?): List<String>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { (it as? String) ?: return null }
    }

    private fun row(obj: Map<String, Any?>): OpportunityRowDto? {
        val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val title = obj["title"] as? String ?: return null
        val details = obj["job_details"]
        val jobDetails = MiniJson.asObject(details)
            ?: MiniJson.asList(details)?.firstOrNull()?.let { MiniJson.asObject(it) }
        val skills = MiniJson.asList(obj["opportunity_skills"]).orEmpty().mapNotNull { entry ->
            val skill = MiniJson.asObject(entry) ?: return@mapNotNull null
            val skillId = skill["skill_id"] as? String ?: return@mapNotNull null
            OpportunitySkillRowDto(
                skill_id = skillId,
                is_required = skill["is_required"] as? Boolean ?: false,
                name = MiniJson.asObject(skill["skills"])?.get("canonical_name") as? String
            )
        }
        return OpportunityRowDto(
            id = id,
            type = obj["type"] as? String,
            title = title,
            company_name = obj["company_name"] as? String,
            organizer_name = obj["organizer_name"] as? String,
            company_verification_status = obj["company_verification_status"] as? String,
            description = obj["description"] as? String,
            status = obj["status"] as? String,
            location = obj["location"] as? String,
            attendance_mode = obj["attendance_mode"] as? String,
            deadline = obj["deadline"] as? String,
            start_at = obj["start_at"] as? String,
            end_at = obj["end_at"] as? String,
            created_at = obj["created_at"] as? String,
            requires_cv = obj["requires_cv"] as? Boolean,
            employment_type = jobDetails?.get("employment_type") as? String,
            skills = skills
        )
    }
}
''')

put(MAIN + "/data/mapper/OpportunityMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityRowDto
import com.example.alumni_connect_ai_redesign.domain.model.DocumentKind
import com.example.alumni_connect_ai_redesign.domain.model.DocumentRequirement
import com.example.alumni_connect_ai_redesign.domain.model.Eligibility
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillRequirement

/** التحويل الوحيد من صفوف الفرص لنماذج الدومين. */
object OpportunityMapper {

    /**
     * - JOB و INTERNSHIP زي ما هم، وأي نوع تاني (TRAINING) = PROGRAM.
     * - مفتوحة = status ACTIVE والموعد النهائي لسه ما عداش.
     * - مفيش موعد نهائي = بنستخدم end_at ثم start_at، ولو مفيش = 0.
     * - ما فيش عمود requires_cv (باك إند أقدم) = المطلوب CV للوظيفة والتدريب الداخلي.
     */
    fun toOpportunity(dto: OpportunityRowDto, saved: Boolean, nowMillis: Long): Opportunity {
        val kind = when (dto.type) {
            "JOB" -> OpportunityKind.JOB
            "INTERNSHIP" -> OpportunityKind.INTERNSHIP
            else -> OpportunityKind.PROGRAM
        }
        val deadline = PostgresTimestamp.parseMillis(dto.deadline)
        val open = dto.status == "ACTIVE" && (deadline == null || deadline >= nowMillis)
        val organization = dto.company_name?.takeIf { it.isNotBlank() }
            ?: dto.organizer_name?.takeIf { it.isNotBlank() }
            ?: ""
        return Opportunity(
            id = dto.id,
            title = dto.title,
            organizationName = organization,
            organizationInitial = organization.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "؟",
            organizationVerified = dto.company_verification_status == "VERIFIED",
            location = locationLabel(dto),
            kind = kind,
            employmentType = when (dto.employment_type) {
                "FULL_TIME" -> EmploymentType.FULL_TIME
                "PART_TIME" -> EmploymentType.PART_TIME
                else -> EmploymentType.FLEXIBLE
            },
            status = if (open) OpportunityStatus.OPEN else OpportunityStatus.CLOSED,
            deadlineEpochMillis = deadline
                ?: PostgresTimestamp.parseMillis(dto.end_at)
                ?: PostgresTimestamp.parseMillis(dto.start_at)
                ?: 0L,
            publishedAtEpochMillis = PostgresTimestamp.parseMillis(dto.created_at) ?: 0L,
            isSaved = saved,
            requiresCv = dto.requires_cv ?: (kind != OpportunityKind.PROGRAM)
        )
    }

    fun toDetail(
        dto: OpportunityRowDto,
        saved: Boolean,
        nowMillis: Long,
        eligibilityFailures: List<String>,
        hasActiveCv: Boolean,
        ownedSkillIds: Set<String>
    ): OpportunityDetail {
        val opportunity = toOpportunity(dto, saved, nowMillis)
        return OpportunityDetail(
            opportunity = opportunity,
            eligibility = Eligibility(
                isEligible = opportunity.status == OpportunityStatus.OPEN && eligibilityFailures.isEmpty(),
                hasActiveCv = hasActiveCv
            ),
            documents = if (opportunity.requiresCv) {
                listOf(DocumentRequirement(kind = DocumentKind.ACTIVE_CV, isMandatory = true))
            } else {
                emptyList()
            },
            skills = dto.skills
                .sortedByDescending { it.is_required }
                .map { SkillRequirement(name = it.name ?: it.skill_id, matched = it.skill_id in ownedSkillIds) },
            description = dto.description.orEmpty()
        )
    }

    private fun locationLabel(dto: OpportunityRowDto): String = when {
        !dto.location.isNullOrBlank() -> dto.location
        dto.attendance_mode == "ONLINE" -> "أونلاين"
        dto.attendance_mode == "HYBRID" -> "هجين"
        else -> ""
    }
}
''')

put(MAIN + "/data/repository/RealOpportunityRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.core.network.ApiAuth
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.data.mapper.OpportunityMapper
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityDtoParser
import com.example.alumni_connect_ai_redesign.data.remote.dto.OpportunityRowDto
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository

/**
 * الفرص من PostgREST على Supabase المحلي.
 *
 * - القايمة: `rest/v1/opportunities` (JOB و INTERNSHIP و TRAINING، الأحدث الأول،
 *   حد أقصى ١٠٠) + `rest/v1/saved_opportunities` لعلامة المحفوظ.
 * - التفاصيل: الصف + المحفوظ + `rpc/get_opportunity_eligibility` + الـ CV النشط
 *   (`cv_documents`) + مهارات الخريج (`graduate_skills`) لتحديد المهارات المطابقة.
 * - الحفظ: POST على `saved_opportunities` بـ `graduate_id` من توكن الجلسة، والإلغاء
 *   DELETE بفلتر `opportunity_id`. الـ RLS هو اللي بيقصرها على صاحب الحساب.
 * - التقديم لسه على التنفيذ الوهمي في الجولة دي.
 * - لو الباك إند ما فيهوش عمودي `company_verification_status` / `requires_cv`
 *   (400 على الاستعلام الكامل) بنعيد الاستعلام من غيرهم وبنفتكر ده.
 * - المعرّف اللي مش UUID (مثلاً من شاشة لسه وهمية) = "غير موجودة" من غير نداء.
 */
class RealOpportunityRepository(
    private val api: ApiClient,
    private val currentUserId: suspend () -> String?,
    private val clock: AppClock,
    private val dispatchers: AppDispatchers
) : OpportunityRepository {

    @Volatile
    private var extendedColumns = true

    override suspend fun loadOpportunities(): AppResult<List<Opportunity>> {
        val rows = when (
            val result = fetchRows(
                mapOf(
                    "type" to "in.(JOB,INTERNSHIP,TRAINING)",
                    "order" to "created_at.desc",
                    "limit" to LIST_LIMIT.toString()
                )
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (val result = fetchSavedIds(null)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val now = nowMillis()
        return AppResult.Success(rows.map { OpportunityMapper.toOpportunity(it, it.id in saved, now) })
    }

    override suspend fun loadOpportunity(id: String): AppResult<OpportunityDetail> {
        if (!isUuid(id)) return notFound()
        val dto = when (val result = fetchOne(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val saved = when (val result = fetchSavedIds(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> id in result.value
        }
        val failures = when (val result = fetchEligibilityFailures(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val hasCv = when (
            val result = fetchList(
                CV_PATH,
                mapOf("select" to "id", "is_active" to "eq.true", "limit" to "1")
            )
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value.isNotEmpty()
        }
        val owned = when (val result = fetchList(MY_SKILLS_PATH, mapOf("select" to "skill_id"))) {
            is AppResult.Failure -> return result
            is AppResult.Success ->
                OpportunityDtoParser.column(result.value, "skill_id")?.toSet().orEmpty()
        }
        return AppResult.Success(
            OpportunityMapper.toDetail(dto, saved, nowMillis(), failures, hasCv, owned)
        )
    }

    override suspend fun toggleSaved(id: String): AppResult<Opportunity> {
        if (!isUuid(id)) return notFound()
        val wasSaved = when (val result = fetchSavedIds(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> id in result.value
        }
        val nowSaved = !wasSaved
        if (nowSaved) {
            val userId = currentUserId()?.takeIf { it.isNotBlank() }
                ?: return AppResult.Failure(AppError.Unauthorized)
            val inserted = apiCall(dispatchers) {
                api.post(
                    SAVED_PATH,
                    mapOf("graduate_id" to userId, "opportunity_id" to id),
                    ApiAuth.Session
                )
            }
            // 409 = اتحفظت قبل كده (unique): النتيجة المطلوبة متحققة.
            if (inserted is AppResult.Failure && inserted.error !is AppError.Conflict) {
                return AppResult.Failure(inserted.error)
            }
        } else {
            val deleted = apiCall(dispatchers) {
                api.delete(SAVED_PATH, mapOf("opportunity_id" to "eq.$id"))
            }
            if (deleted is AppResult.Failure) return AppResult.Failure(deleted.error)
        }
        val dto = when (val result = fetchOne(id)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        return AppResult.Success(OpportunityMapper.toOpportunity(dto, nowSaved, nowMillis()))
    }

    private suspend fun fetchOne(id: String): AppResult<OpportunityRowDto> {
        val rows = when (val result = fetchRows(mapOf("id" to "eq.$id", "limit" to "1"))) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val row = rows.firstOrNull() ?: return notFound()
        return AppResult.Success(row)
    }

    private suspend fun fetchRows(filters: Map<String, String>): AppResult<List<OpportunityRowDto>> {
        val first = queryRows(filters, extendedColumns)
        if (extendedColumns && first is AppResult.Failure && first.error is AppError.Validation) {
            val retry = queryRows(filters, false)
            if (retry is AppResult.Success) extendedColumns = false
            return retry
        }
        return first
    }

    private suspend fun queryRows(
        filters: Map<String, String>,
        extended: Boolean
    ): AppResult<List<OpportunityRowDto>> {
        val select = if (extended) SELECT_FULL else SELECT_BASIC
        val json = when (val raw = apiCall(dispatchers) { api.get(OPPORTUNITIES_PATH, filters + ("select" to select)) }) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val rows = OpportunityDtoParser.rows(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(rows)
    }

    /** معرّفات الفرص المحفوظة (كلها، أو فرصة واحدة لو [only] موجود). */
    private suspend fun fetchSavedIds(only: String?): AppResult<Set<String>> {
        val query = linkedMapOf("select" to "opportunity_id")
        if (only != null) query["opportunity_id"] = "eq.$only"
        val list = when (val result = fetchList(SAVED_PATH, query)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        val ids = OpportunityDtoParser.column(list, "opportunity_id")
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(ids.toSet())
    }

    private suspend fun fetchEligibilityFailures(id: String): AppResult<List<String>> {
        val json = when (
            val raw = apiCall(dispatchers) {
                api.post(ELIGIBILITY_RPC, mapOf("p_opportunity_id" to id), ApiAuth.Session)
            }
        ) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val failures = OpportunityDtoParser.strings(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(failures)
    }

    /** قراءة قايمة JSON خام. بترجّع القايمة نفسها عشان الـ parser يشتغل عليها. */
    private suspend fun fetchList(path: String, query: Map<String, String>): AppResult<List<Any?>> {
        val json = when (val raw = apiCall(dispatchers) { api.get(path, query) }) {
            is AppResult.Failure -> return AppResult.Failure(raw.error)
            is AppResult.Success -> raw.value
        }
        val list = MiniJson.asList(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(list)
    }

    private fun nowMillis(): Long = clock.nowEpochSeconds() * 1_000L

    private fun isUuid(value: String): Boolean = UUID_PATTERN.matches(value)

    private fun notFound(): AppResult.Failure =
        AppResult.Failure(AppError.Validation(code = OPPORTUNITY_NOT_FOUND_CODE))

    companion object {
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
        private const val LIST_LIMIT = 100
        private const val OPPORTUNITIES_PATH = "rest/v1/opportunities"
        private const val SAVED_PATH = "rest/v1/saved_opportunities"
        private const val CV_PATH = "rest/v1/cv_documents"
        private const val MY_SKILLS_PATH = "rest/v1/graduate_skills"
        private const val ELIGIBILITY_RPC = "rest/v1/rpc/get_opportunity_eligibility"

        private const val SELECT_BASIC =
            "id,type,title,company_name,organizer_name,description,status,location," +
                "attendance_mode,deadline,start_at,end_at,created_at," +
                "job_details(employment_type)," +
                "opportunity_skills(skill_id,is_required,skills(canonical_name))"
        private const val SELECT_FULL =
            "id,type,title,company_name,organizer_name,company_verification_status," +
                "description,status,location,attendance_mode,deadline,start_at,end_at," +
                "created_at,requires_cv,job_details(employment_type)," +
                "opportunity_skills(skill_id,is_required,skills(canonical_name))"

        private val UUID_PATTERN =
            Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")
    }
}
''')

# ------------------------------------------------------------- container switch
patch(
    MAIN + "/core/di/AppContainer.kt",
    "RealOpportunityRepository",
    [
        (
            "import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository\n",
            "import com.example.alumni_connect_ai_redesign.core.security.JwtClaims\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealAuthRepository\n"
            "import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository\n",
        ),
        (
            "    override val opportunityRepository: OpportunityRepository by lazy {\n"
            "        FakeOpportunityRepository(dispatchers = dispatchers)\n"
            "    }\n",
            "    override val opportunityRepository: OpportunityRepository by lazy {\n"
            "        if (supabase == null) {\n"
            "            FakeOpportunityRepository(dispatchers = dispatchers)\n"
            "        } else {\n"
            "            RealOpportunityRepository(\n"
            "                api = apiClient,\n"
            "                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },\n"
            "                clock = clock,\n"
            "                dispatchers = dispatchers\n"
            "            )\n"
            "        }\n"
            "    }\n",
        ),
    ],
)

# ------------------------------------------------------------------------ tests
JWT = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyLXV1aWQtMSIsInJvbGUiOiJhdXRoZW50aWNhdGVkIn0.sig"

put(TEST + "/repository/OpportunityRemoteHelpersTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.core.security.JwtClaims
import com.example.alumni_connect_ai_redesign.data.remote.PostgresTimestamp
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OpportunityRemoteHelpersTest {

    private val feature = "OpportunityRemote"

    @Test
    fun jwtSubjectIsReadWithoutVerification() = TerminalReport.case(feature, "JwtClaims subject") {
        TerminalReport.expectEquals(feature, "user-uuid-1", JwtClaims.subject("__JWT__"))
        TerminalReport.expectTrue(feature, JwtClaims.subject("not-a-jwt") == null, "no dots")
        TerminalReport.expectTrue(feature, JwtClaims.subject("a.@@@.c") == null, "bad base64")
        TerminalReport.expectTrue(feature, JwtClaims.subject("a.e30.c") == null, "no sub claim")
    }

    @Test
    fun postgresTimestampsKeepMillisecondPrecision() = TerminalReport.case(feature, "PostgresTimestamp") {
        TerminalReport.expectEquals(feature, 1798711200000L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00+00:00"))
        TerminalReport.expectEquals(feature, 1798711200123L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00.123456+00:00"))
        TerminalReport.expectEquals(feature, 1798711200500L, PostgresTimestamp.parseMillis("2026-12-31T10:00:00.5+00:00"))
        TerminalReport.expectEquals(feature, 1798711200000L, PostgresTimestamp.parseMillis("2026-12-31 10:00:00+00:00"))
        TerminalReport.expectTrue(feature, PostgresTimestamp.parseMillis(null) == null, "null")
        TerminalReport.expectTrue(feature, PostgresTimestamp.parseMillis("garbage") == null, "garbage")
    }

    @Test
    fun getAndDeleteEncodeTheQueryAndKeepHeaders() = runBlocking<Unit> {
        val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
        val transport = ScriptedTransport().respond(200, "[]").respond(204, "").respond(201, "")
        val api = ApiClient(config, transport) { "tok" }
        api.get("rest/v1/opportunities", mapOf("type" to "in.(JOB,INTERNSHIP)", "limit" to "5"))
        api.delete("rest/v1/saved_opportunities", mapOf("opportunity_id" to "eq.abc"))
        api.post("rest/v1/x", emptyMap(), extraHeaders = mapOf("Prefer" to "return=minimal"))
        val (get, delete, post) = transport.requests
        TerminalReport.expectEquals(feature, "GET", get.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/opportunities?type=in.%28JOB%2CINTERNSHIP%29&limit=5",
            get.url
        )
        TerminalReport.expectTrue(feature, get.body == null, "GET has no body")
        TerminalReport.expectEquals(feature, "Bearer tok", get.headers["Authorization"])
        TerminalReport.expectEquals(feature, "anon-key", get.headers["apikey"])
        TerminalReport.expectEquals(feature, "DELETE", delete.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/saved_opportunities?opportunity_id=eq.abc",
            delete.url
        )
        TerminalReport.expectEquals(feature, "return=minimal", post.headers["Prefer"])
        TerminalReport.step(feature, "GET, DELETE and extra headers")
    }
}
'''.replace("__JWT__", JWT))

put(TEST + "/repository/RealOpportunityRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.repository.RealOpportunityRepository
import com.example.alumni_connect_ai_redesign.domain.model.DocumentKind
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillRequirement
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealOpportunityRepositoryTest {

    private val feature = "RealOpportunity"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!

    /** 2026-11-18: قبل 2026-12-31 وبعد 2026-11-01. */
    private val clock = FixedClock(1_795_000_000L)

    private val idA = "11111111-1111-1111-1111-111111111111"
    private val idB = "22222222-2222-2222-2222-222222222222"
    private val idC = "33333333-3333-3333-3333-333333333333"

    private fun job(id: String, deadline: String, status: String = "ACTIVE", extra: String = "") =
        """{"id":"$id","type":"JOB","title":"Junior Android Developer","company_name":"Nile Apps (sample)",
        "organizer_name":null,"description":"Build features","status":"$status","location":"Cairo",
        "attendance_mode":"HYBRID","deadline":"$deadline","start_at":null,"end_at":null,
        "created_at":"2026-11-10T08:00:00.250000+00:00","job_details":{"employment_type":"FULL_TIME"},
        "opportunity_skills":[{"skill_id":"KOTLIN","is_required":true,"skills":{"canonical_name":"Kotlin"}},
        {"skill_id":"GIT","is_required":false,"skills":{"canonical_name":"Git"}}]$extra}"""

    private fun training(id: String) =
        """{"id":"$id","type":"TRAINING","title":"Python Basics","company_name":null,"organizer_name":"Academy",
        "description":"","status":"ACTIVE","location":null,"attendance_mode":"ONLINE",
        "deadline":"2026-12-31T10:00:00+00:00","job_details":null,"opportunity_skills":[]}"""

    private fun repo(transport: ScriptedTransport, userId: String? = "user-1") =
        RealOpportunityRepository(
            api = ApiClient(config, transport) { "tok" },
            currentUserId = { userId },
            clock = clock,
            dispatchers = TestDispatchers
        )

    @Test
    fun listMapsRowsAndMarksSavedOnes() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "," + training(idB) + "]")
            .respond(200, """[{"opportunity_id":"$idB"}]""")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        val first = list[0]
        TerminalReport.expectEquals(feature, OpportunityKind.JOB, first.kind)
        TerminalReport.expectEquals(feature, "Nile Apps (sample)", first.organizationName)
        TerminalReport.expectEquals(feature, "N", first.organizationInitial)
        TerminalReport.expectEquals(feature, "Cairo", first.location)
        TerminalReport.expectEquals(feature, EmploymentType.FULL_TIME, first.employmentType)
        TerminalReport.expectEquals(feature, OpportunityStatus.OPEN, first.status)
        TerminalReport.expectEquals(feature, 1798711200000L, first.deadlineEpochMillis)
        TerminalReport.expectEquals(feature, false, first.isSaved)
        TerminalReport.step(feature, "job row")

        val second = list[1]
        TerminalReport.expectEquals(feature, OpportunityKind.PROGRAM, second.kind)
        TerminalReport.expectEquals(feature, "Academy", second.organizationName)
        TerminalReport.expectEquals(feature, "أونلاين", second.location)
        TerminalReport.expectEquals(feature, EmploymentType.FLEXIBLE, second.employmentType)
        TerminalReport.expectEquals(feature, true, second.isSaved)
        TerminalReport.step(feature, "training row, saved flag")

        val request = transport.requests[0]
        TerminalReport.expectTrue(feature, request.url.startsWith("http://10.0.2.2:54321/rest/v1/opportunities?"), "path")
        TerminalReport.expectTrue(feature, request.url.contains("type=in.%28JOB%2CINTERNSHIP%2CTRAINING%29"), "type filter")
        TerminalReport.expectTrue(feature, request.url.contains("order=created_at.desc"), "order")
        TerminalReport.expectEquals(feature, "Bearer tok", request.headers["Authorization"])
        TerminalReport.step(feature, "list request")
    }

    @Test
    fun pastDeadlineOrNonActiveStatusIsClosed() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-11-01T10:00:00+00:00") + "," + job(idB, "2026-12-31T10:00:00+00:00", "CLOSED") + "]")
            .respond(200, "[]")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        TerminalReport.expectEquals(feature, listOf(OpportunityStatus.CLOSED, OpportunityStatus.CLOSED), list.map { it.status })
        TerminalReport.step(feature, "closed by deadline and by status")
    }

    @Test
    fun missingOptionalColumnsFallBackToTheBasicSelect() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(400, """{"code":"42703","message":"column does not exist"}""")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
        val repo = repo(transport)
        val list = TerminalReport.expectSuccess(feature, repo.loadOpportunities())
        TerminalReport.expectTrue(feature, list.single().requiresCv, "a job needs a CV when the column is missing")
        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("requires_cv"), "first try is extended")
        TerminalReport.expectTrue(feature, !transport.requests[1].url.contains("requires_cv"), "retry is basic")
        repo.loadOpportunities()
        TerminalReport.expectTrue(feature, !transport.requests[3].url.contains("requires_cv"), "the fallback is remembered")
        TerminalReport.step(feature, "select fallback")
    }

    @Test
    fun listErrorsKeepTheirMeaning() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            repo(ScriptedTransport().respond(401, """{"code":"PGRST301"}""")).loadOpportunities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.MalformedResponse),
            repo(ScriptedTransport().respond(200, "{}")).loadOpportunities()
        )
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.ServerError(500)),
            repo(ScriptedTransport().respond(500, "")).loadOpportunities()
        )
        val empty = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[]").respond(200, "[]")).loadOpportunities()
        )
        TerminalReport.expectTrue(feature, empty.isEmpty(), "empty catalogue is an empty list")
        TerminalReport.step(feature, "401, malformed, 5xx, empty")
    }

    @Test
    fun detailCombinesRowEligibilityCvAndOwnedSkills() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00", extra = ",\"requires_cv\":true") + "]")
            .respond(200, "[]")
            .respond(200, "[]")
            .respond(200, """[{"id":"cv-1"}]""")
            .respond(200, """[{"skill_id":"KOTLIN"}]""")
        val detail = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunity(idA))
        TerminalReport.expectEquals(feature, "Build features", detail.description)
        TerminalReport.expectEquals(feature, true, detail.eligibility.isEligible)
        TerminalReport.expectEquals(feature, true, detail.eligibility.hasActiveCv)
        TerminalReport.expectEquals(feature, DocumentKind.ACTIVE_CV, detail.documents.single().kind)
        TerminalReport.expectEquals(
            feature,
            listOf(SkillRequirement("Kotlin", true), SkillRequirement("Git", false)),
            detail.skills
        )
        TerminalReport.step(feature, "detail composition")

        TerminalReport.expectTrue(feature, transport.requests[0].url.contains("id=eq.$idA"), "row filter")
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/rpc/get_opportunity_eligibility",
            transport.requests[2].url
        )
        TerminalReport.expectEquals(feature, "{\"p_opportunity_id\":\"$idA\"}", transport.requests[2].body)
        TerminalReport.expectTrue(feature, transport.requests[3].url.contains("is_active=eq.true"), "active cv")
        TerminalReport.step(feature, "detail requests")
    }

    @Test
    fun failedEligibilityMakesTheDetailIneligible() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
            .respond(200, "[]")
            .respond(200, """["DEGREE_NOT_ALLOWED"]""")
            .respond(200, "[]")
            .respond(200, "[]")
        val detail = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunity(idA))
        TerminalReport.expectEquals(feature, false, detail.eligibility.isEligible)
        TerminalReport.expectEquals(feature, false, detail.eligibility.hasActiveCv)
        TerminalReport.step(feature, "ineligible, no CV")
    }

    @Test
    fun unknownOrNonUuidIdsAreNotFound() = runBlocking<Unit> {
        val notFound = AppResult.Failure(AppError.Validation(RealOpportunityRepository.OPPORTUNITY_NOT_FOUND_CODE))
        val quiet = ScriptedTransport()
        TerminalReport.expectEquals(feature, notFound, repo(quiet).loadOpportunity("opp-data-analyst"))
        TerminalReport.expectEquals(feature, notFound, repo(quiet).toggleSaved("opp-data-analyst"))
        TerminalReport.expectEquals(feature, 0, quiet.requests.size)
        TerminalReport.expectEquals(feature, notFound, repo(ScriptedTransport().respond(200, "[]")).loadOpportunity(idC))
        TerminalReport.step(feature, "non-uuid sends nothing; empty row = not found")
    }

    @Test
    fun savingInsertsWithTheUserIdAndReturnsTheSavedOpportunity() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[]")
            .respond(201, "")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val saved = TerminalReport.expectSuccess(feature, repo(transport, userId = "user-1").toggleSaved(idA))
        TerminalReport.expectEquals(feature, true, saved.isSaved)
        val insert = transport.requests[1]
        TerminalReport.expectEquals(feature, "POST", insert.method)
        TerminalReport.expectEquals(feature, "http://10.0.2.2:54321/rest/v1/saved_opportunities", insert.url)
        TerminalReport.expectEquals(feature, "{\"graduate_id\":\"user-1\",\"opportunity_id\":\"$idA\"}", insert.body)
        TerminalReport.step(feature, "save")
    }

    @Test
    fun unsavingDeletesByOpportunityId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"opportunity_id":"$idA"}]""")
            .respond(204, "")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val result = TerminalReport.expectSuccess(feature, repo(transport).toggleSaved(idA))
        TerminalReport.expectEquals(feature, false, result.isSaved)
        val delete = transport.requests[1]
        TerminalReport.expectEquals(feature, "DELETE", delete.method)
        TerminalReport.expectEquals(
            feature,
            "http://10.0.2.2:54321/rest/v1/saved_opportunities?opportunity_id=eq.$idA",
            delete.url
        )
        TerminalReport.step(feature, "unsave")
    }

    @Test
    fun savingEdgeCases() = runBlocking<Unit> {
        val noUser = ScriptedTransport().respond(200, "[]")
        TerminalReport.expectEquals(
            feature,
            AppResult.Failure(AppError.Unauthorized),
            repo(noUser, userId = null).toggleSaved(idA)
        )
        TerminalReport.expectEquals(feature, 1, noUser.requests.size)

        val duplicate = ScriptedTransport()
            .respond(200, "[]")
            .respond(409, """{"code":"23505"}""")
            .respond(200, "[" + job(idA, "2026-12-31T10:00:00+00:00") + "]")
        val result = TerminalReport.expectSuccess(feature, repo(duplicate).toggleSaved(idA))
        TerminalReport.expectEquals(feature, true, result.isSaved)

        val offline = ScriptedTransport().respond(200, "[]").fail(java.io.IOException("down"))
        TerminalReport.expectEquals(feature, AppResult.Failure(AppError.NoInternet), repo(offline).toggleSaved(idA))
        TerminalReport.step(feature, "no user, duplicate, offline")
    }
}
''')

# ------------------------------------------------------------------------ README
README = "README.txt"
BODY = r'''
== Round 30: opportunities from local Supabase (list, details, save/unsave) ==
Real only when SUPABASE_URL and SUPABASE_ANON_KEY are set (see round 29). Otherwise fakes.
Reads PostgREST: rest/v1/opportunities (JOB, INTERNSHIP, TRAINING; newest first; max 100),
saved_opportunities, cv_documents (active CV), graduate_skills, and
rpc/get_opportunity_eligibility. Save = POST saved_opportunities with graduate_id from
the session JWT `sub`; unsave = DELETE by opportunity_id. RLS limits both to the account.

Per-screen contract:
- List: kind JOB / INTERNSHIP, TRAINING shows as PROGRAM. OPEN = ACTIVE and deadline not passed.
  Seeded names carry "(sample)". organizationVerified = company_verification_status == VERIFIED.
- Detail: eligibility = open and no failures from the RPC; hasActiveCv = an active CV row exists;
  skills come from opportunity_skills, matched against the account's graduate_skills.
- A non-UUID id (a fake id from a screen still on fakes) shows "not found" without a request.
- Apply, applications, activity and all other screens still use fakes.
- Seed: the catalogue is empty until supabase/seed/01_skills.sql and 02_catalogue.sql are loaded
  into the local database (22 sample opportunities, deadlines relative to now()).
'''
if not os.path.exists(README):
    print("README   README.txt not found: section skipped")
else:
    text = open(README, encoding="utf-8").read()
    if "Round 30: opportunities" in text:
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
print("Seed (backend repo root, local DB):")
print('  psql "$DB_URL" -v ON_ERROR_STOP=1 -f supabase/seed/01_skills.sql -f supabase/seed/02_catalogue.sql')
