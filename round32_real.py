#!/usr/bin/env python3
"""
Round 32: profile (graduate_profiles, skills, career with set_current_job), notifications
(list, mark read, mark all), career insights, recommendations list, all from local Supabase.
Also: ApplicationStatus gets SHORTLISTED and INTERVIEW.

Run from the project root (the folder that contains `app/`), AFTER round 31:
    python3 round32_real_profile_notifications_insights.py

Idempotent. Static edit only: nothing compiled, nothing tested.
No new dependencies. Screens, ViewModels and repository interfaces are untouched
(the only screen edit is the two status `when` blocks in the application detail screen).
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

if not os.path.isdir("app/src/main"):
    sys.exit("run this from the project root (the folder that contains app/)")
if not os.path.exists(MAIN + "/data/repository/RealActivityRepository.kt"):
    sys.exit("round 31 (real activity) is not applied here: run round31_real_activity.py first")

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




# ----------------------------------------------------------------- infrastructure
patch(MAIN + "/core/network/ApiClient.kt", "suspend fun patch(", [(
    "    private fun queryString(query: Map<String, String>): String {",
    '''    suspend fun patch(
        path: String,
        query: Map<String, String>,
        body: Map<String, Any?>,
        auth: ApiAuth = ApiAuth.Session,
        extraHeaders: Map<String, String> = emptyMap()
    ): Any? = request("PATCH", path + queryString(query), body, auth, extraHeaders)

    private fun queryString(query: Map<String, String>): String {''')])

patch(MAIN + "/data/remote/BackendGateway.kt", "suspend fun insert(", [(
    "    suspend fun function(name: String, body: Map<String, Any?>): AppResult<Any?> =",
    '''    /** INSERT بدون رد (`Prefer: return=minimal`). */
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

    /** DELETE بفلتر. */
    suspend fun remove(path: String, query: Map<String, String>): AppResult<Unit> {
        return when (val raw = apiCall(dispatchers) { api.delete(path, query) }) {
            is AppResult.Failure -> AppResult.Failure(raw.error)
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    suspend fun function(name: String, body: Map<String, Any?>): AppResult<Any?> =''')])

put(MAIN + "/data/remote/AppResultSupport.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.AppResult

/**
 * بيرجّع القيمة لو النتيجة نجحت، ولو فشلت بينفّذ [exit] (عادةً `{ return it }`
 * من الدالة اللي بتنادي) فمفيش `when` متكرر في كل مستودع حقيقي.
 */
inline fun <T> AppResult<T>.getOrReturn(exit: (AppResult<Nothing>) -> Nothing): T = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> exit(this)
}
''')

put(MAIN + "/data/remote/OffsetPaging.kt", r'''
package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest

/**
 * ترقيم بالإزاحة فوق PostgREST: الـ cursor هو رقم الإزاحة كنص.
 *
 * بنطلب `limit + 1` صف من السيرفر؛ لو رجع أكتر من `limit` يبقى فيه صفحة تانية
 * ([Page.hasMore]) والـ cursor الجاي هو `offset + limit`.
 */
object OffsetPaging {
    const val MAX_LIMIT = 100

    fun offset(request: PageRequest): Int = request.cursor?.toIntOrNull()?.takeIf { it >= 0 } ?: 0

    fun limit(request: PageRequest): Int = request.limit.coerceIn(1, MAX_LIMIT)

    /** معاملات `limit` و`offset` بتاعة الطلب (بتطلب صف زيادة). */
    fun query(request: PageRequest): Map<String, String> = linkedMapOf(
        "limit" to (limit(request) + 1).toString(),
        "offset" to offset(request).toString()
    )

    /** [rows] جاية من طلب عمل بـ [query]. */
    fun <T> page(rows: List<T>, request: PageRequest): Page<T> {
        val size = limit(request)
        val hasMore = rows.size > size
        return Page(
            items = rows.take(size),
            hasMore = hasMore,
            nextCursor = if (hasMore) (offset(request) + size).toString() else null
        )
    }

    /** نفس الشكل لقائمة كاملة في الذاكرة. */
    fun <T> slice(all: List<T>, request: PageRequest): Page<T> {
        val start = offset(request).coerceAtMost(all.size)
        return page(all.drop(start).take(limit(request) + 1), request)
    }
}
''')

# ----------------------------------------------------------------------- mappers
put(MAIN + "/data/mapper/ProfileRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.dto.AcademicInfoDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerEntryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerHistoryDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.GraduateProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.ProfessionalProfileDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDto
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * صفوف الملف الشخصي من PostgREST إلى DTOs الموجودة (بعدها [ProfileMapper] زي ما كان).
 *
 * - `employment_status` في السيرفر: SEEKING | EMPLOYED | FREELANCER | ENTREPRENEUR | POSTGRADUATE
 *   | OTHER | NOT_SPECIFIED. النموذج عنده تلاتة بس: EMPLOYED (و FREELANCER و ENTREPRENEUR)،
 *   STUDENT (= POSTGRADUATE)، وأي حاجة تانية SEEKING. عند الحفظ لو الحالة ما اتغيّرتش
 *   بنسيب القيمة الأصلية بدل ما نبدّل FREELANCER بـ EMPLOYED.
 * - `work_preferences`: مفتاح `work_mode` (نص) أو `work_modes` (قائمة). بنكتب الاتنين
 *   ونسيب باقي المفاتيح (زي `preferred_cities`).
 * - `graduate_skills.level` من ١ لـ ٥: ١-٢ مبتدئ، ٣ متوسط، ٤-٥ متقدم. بنكتب ١ و٣ و٥.
 */
object ProfileRowMapper {
    const val GRADUATE_SELECT =
        "profile_id,college,department,major,graduation_year,degree,employment_status," +
            "location,work_preferences,hidden_fields"
    const val SKILL_SELECT = "skill_id,level,years_experience,skills(canonical_name)"
    const val CAREER_SELECT = "id,company_name,job_title,start_date,end_date,is_current"
    private const val AVATAR_FIELD = "avatar_url"

    fun profile(
        userId: String,
        account: Map<String, Any?>,
        graduate: Map<String, Any?>,
        cvCount: Int,
        skillNames: List<String>
    ): GraduateProfileDto {
        val name = AppRows.text(account, "full_name") ?: ""
        val hidden = MiniJson.asList(graduate["hidden_fields"]).orEmpty().filterIsInstance<String>()
        val hasPhoto = AppRows.text(account, AVATAR_FIELD) != null
        return GraduateProfileDto(
            id = userId,
            full_name = name,
            initial = AppRows.initial(name),
            department = AppRows.text(graduate, "department") ?: "",
            graduation_year = (AppRows.number(graduate, "graduation_year") ?: 0L).toInt(),
            verified = true,
            photo_visible = hasPhoto && AVATAR_FIELD !in hidden,
            cv_count = cvCount,
            skills_preview = skillNames
        )
    }

    fun professional(graduate: Map<String, Any?>): ProfessionalProfileDto = ProfessionalProfileDto(
        academic = AcademicInfoDto(
            college = AppRows.text(graduate, "college") ?: "",
            department = AppRows.text(graduate, "department") ?: "",
            major = AppRows.text(graduate, "major") ?: "",
            graduation_year = (AppRows.number(graduate, "graduation_year") ?: 0L).toInt(),
            degree = AppRows.text(graduate, "degree") ?: ""
        ),
        employment_status = employmentDto(AppRows.text(graduate, "employment_status")),
        location = AppRows.text(graduate, "location") ?: "",
        work_modes = workModes(MiniJson.asObject(graduate["work_preferences"]))
    )

    /** القيمة اللي [ProfileMapper.toEmploymentStatus] بتفهمها. */
    fun employmentDto(raw: String?): String = ProfileMapper.fromEmploymentStatus(employment(raw))

    fun employment(raw: String?): EmploymentStatus = when (raw) {
        "EMPLOYED", "FREELANCER", "ENTREPRENEUR" -> EmploymentStatus.EMPLOYED
        "POSTGRADUATE" -> EmploymentStatus.STUDENT
        else -> EmploymentStatus.SEEKING
    }

    fun employmentToRow(status: EmploymentStatus, currentRaw: String?): String {
        if (employment(currentRaw) == status && currentRaw != null) return currentRaw
        return when (status) {
            EmploymentStatus.EMPLOYED -> "EMPLOYED"
            EmploymentStatus.STUDENT -> "POSTGRADUATE"
            EmploymentStatus.SEEKING -> "SEEKING"
        }
    }

    fun workModes(preferences: Map<String, Any?>?): List<String> {
        if (preferences == null) return emptyList()
        val many = MiniJson.asList(preferences["work_modes"]).orEmpty().filterIsInstance<String>()
        val raw = if (many.isNotEmpty()) many else listOfNotNull(preferences["work_mode"] as? String)
        return raw.map { it.lowercase() }
    }

    fun workPreferences(existing: Map<String, Any?>?, modes: Set<WorkMode>): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        existing?.let { out.putAll(it) }
        out.remove("work_mode")
        out.remove("work_modes")
        val names = WorkMode.entries.filter { it in modes }.map { it.name }
        if (names.isNotEmpty()) out["work_modes"] = names
        if (names.size == 1) out["work_mode"] = names.first()
        return out
    }

    fun skill(row: Map<String, Any?>): SkillDto? {
        val id = AppRows.text(row, "skill_id") ?: return null
        val name = AppRows.text(AppRows.child(row, "skills"), "canonical_name") ?: id
        return SkillDto(
            id = id,
            name = name,
            level = ProfileMapper.fromSkillLevel(levelFromRow(AppRows.number(row, "level"))),
            years = (AppRows.number(row, "years_experience") ?: 0L).toInt()
        )
    }

    fun levelFromRow(value: Long?): SkillLevel = when {
        value == null -> SkillLevel.INTERMEDIATE
        value <= 2L -> SkillLevel.BEGINNER
        value == 3L -> SkillLevel.INTERMEDIATE
        else -> SkillLevel.ADVANCED
    }

    fun levelToRow(level: SkillLevel): Int = when (level) {
        SkillLevel.BEGINNER -> 1
        SkillLevel.INTERMEDIATE -> 3
        SkillLevel.ADVANCED -> 5
    }

    fun career(rows: List<Map<String, Any?>>, employmentRaw: String?): CareerHistoryDto {
        var current: CareerEntryDto? = null
        val past = ArrayList<CareerEntryDto>()
        for (row in rows) {
            val entry = careerEntry(row) ?: continue
            if (AppRows.flag(row, "is_current") == true) {
                if (current == null) current = entry
            } else {
                past.add(entry)
            }
        }
        return CareerHistoryDto(
            current = current,
            entries = past,
            employment_status = employmentDto(employmentRaw)
        )
    }

    private fun careerEntry(row: Map<String, Any?>): CareerEntryDto? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "job_title") ?: return null
        val start = year(AppRows.text(row, "start_date")) ?: return null
        return CareerEntryDto(
            id = id,
            title = title,
            organization = AppRows.text(row, "company_name") ?: "",
            start_year = start,
            end_year = year(AppRows.text(row, "end_date"))
        )
    }

    private fun year(date: String?): Int? = date?.take(4)?.toIntOrNull()
}
''')

put(MAIN + "/data/mapper/NotificationRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationDto

/**
 * صفوف `notifications` إلى [NotificationDto].
 *
 * أنواع السيرفر اللي الواجهة تعرضها (الباقي بيتفلتر في الطلب نفسه):
 * - طلبات التقديم والتسجيل في التدريب: APPLICATION_* و EVENT_* و TRAINING_REGISTERED/CANCELLED
 *   بتتعرض كـ "حالة طلب".
 * - TRAINING_WAITLIST_PROMOTED = ترقية من قائمة الانتظار.
 * مفيش في الباك إند حاليًا إشعارات للتوصيات ولا تحليل السيرة ولا تعليقات المنشورات.
 */
object NotificationRowMapper {
    const val SELECT = "id,type,title,body,is_read,created_at"

    private val STATUS_TYPES = listOf(
        "APPLICATION_SUBMITTED",
        "APPLICATION_WITHDRAWN",
        "APPLICATION_STATUS_UPDATED",
        "EVENT_REGISTERED",
        "EVENT_CANCELLED",
        "TRAINING_REGISTERED",
        "TRAINING_CANCELLED"
    )
    private const val WAITLIST_TYPE = "TRAINING_WAITLIST_PROMOTED"

    /** قيمة فلتر PostgREST: `type=in.(...)`. */
    val TYPE_FILTER: String = "in.(" + (STATUS_TYPES + WAITLIST_TYPE).joinToString(",") + ")"

    fun kind(type: String?): String? = when (type) {
        null -> null
        WAITLIST_TYPE -> "waitlist_promotion"
        in STATUS_TYPES -> "application_status"
        else -> null
    }

    fun dto(row: Map<String, Any?>): NotificationDto? {
        val id = AppRows.text(row, "id") ?: return null
        val kind = kind(AppRows.text(row, "type")) ?: return null
        val createdAt = AppRows.millis(row, "created_at") ?: return null
        return NotificationDto(
            id = id,
            kind = kind,
            title = AppRows.text(row, "title") ?: "",
            body = AppRows.text(row, "body") ?: "",
            created_at = Iso8601.format(createdAt),
            read = AppRows.flag(row, "is_read") ?: false
        )
    }
}
''')

put(MAIN + "/data/mapper/InsightRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.CareerInsightsDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillDemandDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillGapDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SuggestedLearningDto

/**
 * نتيجة `rpc/get_skill_gaps` و`rpc/get_career_market_insights` إلى [CareerInsightsDto].
 *
 * - الفجوات: كل مهارة ناقصة في توصياتك، بعدد التوصيات اللي محتاجاها. شدة الفجوة
 *   (استنتاج مش من السيرفر): ٣ توصيات أو أكتر = فجوة، أقل = متوسطة.
 * - الطلب: أعلى مهارات في الوظائف والتدريبات المفتوحة. المهارة اللي مش عندك
 *   (`priority_skill_gaps`) بتتظلّل.
 * - المقترح: أول برنامج تدريب مفتوح بيغطي فجوة وبيبدأ في المستقبل.
 */
object InsightRowMapper {
    const val MAX_GAPS = 4
    const val MAX_DEMAND = 4
    const val MAX_LEARNING_CANDIDATES = 10
    const val GAP_THRESHOLD = 3L

    fun learningIds(gaps: List<Map<String, Any?>>): List<String> {
        val ids = LinkedHashSet<String>()
        for (gap in gaps) {
            for (item in AppRows.children(gap, "learning_opportunities")) {
                val id = AppRows.text(item, "opportunity_id") ?: continue
                if (AppRows.text(item, "type") == "TRAINING") ids.add(id)
            }
        }
        return ids.take(MAX_LEARNING_CANDIDATES)
    }

    fun insights(
        gaps: List<Map<String, Any?>>,
        market: Map<String, Any?>,
        upcoming: Map<String, Any?>?
    ): CareerInsightsDto {
        val gapDtos = gaps.mapNotNull { gap(it) }.take(MAX_GAPS)
        val priority = AppRows.children(market, "priority_skill_gaps")
            .mapNotNull { AppRows.text(it, "skill_id") }
            .toSet()
        val demand = AppRows.children(market, "top_demand_skills").mapNotNull { row ->
            val name = AppRows.text(row, "canonical_name") ?: return@mapNotNull null
            SkillDemandDto(
                label = name,
                open_roles = (AppRows.number(row, "job_count") ?: 0L).toInt(),
                highlighted = AppRows.text(row, "skill_id") in priority
            )
        }.take(MAX_DEMAND)
        return CareerInsightsDto(gaps = gapDtos, demand = demand, suggested = suggested(upcoming))
    }

    private fun gap(row: Map<String, Any?>): SkillGapDto? {
        val name = AppRows.text(row, "canonical_name") ?: AppRows.text(row, "skill_id") ?: return null
        val count = AppRows.number(row, "recommendations_count") ?: 0L
        return SkillGapDto(
            skill = name,
            note = if (count == 1L) "مطلوبة في فرصة واحدة مقترحة لك" else "مطلوبة في $count فرص مقترحة لك",
            severity = if (count >= GAP_THRESHOLD) "gap" else "medium"
        )
    }

    private fun suggested(row: Map<String, Any?>?): SuggestedLearningDto? {
        if (row == null) return null
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        val startMillis = AppRows.millis(row, "start_at") ?: return null
        return SuggestedLearningDto(
            program_id = id,
            title = title,
            kind = "training",
            starts_at = Iso8601.format(startMillis)
        )
    }
}
''')

put(MAIN + "/data/mapper/RecommendationRowMapper.kt", r'''
package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.dto.MatchExplanationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.RecommendedOpportunityDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.SkillRefDto
import kotlin.math.roundToInt

/**
 * عناصر `functions/v1/recommend` إلى [RecommendedOpportunityDto].
 *
 * - JOB = وظيفة (kind job)، INTERNSHIP = تدريب (kind training، وبيفتح شاشة الفرصة)،
 *   TRAINING = برنامج (kind training_program، وبيفتح شاشة البرنامج). التقسيم ده استنتاج
 *   من الإطار ١٩ (الفلاتر وظائف / تدريب / برامج)، مش حاجة السيرفر بيقولها.
 * - الشارة: WAITLIST_ONLY = قائمة انتظار، UPCOMING = قريبًا. OPEN بدون شارة.
 * - الدرجة band: HIGH قوي، GOOD جيد، MEDIUM و LOW مقبول.
 */
object RecommendationRowMapper {
    private const val KIND_JOB = "job"
    private const val KIND_TRAINING = "training"
    private const val KIND_PROGRAM = "training_program"

    fun skillIds(items: List<Map<String, Any?>>): List<String> {
        val ids = LinkedHashSet<String>()
        for (item in items) {
            ids.addAll(strings(item["matched_skill_ids"]))
            ids.addAll(strings(item["missing_skill_ids"]))
        }
        return ids.toList()
    }

    fun item(row: Map<String, Any?>, names: Map<String, String>): RecommendedOpportunityDto? {
        val opportunity = AppRows.child(row, "opportunity")
        val id = AppRows.text(row, "opportunity_id") ?: AppRows.text(opportunity, "id") ?: return null
        val title = AppRows.text(opportunity, "title") ?: return null
        val (kind, target) = when (AppRows.text(opportunity, "type")) {
            "JOB" -> KIND_JOB to "opportunity"
            "INTERNSHIP" -> KIND_TRAINING to "opportunity"
            "TRAINING" -> KIND_PROGRAM to "program"
            else -> return null
        }
        val organization = AppRows.organization(opportunity)
        val matched = strings(row["matched_skill_ids"])
        val missing = strings(row["missing_skill_ids"])
        return RecommendedOpportunityDto(
            id = id,
            title = title,
            organization_name = organization,
            organization_initial = AppRows.initial(organization),
            kind = kind,
            match_score = score(row["score"]),
            skills = matched.map { names[it] ?: it }.take(MAX_SKILL_TAGS),
            badge = when (AppRows.text(row, "availability_status")) {
                "WAITLIST_ONLY" -> "waitlist_only"
                "UPCOMING" -> "starting_soon"
                else -> null
            },
            avatar_tint = null,
            target = target,
            match = MatchExplanationDto(
                band = when (AppRows.text(row, "band")) {
                    "HIGH" -> "strong"
                    "GOOD" -> "good"
                    else -> "fair"
                },
                matched_skills = matched.map { SkillRefDto(it, names[it] ?: it) },
                missing_skills = missing.map { SkillRefDto(it, names[it] ?: it) },
                reasons = strings(row["reasons"]),
                explanation_ar = AppRows.text(row, "explanation_ar") ?: ""
            )
        )
    }

    private fun score(value: Any?): Int = when (value) {
        is Double -> value.roundToInt()
        is Long -> value.toInt()
        is String -> value.toDoubleOrNull()?.roundToInt() ?: 0
        else -> 0
    }

    private fun strings(value: Any?): List<String> =
        MiniJson.asList(value).orEmpty().filterIsInstance<String>()

    private const val MAX_SKILL_TAGS = 3
}
''')


# ----------------------------------------------------------------- repositories
put(MAIN + "/data/repository/RealProfileRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileMapper
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository

/**
 * الملف الشخصي والمهارات والمسار الوظيفي من Supabase المحلي.
 *
 * - الملف: `profiles` + `graduate_profiles` (صف واحد للخريج). لو الحساب مفيهوش صف
 *   خريج (طالب أو هيئة تدريس) النتيجة Forbidden("GRADUATE_PROFILE_REQUIRED").
 * - المهارات: `graduate_skills` (المستوى ١-٥، السنوات رقم). الإضافة بالاسم لازم تطابق
 *   `skills.canonical_name` (الكتالوج للقراءة بس)، وإلا Validation("skill_not_found").
 *   التعديل بيغيّر المستوى والسنوات بس؛ الاسم مش بيتغيّر (مفيش صلاحية على الجدول).
 * - المسار: `career_history` للقراءة، والوظيفة الحالية بـ `rpc/set_current_job`
 *   (بتقفل الحالية وتفتح الجديدة وتخلّي الحالة EMPLOYED). تاريخ البداية = ١ يناير من السنة.
 */
class RealProfileRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : ProfileRepository {

    override suspend fun loadProfile(): AppResult<GraduateProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "id,full_name,avatar_url", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))
        val graduate = graduateRow(uid).getOrReturn { return it }
        val cvs = gateway.rows("rest/v1/cv_documents", mapOf("select" to "id"))
            .getOrReturn { return it }
        val skills = gateway.rows(
            "rest/v1/graduate_skills",
            mapOf("select" to ProfileRowMapper.SKILL_SELECT, "order" to "skill_id.asc", "limit" to "3")
        ).getOrReturn { return it }
        val names = skills.mapNotNull { ProfileRowMapper.skill(it)?.name }
        return AppResult.Success(
            ProfileMapper.toDomain(ProfileRowMapper.profile(uid, account, graduate, cvs.size, names))
        )
    }

    override suspend fun loadProfessional(): AppResult<ProfessionalProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val graduate = graduateRow(uid).getOrReturn { return it }
        return AppResult.Success(ProfileMapper.toDomain(ProfileRowMapper.professional(graduate)))
    }

    override suspend fun saveProfessional(
        employmentStatus: EmploymentStatus,
        location: String,
        workModes: Set<WorkMode>
    ): AppResult<ProfessionalProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val current = graduateRow(uid).getOrReturn { return it }
        val body = mapOf(
            "employment_status" to ProfileRowMapper.employmentToRow(
                employmentStatus,
                AppRows.text(current, "employment_status")
            ),
            "location" to location.trim(),
            "work_preferences" to ProfileRowMapper.workPreferences(
                MiniJson.asObject(current["work_preferences"]),
                workModes
            )
        )
        val updated = gateway.update("rest/v1/graduate_profiles", mapOf("profile_id" to "eq.$uid"), body)
            .getOrReturn { return it }.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(ProfileMapper.toDomain(ProfileRowMapper.professional(updated)))
    }

    override suspend fun loadSkills(request: PageRequest): AppResult<Page<Skill>> {
        val query = linkedMapOf(
            "select" to ProfileRowMapper.SKILL_SELECT,
            "order" to "skill_id.asc"
        )
        query.putAll(OffsetPaging.query(request))
        val rows = gateway.rows("rest/v1/graduate_skills", query).getOrReturn { return it }
        val skills = rows.mapNotNull { row -> ProfileRowMapper.skill(row)?.let { ProfileMapper.toDomain(it) } }
        return AppResult.Success(OffsetPaging.page(skills, request))
    }

    override suspend fun addSkill(name: String, level: SkillLevel, years: Int): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val found = gateway.rows(
            "rest/v1/skills",
            mapOf("select" to "id,canonical_name", "canonical_name" to "ilike." + escapeLike(name.trim()), "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
        val skillId = AppRows.text(found, "id")
            ?: return AppResult.Failure(AppError.Validation(SKILL_NOT_FOUND_CODE))
        gateway.insert(
            "rest/v1/graduate_skills",
            linkedMapOf(
                "graduate_id" to uid,
                "skill_id" to skillId,
                "level" to ProfileRowMapper.levelToRow(level),
                "years_experience" to years,
                "source" to "MANUAL"
            )
        ).getOrReturn { return it }
        return allSkills()
    }

    override suspend fun updateSkill(
        skillId: String,
        name: String,
        level: SkillLevel,
        years: Int
    ): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val updated = gateway.update(
            "rest/v1/graduate_skills",
            mapOf("graduate_id" to "eq.$uid", "skill_id" to "eq.$skillId"),
            linkedMapOf("level" to ProfileRowMapper.levelToRow(level), "years_experience" to years)
        ).getOrReturn { return it }
        if (updated.isEmpty()) return AppResult.Failure(AppError.NotFound(SKILL_NOT_FOUND_CODE))
        return allSkills()
    }

    override suspend fun deleteSkill(skillId: String): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        gateway.remove(
            "rest/v1/graduate_skills",
            mapOf("graduate_id" to "eq.$uid", "skill_id" to "eq.$skillId")
        ).getOrReturn { return it }
        return allSkills()
    }

    override suspend fun loadCareer(): AppResult<CareerHistory> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = gateway.rows(
            "rest/v1/career_history",
            mapOf("select" to ProfileRowMapper.CAREER_SELECT, "order" to "start_date.desc")
        ).getOrReturn { return it }
        val graduate = graduateRow(uid).getOrReturn { return it }
        return AppResult.Success(
            ProfileMapper.toDomain(ProfileRowMapper.career(rows, AppRows.text(graduate, "employment_status")))
        )
    }

    override suspend fun setCurrentJob(
        title: String,
        organization: String,
        startYear: Int
    ): AppResult<CareerHistory> {
        gateway.rpcRow(
            "set_current_job",
            linkedMapOf(
                "p_company_name" to organization.trim(),
                "p_job_title" to title.trim(),
                "p_start_date" to startDate(startYear)
            )
        ).getOrReturn { return it }
        return loadCareer()
    }

    private suspend fun allSkills(): AppResult<List<Skill>> {
        val rows = gateway.rows(
            "rest/v1/graduate_skills",
            mapOf("select" to ProfileRowMapper.SKILL_SELECT, "order" to "skill_id.asc", "limit" to ALL_SKILLS_LIMIT.toString())
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { row -> ProfileRowMapper.skill(row)?.let { ProfileMapper.toDomain(it) } })
    }

    private suspend fun graduateRow(uid: String): AppResult<Map<String, Any?>> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to ProfileRowMapper.GRADUATE_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(row)
    }

    private fun graduateRequired(): AppResult.Failure =
        AppResult.Failure(AppError.Forbidden(GRADUATE_REQUIRED_CODE))

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun startDate(year: Int): String = year.toString().padStart(4, '0') + "-01-01"

    private fun escapeLike(value: String): String =
        value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_").replace("*", "\\*")

    companion object {
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
        const val PROFILE_NOT_FOUND_CODE = "profile_not_found"
        const val SKILL_NOT_FOUND_CODE = "skill_not_found"
        private const val ALL_SKILLS_LIMIT = 200
    }
}
''')

put(MAIN + "/data/repository/RealNotificationRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.NotificationMapper
import com.example.alumni_connect_ai_redesign.data.mapper.NotificationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository

/**
 * الإشعارات من جدول `notifications` (الأحدث الأول).
 *
 * - القراءة بتفلتر على الأنواع اللي الواجهة تعرضها ([NotificationRowMapper]).
 * - "مقروء": PATCH على `is_read` بس (الوحيد المسموح). "الكل مقروء": PATCH واحد بفلتر
 *   `is_read=eq.false` (مفيش RPC لده)، وبعده بنرجّع القائمة من أول صفحة.
 */
class RealNotificationRepository(
    private val gateway: BackendGateway
) : NotificationRepository {

    override suspend fun loadNotifications(request: PageRequest): AppResult<Page<AppNotification>> {
        val query = linkedMapOf(
            "select" to NotificationRowMapper.SELECT,
            "type" to NotificationRowMapper.TYPE_FILTER,
            "order" to "created_at.desc"
        )
        query.putAll(OffsetPaging.query(request))
        val rows = gateway.rows("rest/v1/notifications", query).getOrReturn { return it }
        val items = rows.mapNotNull { row -> NotificationRowMapper.dto(row)?.let { NotificationMapper.toDomain(it) } }
        return AppResult.Success(OffsetPaging.page(items, request))
    }

    override suspend fun markRead(notificationId: String): AppResult<AppNotification> {
        if (!AppRows.isUuid(notificationId)) return notFound()
        val rows = gateway.update(
            "rest/v1/notifications",
            mapOf("id" to "eq.$notificationId"),
            mapOf("is_read" to true)
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return notFound()
        val dto = NotificationRowMapper.dto(row) ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(NotificationMapper.toDomain(dto))
    }

    override suspend fun markAllRead(): AppResult<List<AppNotification>> {
        gateway.update(
            "rest/v1/notifications",
            mapOf("is_read" to "eq.false"),
            mapOf("is_read" to true)
        ).getOrReturn { return it }
        val page = loadNotifications(PageRequest(limit = OffsetPaging.MAX_LIMIT)).getOrReturn { return it }
        return AppResult.Success(page.items)
    }

    private fun notFound(): AppResult.Failure = AppResult.Failure(AppError.NotFound(NOT_FOUND_CODE))

    companion object {
        const val NOT_FOUND_CODE = "notification_not_found"
    }
}
''')

put(MAIN + "/data/repository/RealInsightRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.InsightMapper
import com.example.alumni_connect_ai_redesign.data.mapper.InsightRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CareerInsights
import com.example.alumni_connect_ai_redesign.domain.repository.InsightRepository

/**
 * الرؤى المهنية (٢٠): `rpc/get_skill_gaps` للفجوات، `rpc/get_career_market_insights` للطلب،
 * وأقرب برنامج تدريب مفتوح بيبدأ في المستقبل ويغطي فجوة كمقترح.
 * الأرقام مشتقة من الوظائف والتدريبات المنشورة على المنصة (مش إحصاءات سوق خارجية).
 */
class RealInsightRepository(
    private val gateway: BackendGateway,
    private val clock: AppClock
) : InsightRepository {

    override suspend fun loadInsights(): AppResult<CareerInsights> {
        val gapsJson = gateway.rpcJson("get_skill_gaps", emptyMap()).getOrReturn { return it }
        val marketJson = gateway.rpcJson("get_career_market_insights", emptyMap()).getOrReturn { return it }
        val gaps = AppRows.rows(gapsJson) ?: return AppResult.Failure(AppError.MalformedResponse)
        val market = MiniJson.asObject(marketJson) ?: return AppResult.Failure(AppError.MalformedResponse)

        val candidates = InsightRowMapper.learningIds(gaps)
        val upcoming = if (candidates.isEmpty()) {
            null
        } else {
            gateway.rows(
                "rest/v1/opportunities",
                linkedMapOf(
                    "select" to "id,title,start_at",
                    "id" to "in.(" + candidates.joinToString(",") + ")",
                    "start_at" to "gte." + Iso8601.format(clock.nowEpochSeconds() * 1_000L),
                    "order" to "start_at.asc",
                    "limit" to "1"
                )
            ).getOrReturn { return it }.firstOrNull()
        }
        return AppResult.Success(InsightMapper.toDomain(InsightRowMapper.insights(gaps, market, upcoming)))
    }
}
''')

put(MAIN + "/data/repository/RealRecommendationRepository.kt", r'''
package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationMapper
import com.example.alumni_connect_ai_redesign.data.mapper.RecommendationRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.RecommendedOpportunity
import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository

/**
 * قائمة التوصيات (١٩) من `functions/v1/recommend` (بيحسب لو المدخلات اتغيّرت، وإلا بيرجّع
 * الكاش). الدالة بترجّع القائمة كلها، فالفلتر والترقيم بيحصلوا هنا بعد النداء. أول صفحة
 * (من غير cursor) بتنادي الدالة؛ "عرض المزيد" بيكمّل من آخر قائمة اتحمّلت عشان ميستهلكش
 * حصة الدالة. أسماء المهارات من `skills` (الدالة بترجّع المعرّفات بس).
 */
class RealRecommendationRepository(
    private val gateway: BackendGateway
) : RecommendationRepository {

    @Volatile
    private var loaded: List<RecommendedOpportunity>? = null

    override suspend fun loadRecommendations(
        filter: RecommendationFilter,
        page: PageRequest
    ): AppResult<Page<RecommendedOpportunity>> {
        val cached = loaded
        val all = if (page.cursor != null && cached != null) {
            cached
        } else {
            fetch().getOrReturn { return it }.also { loaded = it }
        }
        return AppResult.Success(OffsetPaging.slice(all.filter { matches(it, filter) }, page))
    }

    private suspend fun fetch(): AppResult<List<RecommendedOpportunity>> {
        val json = gateway.function("recommend", emptyMap()).getOrReturn { return it }
        val body = MiniJson.asObject(json) ?: return AppResult.Failure(AppError.MalformedResponse)
        val items = AppRows.children(body, "items")
        val ids = RecommendationRowMapper.skillIds(items)
        val names = if (ids.isEmpty()) {
            emptyMap<String, String>()
        } else {
            gateway.rows(
                "rest/v1/skills",
                mapOf("select" to "id,canonical_name", "id" to "in.(" + ids.joinToString(",") + ")")
            ).getOrReturn { return it }.mapNotNull { row ->
                val id = AppRows.text(row, "id")
                val name = AppRows.text(row, "canonical_name")
                if (id == null || name == null) null else id to name
            }.toMap()
        }
        val dtos = items.mapNotNull { RecommendationRowMapper.item(it, names) }
        return AppResult.Success(dtos.map { RecommendationMapper.toDomain(it) })
    }

    private fun matches(item: RecommendedOpportunity, filter: RecommendationFilter): Boolean =
        when (filter) {
            RecommendationFilter.ALL -> true
            RecommendationFilter.JOBS -> item.kind == RecommendationKind.JOB
            RecommendationFilter.TRAINING -> item.kind == RecommendationKind.TRAINING
            RecommendationFilter.PROGRAMS -> item.kind == RecommendationKind.TRAINING_PROGRAM
        }
}
''')

# ----------------------------------------------------------------- container
CONTAINER = MAIN + "/core/di/AppContainer.kt"
USER_ID = "{ sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }"
patch(CONTAINER, "RealProfileRepository(", [
    ("import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository\n",
     "import com.example.alumni_connect_ai_redesign.data.repository.FakeInsightRepository\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.RealInsightRepository\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.RealNotificationRepository\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.RealProfileRepository\n"
     "import com.example.alumni_connect_ai_redesign.data.repository.RealRecommendationRepository\n"),
    ("        FakeRecommendationRepository(dispatchers = dispatchers)\n",
     "        if (supabase == null) {\n"
     "            FakeRecommendationRepository(dispatchers = dispatchers)\n"
     "        } else {\n"
     "            RealRecommendationRepository(gateway = backend)\n"
     "        }\n"),
    ("        FakeInsightRepository(dispatchers = dispatchers)\n",
     "        if (supabase == null) {\n"
     "            FakeInsightRepository(dispatchers = dispatchers)\n"
     "        } else {\n"
     "            RealInsightRepository(gateway = backend, clock = clock)\n"
     "        }\n"),
    ("        FakeProfileRepository(dispatchers = dispatchers)\n",
     "        if (supabase == null) {\n"
     "            FakeProfileRepository(dispatchers = dispatchers)\n"
     "        } else {\n"
     "            RealProfileRepository(\n"
     "                gateway = backend,\n"
     "                currentUserId = " + USER_ID + "\n"
     "            )\n"
     "        }\n"),
    ("        FakeNotificationRepository(dispatchers = dispatchers)\n",
     "        if (supabase == null) {\n"
     "            FakeNotificationRepository(dispatchers = dispatchers)\n"
     "        } else {\n"
     "            RealNotificationRepository(gateway = backend)\n"
     "        }\n"),
])

# ------------------------------------------------- ApplicationStatus: SHORTLISTED, INTERVIEW
patch(MAIN + "/domain/model/Application.kt", "SHORTLISTED", [(
    "enum class ApplicationStatus { SUBMITTED, UNDER_REVIEW, ACCEPTED, REJECTED, WITHDRAWN }",
    "enum class ApplicationStatus { SUBMITTED, UNDER_REVIEW, SHORTLISTED, INTERVIEW, ACCEPTED, REJECTED, WITHDRAWN }")])
patch(MAIN + "/feature/application/presentation/ApplicationDetailScreen.kt", "R.string.status_shortlisted", [
    ("        ApplicationStatus.UNDER_REVIEW -> R.string.status_under_review\n",
     "        ApplicationStatus.UNDER_REVIEW -> R.string.status_under_review\n"
     "        ApplicationStatus.SHORTLISTED -> R.string.status_shortlisted\n"
     "        ApplicationStatus.INTERVIEW -> R.string.status_interview\n"),
    ("    ApplicationStatus.UNDER_REVIEW -> AppPillTone.WARN\n",
     "    ApplicationStatus.UNDER_REVIEW -> AppPillTone.WARN\n"
     "    ApplicationStatus.SHORTLISTED -> AppPillTone.INFO\n"
     "    ApplicationStatus.INTERVIEW -> AppPillTone.WARN\n"),
])
patch(MAIN + "/data/mapper/ApplicationRowMapper.kt", "ApplicationStatus.SHORTLISTED", [(
    '        "WITHDRAWN" -> ApplicationStatus.WITHDRAWN\n        "ACCEPTED"',
    '        "WITHDRAWN" -> ApplicationStatus.WITHDRAWN\n'
    '        "SHORTLISTED" -> ApplicationStatus.SHORTLISTED\n'
    '        "INTERVIEW" -> ApplicationStatus.INTERVIEW\n'
    '        "ACCEPTED"')])
RES = "app/src/main/res"
patch(RES + "/values/strings.xml", 'name="status_shortlisted"', [(
    '    <string name="status_rejected">Rejected</string>\n',
    '    <string name="status_rejected">Rejected</string>\n'
    '    <string name="status_shortlisted">Shortlisted</string>\n'
    '    <string name="status_interview">Interview</string>\n')])
patch(RES + "/values-ar/strings.xml", 'name="status_shortlisted"', [(
    '    <string name="status_rejected">مرفوض</string>\n',
    '    <string name="status_rejected">مرفوض</string>\n'
    '    <string name="status_shortlisted">في القائمة المختصرة</string>\n'
    '    <string name="status_interview">مرحلة المقابلة</string>\n')])

# test fixes: round 31 tests that must follow the new statuses / the JOB case
patch(TEST + "/repository/RealApplicationRepositoryTest.kt", "ApplicationStatus.SHORTLISTED", [
    ("TerminalReport.expectEquals(feature, ApplicationStatus.UNDER_REVIEW, application.status)\n        TerminalReport.expectEquals(\n            feature,\n            listOf(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW),",
     "TerminalReport.expectEquals(feature, ApplicationStatus.SHORTLISTED, application.status)\n        TerminalReport.expectEquals(\n            feature,\n            listOf(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED),")])
patch(TEST + "/repository/RealActivityProgramHomeTest.kt", '.respond(200, "[]")\n        TerminalReport.expectEquals(\n            feature,\n            AppResult.Failure(AppError.Validation(code = "program_not_found")),\n            RealProgramRepository(gateway(job)', [(
    'val job = ScriptedTransport().respond(200, "[" + program("JOB") + "]")\n',
    'val job = ScriptedTransport().respond(200, "[" + program("JOB") + "]").respond(200, "[]")\n')])


# ------------------------------------------------------------------------ tests
put(TEST + "/repository/RealProfileRepositoryTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealProfileRepository
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealProfileRepositoryTest {

    private val feature = "RealProfile"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val base = "http://10.0.2.2:54321/"

    private fun repo(transport: ScriptedTransport) = RealProfileRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun graduate(status: String = "SEEKING", prefs: String = """{"work_mode":"HYBRID","preferred_cities":["Cairo"]}""") =
        """{"profile_id":"$uid","college":"Faculty of Computers and Information","department":"Computer Science",
        "major":"Computer Science","graduation_year":2025,"degree":"Bachelor","employment_status":"$status",
        "location":"Cairo","work_preferences":$prefs,"hidden_fields":[]}"""

    private val skillRows = """[
        {"skill_id":"KOTLIN","level":4,"years_experience":2.5,"skills":{"canonical_name":"Kotlin"}},
        {"skill_id":"SQL","level":1,"years_experience":1,"skills":{"canonical_name":"SQL"}},
        {"skill_id":"PYTHON","level":3,"years_experience":0,"skills":{"canonical_name":"Python"}}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun profileAndProfessionalComeFromTheRows() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, """[{"id":"$uid","full_name":"Sara Hassan","avatar_url":"u/a.png"}]""")
            .respond(200, "[" + graduate() + "]")
            .respond(200, """[{"id":"c1"},{"id":"c2"}]""")
            .respond(200, """[{"skill_id":"KOTLIN","level":4,"years_experience":2,"skills":{"canonical_name":"Kotlin"}}]""")
        val profile = TerminalReport.expectSuccess(feature, repo(transport).loadProfile())
        TerminalReport.expectEquals(feature, "Sara Hassan", profile.fullName)
        TerminalReport.expectEquals(feature, "S", profile.initial)
        TerminalReport.expectEquals(feature, 2025, profile.graduationYear)
        TerminalReport.expectEquals(feature, 2, profile.cvCount)
        TerminalReport.expectEquals(feature, true, profile.photoVisible)
        TerminalReport.expectEquals(feature, listOf("Kotlin"), profile.skillsPreview)
        TerminalReport.expectTrue(feature, transport.requests[0].url.startsWith(base + "rest/v1/profiles?"), "profiles url")
        TerminalReport.step(feature, "profile")

        val professional = TerminalReport.expectSuccess(
            feature,
            repo(ScriptedTransport().respond(200, "[" + graduate() + "]")).loadProfessional()
        )
        TerminalReport.expectEquals(feature, EmploymentStatus.SEEKING, professional.employmentStatus)
        TerminalReport.expectEquals(feature, setOf(WorkMode.HYBRID), professional.workModes)
        TerminalReport.expectEquals(feature, "Cairo", professional.location)
        TerminalReport.expectEquals(feature, "Bachelor", professional.academic.degree)
        TerminalReport.step(feature, "professional")

        val student = repo(ScriptedTransport().respond(200, "[]")).loadProfessional()
        TerminalReport.expectEquals(feature, AppError.Forbidden("GRADUATE_PROFILE_REQUIRED"), failureOf(student))
        TerminalReport.step(feature, "no graduate row")
    }

    @Test
    fun saveProfessionalPatchesAndKeepsOtherPreferences() = runBlocking<Unit> {
        val after = graduate("EMPLOYED", """{"work_mode":"REMOTE","work_modes":["REMOTE"],"preferred_cities":["Cairo"]}""")
        val transport = ScriptedTransport()
            .respond(200, "[" + graduate() + "]")
            .respond(200, "[$after]")
        val saved = TerminalReport.expectSuccess(
            feature,
            repo(transport).saveProfessional(EmploymentStatus.EMPLOYED, " Cairo ", setOf(WorkMode.REMOTE))
        )
        val patch = transport.requests[1]
        TerminalReport.expectEquals(feature, "PATCH", patch.method)
        TerminalReport.expectTrue(feature, patch.url.startsWith(base + "rest/v1/graduate_profiles?"), "url")
        TerminalReport.expectEquals(feature, "return=representation", patch.headers["Prefer"])
        val body = patch.body ?: ""
        TerminalReport.expectTrue(feature, body.contains("\"employment_status\":\"EMPLOYED\""), "status in $body")
        TerminalReport.expectTrue(feature, body.contains("\"location\":\"Cairo\""), "location trimmed in $body")
        TerminalReport.expectTrue(feature, body.contains("\"work_modes\":[\"REMOTE\"]"), "modes in $body")
        TerminalReport.expectTrue(feature, body.contains("\"preferred_cities\":[\"Cairo\"]"), "other keys kept in $body")
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, saved.employmentStatus)
        TerminalReport.expectEquals(feature, setOf(WorkMode.REMOTE), saved.workModes)
        TerminalReport.step(feature, "save professional")

        val keep = ScriptedTransport()
            .respond(200, "[" + graduate("FREELANCER") + "]")
            .respond(200, "[" + graduate("FREELANCER") + "]")
        TerminalReport.expectSuccess(
            feature,
            repo(keep).saveProfessional(EmploymentStatus.EMPLOYED, "Cairo", setOf(WorkMode.HYBRID))
        )
        TerminalReport.expectTrue(
            feature,
            (keep.requests[1].body ?: "").contains("\"employment_status\":\"FREELANCER\""),
            "an unchanged status keeps the stored value"
        )
        TerminalReport.step(feature, "status not flattened")
    }

    @Test
    fun skillsListAddUpdateDelete() = runBlocking<Unit> {
        val list = ScriptedTransport().respond(200, skillRows)
        val page = TerminalReport.expectSuccess(feature, repo(list).loadSkills(PageRequest(limit = 2)))
        TerminalReport.expectEquals(feature, 2, page.items.size)
        TerminalReport.expectEquals(feature, true, page.hasMore)
        TerminalReport.expectEquals(feature, "2", page.nextCursor)
        TerminalReport.expectEquals(feature, SkillLevel.ADVANCED, page.items[0].level)
        TerminalReport.expectEquals(feature, 2, page.items[0].years)
        TerminalReport.expectEquals(feature, "Kotlin", page.items[0].name)
        TerminalReport.expectEquals(feature, SkillLevel.BEGINNER, page.items[1].level)
        TerminalReport.expectTrue(feature, list.requests[0].url.contains("limit=3"), "asks one extra row")
        TerminalReport.expectTrue(feature, list.requests[0].url.contains("offset=0"), "offset")
        TerminalReport.step(feature, "skills page")

        val add = ScriptedTransport()
            .respond(200, """[{"id":"KOTLIN","canonical_name":"Kotlin"}]""")
            .respond(201, "")
            .respond(200, skillRows)
        val all = TerminalReport.expectSuccess(feature, repo(add).addSkill("Kotlin", SkillLevel.INTERMEDIATE, 2))
        TerminalReport.expectEquals(feature, 3, all.size)
        val insert = add.requests[1]
        TerminalReport.expectEquals(feature, "POST", insert.method)
        TerminalReport.expectEquals(feature, base + "rest/v1/graduate_skills", insert.url)
        TerminalReport.expectEquals(feature, "return=minimal", insert.headers["Prefer"])
        TerminalReport.expectEquals(
            feature,
            "{\"graduate_id\":\"$uid\",\"skill_id\":\"KOTLIN\",\"level\":3,\"years_experience\":2,\"source\":\"MANUAL\"}",
            insert.body
        )
        TerminalReport.step(feature, "add skill")

        val unknown = repo(ScriptedTransport().respond(200, "[]")).addSkill("Nope", SkillLevel.BEGINNER, 1)
        TerminalReport.expectEquals(feature, AppError.Validation("skill_not_found"), failureOf(unknown))
        TerminalReport.step(feature, "skill not in the catalogue")

        val update = ScriptedTransport()
            .respond(200, """[{"skill_id":"KOTLIN"}]""")
            .respond(200, skillRows)
        TerminalReport.expectSuccess(feature, repo(update).updateSkill("KOTLIN", "Kotlin", SkillLevel.ADVANCED, 4))
        TerminalReport.expectEquals(feature, "PATCH", update.requests[0].method)
        TerminalReport.expectTrue(feature, update.requests[0].url.contains("skill_id=eq.KOTLIN"), "filter")
        TerminalReport.expectEquals(feature, "{\"level\":5,\"years_experience\":4}", update.requests[0].body)
        val missing = repo(ScriptedTransport().respond(200, "[]")).updateSkill("X", "X", SkillLevel.BEGINNER, 1)
        TerminalReport.expectEquals(feature, AppError.NotFound("skill_not_found"), failureOf(missing))
        TerminalReport.step(feature, "update skill")

        val delete = ScriptedTransport().respond(204, "").respond(200, "[]")
        val rest = TerminalReport.expectSuccess(feature, repo(delete).deleteSkill("SQL"))
        TerminalReport.expectEquals(feature, "DELETE", delete.requests[0].method)
        TerminalReport.expectTrue(feature, delete.requests[0].url.contains("skill_id=eq.SQL"), "filter")
        TerminalReport.expectEquals(feature, 0, rest.size)
        TerminalReport.step(feature, "delete skill")
    }

    @Test
    fun careerAndSetCurrentJob() = runBlocking<Unit> {
        val careerRows = """[
            {"id":"c-new","company_name":"Nile Apps","job_title":"Android Developer","start_date":"2025-03-01","end_date":null,"is_current":true},
            {"id":"c-old","company_name":"Cairo Soft","job_title":"Intern","start_date":"2023-01-01","end_date":"2025-03-01","is_current":false}]"""
        val load = ScriptedTransport().respond(200, careerRows).respond(200, "[" + graduate("EMPLOYED") + "]")
        val career = TerminalReport.expectSuccess(feature, repo(load).loadCareer())
        TerminalReport.expectEquals(feature, "Android Developer", career.current?.title)
        TerminalReport.expectEquals(feature, 2025, career.current?.startYear)
        TerminalReport.expectEquals(feature, null, career.current?.endYear)
        TerminalReport.expectEquals(feature, 1, career.entries.size)
        TerminalReport.expectEquals(feature, 2025, career.entries[0].endYear)
        TerminalReport.expectEquals(feature, EmploymentStatus.EMPLOYED, career.employmentStatus)
        TerminalReport.step(feature, "career")

        val set = ScriptedTransport()
            .respond(200, """{"id":"c-new","job_title":"Android Developer"}""")
            .respond(200, careerRows)
            .respond(200, "[" + graduate("EMPLOYED") + "]")
        TerminalReport.expectSuccess(feature, repo(set).setCurrentJob("Android Developer", "Nile Apps", 2026))
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/set_current_job", set.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\"p_company_name\":\"Nile Apps\",\"p_job_title\":\"Android Developer\",\"p_start_date\":\"2026-01-01\"}",
            set.requests[0].body
        )
        TerminalReport.step(feature, "set current job")

        val early = ScriptedTransport().respond(422, """{"code":"PT422","message":"START_BEFORE_PREVIOUS"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("START_BEFORE_PREVIOUS"),
            failureOf(repo(early).setCurrentJob("A", "B", 2000))
        )
        val student = ScriptedTransport().respond(403, """{"code":"PT403","message":"GRADUATE_PROFILE_REQUIRED"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Forbidden("GRADUATE_PROFILE_REQUIRED"),
            failureOf(repo(student).setCurrentJob("A", "B", 2026))
        )
        TerminalReport.step(feature, "business errors keep their code")
    }
}
''')

put(TEST + "/repository/RealNotificationInsightRecommendationTest.kt", r'''
package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealInsightRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealNotificationRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealRecommendationRepository
import com.example.alumni_connect_ai_redesign.domain.model.MatchBand
import com.example.alumni_connect_ai_redesign.domain.model.NotificationKind
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationBadge
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationFilter
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.model.SkillGapSeverity
import com.example.alumni_connect_ai_redesign.testkit.FixedClock
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

class RealNotificationInsightRecommendationTest {

    private val feature = "RealNotificationInsight"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val n1 = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    private val n2 = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"
    private val opp1 = "cccccccc-cccc-cccc-cccc-cccccccccccc"
    private val opp2 = "dddddddd-dddd-dddd-dddd-dddddddddddd"
    private val opp3 = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"

    private fun gateway(transport: ScriptedTransport) =
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val notificationRows = """[
        {"id":"$n1","type":"APPLICATION_STATUS_UPDATED","title":"تحديث طلبك","body":"تم قبول طلبك","is_read":false,"created_at":"2026-12-04T10:00:00+00:00"},
        {"id":"$n2","type":"TRAINING_WAITLIST_PROMOTED","title":"تمت ترقيتك","body":"حصلت على مقعد","is_read":true,"created_at":"2026-12-03T10:00:00+00:00"}]"""

    @Test
    fun notificationsListMarkReadAndMarkAll() = runBlocking<Unit> {
        val list = ScriptedTransport().respond(200, notificationRows)
        val page = TerminalReport.expectSuccess(
            feature,
            RealNotificationRepository(gateway(list)).loadNotifications(PageRequest.First)
        )
        TerminalReport.expectEquals(feature, 2, page.items.size)
        TerminalReport.expectEquals(feature, NotificationKind.APPLICATION_STATUS, page.items[0].kind)
        TerminalReport.expectEquals(feature, false, page.items[0].isRead)
        TerminalReport.expectEquals(feature, NotificationKind.WAITLIST_PROMOTION, page.items[1].kind)
        TerminalReport.expectEquals(feature, false, page.hasMore)
        TerminalReport.expectTrue(feature, list.requests[0].url.contains("order=created_at.desc"), "newest first")
        TerminalReport.step(feature, "list")

        val read = ScriptedTransport().respond(
            200,
            """[{"id":"$n1","type":"APPLICATION_STATUS_UPDATED","title":"t","body":"b","is_read":true,"created_at":"2026-12-04T10:00:00+00:00"}]"""
        )
        val updated = TerminalReport.expectSuccess(feature, RealNotificationRepository(gateway(read)).markRead(n1))
        TerminalReport.expectEquals(feature, true, updated.isRead)
        TerminalReport.expectEquals(feature, "PATCH", read.requests[0].method)
        TerminalReport.expectTrue(feature, read.requests[0].url.contains("id=eq.$n1"), "filter by id")
        TerminalReport.expectEquals(feature, "{\"is_read\":true}", read.requests[0].body)
        val gone = RealNotificationRepository(gateway(ScriptedTransport().respond(200, "[]"))).markRead(n2)
        TerminalReport.expectEquals(feature, AppError.NotFound("notification_not_found"), failureOf(gone))
        TerminalReport.step(feature, "mark read")

        val all = ScriptedTransport().respond(200, "[]").respond(200, notificationRows)
        val items = TerminalReport.expectSuccess(feature, RealNotificationRepository(gateway(all)).markAllRead())
        TerminalReport.expectTrue(feature, all.requests[0].url.contains("is_read=eq.false"), "filtered patch")
        TerminalReport.expectEquals(feature, 2, items.size)
        TerminalReport.step(feature, "mark all")
    }

    @Test
    fun insightsFromGapsMarketAndUpcomingTraining() = runBlocking<Unit> {
        val gaps = """[
            {"skill_id":"PYTHON","canonical_name":"Python","recommendations_count":4,
             "learning_opportunities":[{"opportunity_id":"$opp1","type":"TRAINING","title":"Python"}]},
            {"skill_id":"STATISTICS","canonical_name":"Statistics","recommendations_count":1,"learning_opportunities":[]}]"""
        val market = """{"active_job_count":20,
            "top_demand_skills":[{"skill_id":"SQL","canonical_name":"SQL","job_count":12},
                                 {"skill_id":"PYTHON","canonical_name":"Python","job_count":8}],
            "priority_skill_gaps":[{"skill_id":"PYTHON","canonical_name":"Python","job_count":8}]}"""
        val transport = ScriptedTransport()
            .respond(200, gaps)
            .respond(200, market)
            .respond(200, """[{"id":"$opp1","title":"Python لتحليل البيانات","start_at":"2027-01-05T09:00:00+00:00"}]""")
        val insights = TerminalReport.expectSuccess(
            feature,
            RealInsightRepository(gateway(transport), FixedClock(1_795_000_000L)).loadInsights()
        )
        TerminalReport.expectEquals(feature, 2, insights.gaps.size)
        TerminalReport.expectEquals(feature, "Python", insights.gaps[0].skill)
        TerminalReport.expectEquals(feature, SkillGapSeverity.GAP, insights.gaps[0].severity)
        TerminalReport.expectEquals(feature, SkillGapSeverity.MEDIUM, insights.gaps[1].severity)
        TerminalReport.expectEquals(feature, "SQL", insights.demand[0].label)
        TerminalReport.expectEquals(feature, 12, insights.demand[0].openRoles)
        TerminalReport.expectEquals(feature, false, insights.demand[0].highlighted)
        TerminalReport.expectEquals(feature, true, insights.demand[1].highlighted)
        TerminalReport.expectEquals(feature, opp1, insights.suggested?.programId)
        TerminalReport.expectEquals(feature, ProgramKind.TRAINING, insights.suggested?.kind)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/get_skill_gaps", transport.requests[0].url)
        TerminalReport.expectTrue(feature, transport.requests[2].url.contains("start_at=gte."), "future trainings only")
        TerminalReport.step(feature, "insights")

        val empty = ScriptedTransport().respond(200, "[]").respond(200, """{"top_demand_skills":[],"priority_skill_gaps":[]}""")
        val none = TerminalReport.expectSuccess(
            feature,
            RealInsightRepository(gateway(empty), FixedClock()).loadInsights()
        )
        TerminalReport.expectEquals(feature, 0, none.gaps.size)
        TerminalReport.expectEquals(feature, null, none.suggested)
        TerminalReport.expectEquals(feature, 2, empty.requests.size)
        TerminalReport.step(feature, "no gaps, no extra request")
    }

    @Test
    fun recommendationsMapFilterAndPage() = runBlocking<Unit> {
        fun item(id: String, type: String, score: String, band: String, availability: String, matched: String) =
            """{"opportunity_id":"$id","score":$score,"band":"$band","availability_status":$availability,
            "matched_skill_ids":$matched,"missing_skill_ids":["PYTHON"],"reasons":["r1"],"explanation_ar":"شرح",
            "opportunity":{"id":"$id","type":"$type","title":"T-$type","company_name":"Nile Analytics","status":"OPEN"}}"""
        val body = """{"source":"cache","items":[""" +
            item(opp1, "JOB", "88.5", "HIGH", "null", """["SQL"]""") + "," +
            item(opp2, "TRAINING", "70", "GOOD", "\"WAITLIST_ONLY\"", "[]") + "," +
            item(opp3, "INTERNSHIP", "0", "LOW", "\"UPCOMING\"", "[]") + "]}"
        val transport = ScriptedTransport()
            .respond(200, body)
            .respond(200, """[{"id":"SQL","canonical_name":"SQL"},{"id":"PYTHON","canonical_name":"Python"}]""")
        val repo = RealRecommendationRepository(gateway(transport))
        val all = TerminalReport.expectSuccess(feature, repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First))
        TerminalReport.expectEquals(feature, 3, all.items.size)
        TerminalReport.expectEquals(feature, base + "functions/v1/recommend", transport.requests[0].url)
        val job = all.items[0]
        TerminalReport.expectEquals(feature, RecommendationKind.JOB, job.kind)
        TerminalReport.expectEquals(feature, 89, job.matchScore)
        TerminalReport.expectEquals(feature, listOf("SQL"), job.skills)
        TerminalReport.expectEquals(feature, false, job.isProgram)
        TerminalReport.expectEquals(feature, MatchBand.STRONG, job.explanation?.band)
        TerminalReport.expectEquals(feature, "Python", job.explanation?.missingSkills?.first()?.name)
        val program = all.items[1]
        TerminalReport.expectEquals(feature, RecommendationKind.TRAINING_PROGRAM, program.kind)
        TerminalReport.expectEquals(feature, true, program.isProgram)
        TerminalReport.expectEquals(feature, RecommendationBadge.WAITLIST_ONLY, program.badge)
        val training = all.items[2]
        TerminalReport.expectEquals(feature, RecommendationKind.TRAINING, training.kind)
        TerminalReport.expectEquals(feature, RecommendationBadge.STARTING_SOON, training.badge)
        TerminalReport.expectEquals(feature, MatchBand.FAIR, training.explanation?.band)
        TerminalReport.step(feature, "mapping")

        // الفلتر والصفحة التالية بيكمّلوا من القائمة المحمّلة: مفيش نداء تاني (النقل مبرمج بنداءين بس).
        val jobs = TerminalReport.expectSuccess(
            feature,
            repo.loadRecommendations(RecommendationFilter.JOBS, PageRequest(cursor = "0"))
        )
        TerminalReport.expectEquals(feature, 1, jobs.items.size)
        val second = TerminalReport.expectSuccess(
            feature,
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest(cursor = "1", limit = 1))
        )
        TerminalReport.expectEquals(feature, listOf(opp2), second.items.map { it.id })
        TerminalReport.expectEquals(feature, true, second.hasMore)
        TerminalReport.expectEquals(feature, "2", second.nextCursor)
        TerminalReport.expectEquals(feature, 2, transport.requests.size)
        TerminalReport.step(feature, "filter and load more from the loaded list")

        val limited = RealRecommendationRepository(
            gateway(ScriptedTransport().respond(429, """{"error":"RATE_LIMIT_EXCEEDED","retry_after_seconds":30}"""))
        ).loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        TerminalReport.expectEquals(feature, AppError.RateLimited(30L), failureOf(limited))
        TerminalReport.step(feature, "rate limit")
    }
}
''')

# ------------------------------------------------------------------------ README
README = "README.txt"
BODY = r'''
== Round 32: profile, notifications, insights and recommendations from local Supabase ==
Real only when SUPABASE_URL and SUPABASE_ANON_KEY are set (see round 29). Otherwise fakes.
New plumbing: ApiClient.patch, BackendGateway.insert/update/remove, OffsetPaging (cursor = offset).

Per-screen contract:
- Profile (28): profiles(full_name, avatar_url) + graduate_profiles + cv_documents count + first 3 skills.
  A non-graduate account gets Forbidden("GRADUATE_PROFILE_REQUIRED"). verified = true when the
  graduate row exists (the backend creates it only for verified graduates).
- Professional (30): graduate_profiles PATCH (employment_status, location, work_preferences).
  Model has 3 statuses: EMPLOYED (also FREELANCER/ENTREPRENEUR), STUDENT (= POSTGRADUATE), SEEKING (rest).
  An unchanged status keeps its stored value. work_preferences keeps other keys (preferred_cities).
- Skills (31): graduate_skills. Level 1-2 beginner, 3 intermediate, 4-5 advanced (writes 1/3/5).
  Add = name must match skills.canonical_name (catalogue is read-only), else Validation("skill_not_found").
  Edit changes level and years only (the name cannot change). Delete is a real DELETE.
- Career (32/33): career_history read; set current job = rpc/set_current_job (start date = Jan 1 of the
  year; a year earlier than the current job's start gives Validation("START_BEFORE_PREVIOUS")).
- Notifications (35): notifications newest first, only application/registration types and waitlist
  promotion. Mark read = PATCH is_read. Mark all = one PATCH with is_read=eq.false.
  No recommendation, CV-analysis or post-comment notifications exist in the backend.
- Insights (20): rpc/get_skill_gaps + rpc/get_career_market_insights + the nearest future TRAINING that
  covers a gap. Gap severity (3+ recommendations = gap) is a client rule, not from the server.
- Recommendations (19): functions/v1/recommend (computes only when inputs changed). JOB = job,
  INTERNSHIP = training (opens the opportunity), TRAINING = program. The filter and "load more" run on
  the loaded list; the first page always calls the function. 429 = RateLimited.
- Application status: SHORTLISTED and INTERVIEW now exist (detail screen pill + strings).
- Not in the app models, so not wired: projects, certifications (tables exist, no screen or contract).
- Still fake: CV screens (upload needs Storage + file picker: round 33), settings, avatar upload,
  account deletion, attendance, community, company, faculty and admin screens.
'''
if not os.path.exists(README):
    print("README   README.txt not found: section skipped")
else:
    text = open(README, encoding="utf-8").read()
    if "Round 32: profile" in text:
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
