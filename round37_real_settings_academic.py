#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 37 — الإعدادات الحقيقية، حذف الحساب، والسجل الأكاديمي الحقيقي

اللي بيتعمل:
1. `RealSettingsRepository` — تفضيلات الخصوصية من `graduate_profiles.hidden_fields`
   (مصفوفة نصوص: location / career_interests / work_preferences / avatar_url)،
   وطلب حذف الحساب من `rpc/request_account_deletion`.
2. `RealAcademicRepository` + `AcademicRowMapper` — قراءة صف
   `student_academic_records` بتاع المستخدم (RLS).
3. `AcademicRecord` بقى فيه `trackName` و`levelNumber`: السجل الحقيقي فيه اسم
   برنامج ("Software Engineering") ومستوى رقمي (١-٥)، مش "علمي/أدبي" و
   "أولى..رابعة". الشاشة بتعرض القيم الحقيقية لما تكون موجودة.
4. توصيل الاتنين في `AppContainer` (الوضع الحقيقي بس لما SUPABASE_URL و
   SUPABASE_ANON_KEY موجودين)، وإلا الـ Fake زي ما هو.
5. اختبارات للمستودعين الجديدين.

مفيش تغيير في أي واجهة مستودع ولا في ViewModel ولا في التنقّل.
السكربت idempotent، والـ README بيتخطى لو مش موجود.
"""

import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

ACADEMIC_ROW_MAPPER = '''package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack

/**
 * صف `student_academic_records` (RLS بيرجّع صف المستخدم نفسه بس).
 *
 * السجل الحقيقي مختلف عن بيانات الإطار: `academic_track` اسم برنامج
 * ("Software Engineering") و`academic_level` رقم من ١ لـ ٥، مش "علمي/أدبي"
 * و"أولى..رابعة". عشان كده القيم الحقيقية بتتمرّر زي ما هي في
 * [AcademicRecord.trackName] و[AcademicRecord.levelNumber]، والشاشة بتعرضهم
 * بدل الأسماء المترجمة.
 *
 * الـ enum بيفضل موجود عشان العقد ما يتغيّرش، وقيمته مش بتتعرض في الوضع
 * الحقيقي: كل برامج السجل الحالية هندسة/حاسبات فبتتحسب SCIENTIFIC، والمستوى
 * اللي فوق الرابعة بياخد FOURTH كأعلى قيمة في الـ enum.
 */
object AcademicRowMapper {

    const val SELECT = "department,major,academic_track,academic_level,gpa,gpa_scale"

    fun record(row: Map<String, Any?>): AcademicRecord? {
        val department = AppRows.text(row, "department") ?: return null
        val major = AppRows.text(row, "major") ?: return null
        val levelNumber = (AppRows.number(row, "academic_level") ?: return null).toInt()
        val gpa = (row["gpa"] as? Number)?.toDouble() ?: return null
        val gpaScale = (row["gpa_scale"] as? Number)?.toDouble() ?: DEFAULT_GPA_SCALE
        return AcademicRecord(
            department = department,
            major = major,
            track = AcademicTrack.SCIENTIFIC,
            level = levelOf(levelNumber),
            gpa = gpa,
            gpaScale = gpaScale,
            trackName = AppRows.text(row, "academic_track"),
            levelNumber = levelNumber
        )
    }

    private fun levelOf(number: Int): AcademicLevel = when (number) {
        1 -> AcademicLevel.FIRST
        2 -> AcademicLevel.SECOND
        3 -> AcademicLevel.THIRD
        else -> AcademicLevel.FOURTH
    }

    /** السجل بيقول `gpa_scale = 4.0` صراحةً؛ القيمة دي احتياطي لو العمود ناقص. */
    private const val DEFAULT_GPA_SCALE = 4.0
}
'''

REAL_ACADEMIC = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.AcademicRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AcademicRecord
import com.example.alumni_connect_ai_redesign.domain.repository.AcademicRepository

/**
 * السجل الأكاديمي من `student_academic_records` — قراءة فقط، زي العقد.
 *
 * RLS بيرجّع صف المستخدم بس، فمفيش فلتر بـ id هنا. الحساب اللي مالوش صف
 * (زي حساب خريج) بيرجع `NotFound(ACADEMIC_RECORD_NOT_FOUND)`، والشاشة بتعرض
 * رسالة "مش موجود" مع إعادة المحاولة.
 */
class RealAcademicRepository(
    private val gateway: BackendGateway
) : AcademicRepository {

    override suspend fun loadAcademicRecord(): AppResult<AcademicRecord> {
        val rows = gateway.rows(
            "rest/v1/student_academic_records",
            mapOf("select" to AcademicRowMapper.SELECT, "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(RECORD_NOT_FOUND_CODE))
        val record = AcademicRowMapper.record(row)
            ?: return AppResult.Failure(AppError.MalformedResponse)
        return AppResult.Success(record)
    }

    private companion object {
        const val RECORD_NOT_FOUND_CODE = "ACADEMIC_RECORD_NOT_FOUND"
    }
}
'''

REAL_SETTINGS = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.mapper.SettingsMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.AccountDeletionRequest
import com.example.alumni_connect_ai_redesign.domain.model.AppInstant
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository

/**
 * الإعدادات من Supabase المحلي.
 *
 * - الخصوصية مش أربع أعمدة بوليان، لكن `graduate_profiles.hidden_fields`:
 *   مصفوفة نصوص مسموح فيها `location` و`career_interests` و`work_preferences`
 *   و`avatar_url` (الصورة = `avatar_url`). القراءة والكتابة على صف المستخدم بس
 *   لأن RLS هي اللي بتحدد الصف.
 * - أي حساب مالوش صف خريج بيرجع `Forbidden("GRADUATE_PROFILE_REQUIRED")`،
 *   زي الملف المهني بالظبط، لأن مفاتيح الخصوصية كلها على صف الخريج.
 * - حذف الحساب: `rpc/request_account_deletion` بيرجّع معرّف الطلب بس (مفيش وقت
 *   في الرد)، فبناخد وقت الطلب من ساعة الجهاز. السيرفر بيحوّل حالة الحساب
 *   لـ SUSPENDED فوراً، والتنفيذ نفسه بعد مراجعة الإدارة.
 */
class RealSettingsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?,
    private val clock: AppClock
) : SettingsRepository {

    override suspend fun loadPrivacy(): AppResult<PrivacyPreferences> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val row = graduateRow(uid).getOrReturn { return it }
        return AppResult.Success(SettingsMapper.toDomain(hiddenFields(row)))
    }

    override suspend fun setPrivacy(
        setting: PrivacySetting,
        hidden: Boolean
    ): AppResult<PrivacyPreferences> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val row = graduateRow(uid).getOrReturn { return it }
        val field = SettingsMapper.hiddenFieldOf(setting)
        val current = hiddenFields(row)
        val next = if (hidden) current + field else current - field
        val updated = gateway.update(
            "rest/v1/graduate_profiles",
            mapOf("profile_id" to "eq.$uid"),
            mapOf("hidden_fields" to next.sorted())
        ).getOrReturn { return it }.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(SettingsMapper.toDomain(hiddenFields(updated)))
    }

    override suspend fun requestAccountDeletion(): AppResult<AccountDeletionRequest> {
        val value = when (
            val result = gateway.rpcJson("request_account_deletion", mapOf("p_reason" to null))
        ) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.value
        }
        if (value !is String || value.isBlank()) {
            return AppResult.Failure(AppError.MalformedResponse)
        }
        return AppResult.Success(
            AccountDeletionRequest(
                requestedAt = AppInstant(clock.nowEpochSeconds() * MILLIS_PER_SECOND)
            )
        )
    }

    private suspend fun graduateRow(uid: String): AppResult<Map<String, Any?>> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to HIDDEN_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(row)
    }

    private fun hiddenFields(row: Map<String, Any?>): Set<String> =
        MiniJson.asList(row["hidden_fields"]).orEmpty().filterIsInstance<String>().toSet()

    private fun graduateRequired(): AppResult.Failure =
        AppResult.Failure(AppError.Forbidden(GRADUATE_REQUIRED_CODE))

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private companion object {
        const val HIDDEN_SELECT = "profile_id,hidden_fields"
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
        const val MILLIS_PER_SECOND = 1_000L
    }
}
'''

TEST_SETTINGS = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealSettingsRepository
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الإعدادات الحقيقية: الخصوصية من hidden_fields، وطلب حذف الحساب. */
class RealSettingsRepositoryTest {

    private val feature = "RealSettings"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val requestId = "99999999-8888-7777-6666-555555555555"

    private val clock = object : AppClock {
        override fun nowEpochSeconds(): Long = 1_760_000_000L
    }

    private fun repo(transport: ScriptedTransport) = RealSettingsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid },
        clock = clock
    )

    private fun graduate(hidden: String) =
        """[{"profile_id":"$uid","hidden_fields":$hidden}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun privacyComesFromHiddenFields() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, graduate("""["location","avatar_url"]"""))
        val privacy = TerminalReport.expectSuccess(feature, repo(transport).loadPrivacy())

        TerminalReport.expectEquals(feature, true, privacy.locationHidden)
        TerminalReport.expectEquals(feature, false, privacy.interestsHidden)
        TerminalReport.expectEquals(feature, false, privacy.workPreferencesHidden)
        TerminalReport.expectEquals(feature, true, privacy.photoHidden)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/graduate_profiles?"),
            "unexpected privacy URL " + transport.requests[0].url
        )
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("profile_id=eq.$uid"),
            "privacy read must filter by the caller id"
        )
        TerminalReport.step(feature, "privacy read")
    }

    @Test
    fun hidingOneFieldPatchesTheWholeArray() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, graduate("""["avatar_url"]"""))
            .respond(200, graduate("""["avatar_url","location"]"""))

        val privacy = TerminalReport.expectSuccess(
            feature,
            repo(transport).setPrivacy(PrivacySetting.LOCATION, true)
        )

        TerminalReport.expectEquals(feature, true, privacy.locationHidden)
        TerminalReport.expectEquals(feature, true, privacy.photoHidden)
        TerminalReport.expectTrue(
            feature,
            transport.requests[1].url.contains("rest/v1/graduate_profiles?profile_id=eq.$uid"),
            "patch must target the caller row"
        )
        TerminalReport.expectEquals(
            feature,
            """{"hidden_fields":["avatar_url","location"]}""",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "hide location")
    }

    @Test
    fun showingAFieldRemovesItFromTheArray() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, graduate("""["avatar_url","location"]"""))
            .respond(200, graduate("""["avatar_url"]"""))

        val privacy = TerminalReport.expectSuccess(
            feature,
            repo(transport).setPrivacy(PrivacySetting.LOCATION, false)
        )

        TerminalReport.expectEquals(feature, false, privacy.locationHidden)
        TerminalReport.expectEquals(
            feature,
            """{"hidden_fields":["avatar_url"]}""",
            transport.requests[1].body.orEmpty()
        )
        TerminalReport.step(feature, "show location")
    }

    @Test
    fun noGraduateRowMeansNoPrivacySettings() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[]")
        val failure = failureOf(repo(transport).loadPrivacy())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.Forbidden,
            "expected Forbidden, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "GRADUATE_PROFILE_REQUIRED",
            (failure as AppError.Forbidden).code
        )
        TerminalReport.step(feature, "no graduate profile")
    }

    @Test
    fun deletionRequestRecordsTheRequestIdAndTheClientTime() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, """ "$requestId" """.trim())
        val request = TerminalReport.expectSuccess(feature, repo(transport).requestAccountDeletion())

        TerminalReport.expectEquals(feature, 1_760_000_000_000L, request.requestedAt.epochMillis)
        TerminalReport.expectEquals(
            feature,
            base + "rest/v1/rpc/request_account_deletion",
            transport.requests[0].url
        )
        TerminalReport.expectEquals(
            feature,
            """{"p_reason":null}""",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "deletion request")
    }

    @Test
    fun anOpenDeletionRequestStaysAConflict() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(409, """{"code":"PT409","message":"ACCOUNT_DELETION_ALREADY_OPEN"}""")
        val failure = failureOf(repo(transport).requestAccountDeletion())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.Conflict,
            "expected Conflict, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "ACCOUNT_DELETION_ALREADY_OPEN",
            (failure as AppError.Conflict).code
        )
        TerminalReport.step(feature, "already open")
    }
}
'''

TEST_ACADEMIC = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealAcademicRepository
import com.example.alumni_connect_ai_redesign.domain.model.AcademicLevel
import com.example.alumni_connect_ai_redesign.domain.model.AcademicTrack
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** السجل الأكاديمي الحقيقي: صف RLS واحد، واسم البرنامج والمستوى الرقمي. */
class RealAcademicRepositoryTest {

    private val feature = "RealAcademic"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"

    private fun repo(transport: ScriptedTransport) = RealAcademicRepository(
        BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers)
    )

    private val recordRow = """[{"department":"هندسة البرمجيات","major":"هندسة البرمجيات",
        "academic_track":"Software Engineering","academic_level":3,
        "gpa":3.42,"gpa_scale":4.0}]"""

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun theRealRowKeepsItsOwnTrackAndLevel() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, recordRow)
        val record = TerminalReport.expectSuccess(feature, repo(transport).loadAcademicRecord())

        TerminalReport.expectEquals(feature, "Software Engineering", record.trackName)
        TerminalReport.expectEquals(feature, 3, record.levelNumber)
        TerminalReport.expectEquals(feature, AcademicTrack.SCIENTIFIC, record.track)
        TerminalReport.expectEquals(feature, AcademicLevel.THIRD, record.level)
        TerminalReport.expectEquals(feature, 3.42, record.gpa)
        TerminalReport.expectEquals(feature, 4.0, record.gpaScale)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/student_academic_records?"),
            "unexpected academic URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "record read")
    }

    @Test
    fun anAccountWithoutARecordGetsNotFound() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[]")
        val failure = failureOf(repo(transport).loadAcademicRecord())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.NotFound,
            "expected NotFound, got " + failure
        )
        TerminalReport.expectEquals(
            feature,
            "ACADEMIC_RECORD_NOT_FOUND",
            (failure as AppError.NotFound).code
        )
        TerminalReport.step(feature, "no record")
    }

    @Test
    fun aServerErrorIsReported() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(500, "")
        val failure = failureOf(repo(transport).loadAcademicRecord())

        TerminalReport.expectTrue(
            feature,
            failure is AppError.ServerError,
            "expected ServerError, got " + failure
        )
        TerminalReport.step(feature, "server error")
    }
}
'''

NEW_FILES = [
    (MAIN + "/data/mapper/AcademicRowMapper.kt", ACADEMIC_ROW_MAPPER),
    (MAIN + "/data/repository/RealAcademicRepository.kt", REAL_ACADEMIC),
    (MAIN + "/data/repository/RealSettingsRepository.kt", REAL_SETTINGS),
    (TEST + "/repository/RealAcademicRepositoryTest.kt", TEST_ACADEMIC),
    (TEST + "/repository/RealSettingsRepositoryTest.kt", TEST_SETTINGS),
]

# ---------------------------------------------------------------- patches

MAPPER_OLD = '''    fun toDomain(dto: AccountDeletionRequestDto): AccountDeletionRequest =
        AccountDeletionRequest(
            requestedAt = AppInstant(Iso8601.parseMillis(dto.requested_at))
        )
}'''

MAPPER_NEW = '''    fun toDomain(dto: AccountDeletionRequestDto): AccountDeletionRequest =
        AccountDeletionRequest(
            requestedAt = AppInstant(Iso8601.parseMillis(dto.requested_at))
        )

    /** قيم `graduate_profiles.hidden_fields` المسموحة في العقد. */
    const val HIDDEN_LOCATION = "location"
    const val HIDDEN_INTERESTS = "career_interests"
    const val HIDDEN_WORK_PREFERENCES = "work_preferences"
    const val HIDDEN_PHOTO = "avatar_url"

    /** مفتاح الخصوصية في السجل الحقيقي — مش نفس اسم [PrivacySetting]. */
    fun hiddenFieldOf(setting: PrivacySetting): String = when (setting) {
        PrivacySetting.LOCATION -> HIDDEN_LOCATION
        PrivacySetting.INTERESTS -> HIDDEN_INTERESTS
        PrivacySetting.WORK_PREFERENCES -> HIDDEN_WORK_PREFERENCES
        PrivacySetting.PHOTO -> HIDDEN_PHOTO
    }

    /** السجل بيحفظ المخفي بس، فالمفاتيح اللي مش موجودة معناها "ظاهر". */
    fun toDomain(hiddenFields: Set<String>): PrivacyPreferences = PrivacyPreferences(
        locationHidden = HIDDEN_LOCATION in hiddenFields,
        interestsHidden = HIDDEN_INTERESTS in hiddenFields,
        workPreferencesHidden = HIDDEN_WORK_PREFERENCES in hiddenFields,
        photoHidden = HIDDEN_PHOTO in hiddenFields
    )
}'''

RECORD_OLD = '''data class AcademicRecord(
    val department: String,
    val major: String,
    val track: AcademicTrack,
    val level: AcademicLevel,
    val gpa: Double,
    val gpaScale: Double
)'''

RECORD_NEW = '''data class AcademicRecord(
    val department: String,
    val major: String,
    val track: AcademicTrack,
    val level: AcademicLevel,
    val gpa: Double,
    val gpaScale: Double,
    /**
     * اسم المسار زي ما هو في السجل الحقيقي ("Software Engineering" مثلاً).
     * null = مفيش سجل حقيقي، والشاشة بتعرض [track] المترجم.
     */
    val trackName: String? = null,
    /** رقم المستوى زي ما هو في السجل الحقيقي (١-٥). null = استخدم [level]. */
    val levelNumber: Int? = null
)'''

SCREEN_OLD = '''        appString(R.string.acad_label_track) to record.track.label(),
        appString(R.string.acad_label_level) to record.level.label()'''

SCREEN_NEW = '''        appString(R.string.acad_label_track) to (record.trackName ?: record.track.label()),
        appString(R.string.acad_label_level) to (
            record.levelNumber?.let { appString(R.string.acad_level_number, it) }
                ?: record.level.label()
            )'''

ACADEMIC_WIRING_OLD = '''    override val academicRepository: AcademicRepository by lazy {
        FakeAcademicRepository(dispatchers = dispatchers)
    }'''

ACADEMIC_WIRING_NEW = '''    override val academicRepository: AcademicRepository by lazy {
        if (supabase == null) {
            FakeAcademicRepository(dispatchers = dispatchers)
        } else {
            RealAcademicRepository(gateway = backend)
        }
    }'''

SETTINGS_WIRING_OLD = '''    override val settingsRepository: SettingsRepository by lazy {
        FakeSettingsRepository(dispatchers = dispatchers)
    }'''

SETTINGS_WIRING_NEW = '''    override val settingsRepository: SettingsRepository by lazy {
        if (supabase == null) {
            FakeSettingsRepository(dispatchers = dispatchers)
        } else {
            RealSettingsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } },
                clock = clock
            )
        }
    }'''

STRING_EN_OLD = '    <string name="acad_label_level">Level</string>'
STRING_EN_NEW = ('    <string name="acad_label_level">Level</string>\n'
                 '    <string name="acad_level_number">Level %1$d</string>')

STRING_AR_OLD = '    <string name="acad_label_level">المستوى</string>'
STRING_AR_NEW = ('    <string name="acad_label_level">المستوى</string>\n'
                 '    <string name="acad_level_number">المستوى %1$d</string>')

EDITS = [
    (MAIN + "/data/mapper/SettingsMapper.kt", MAPPER_OLD, MAPPER_NEW, "HIDDEN_LOCATION"),
    (MAIN + "/domain/model/AcademicRecord.kt", RECORD_OLD, RECORD_NEW, "trackName"),
    (MAIN + "/feature/academic/presentation/AcademicScreen.kt", SCREEN_OLD, SCREEN_NEW,
     "acad_level_number"),
    (MAIN + "/core/di/AppContainer.kt", ACADEMIC_WIRING_OLD, ACADEMIC_WIRING_NEW,
     "RealAcademicRepository("),
    (MAIN + "/core/di/AppContainer.kt", SETTINGS_WIRING_OLD, SETTINGS_WIRING_NEW,
     "RealSettingsRepository("),
    ("app/src/main/res/values/strings.xml", STRING_EN_OLD, STRING_EN_NEW, "acad_level_number"),
    ("app/src/main/res/values-ar/strings.xml", STRING_AR_OLD, STRING_AR_NEW, "acad_level_number"),
]

IMPORTS = [
    (MAIN + "/data/mapper/SettingsMapper.kt",
     "import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting"),
    (MAIN + "/core/di/AppContainer.kt",
     "import com.example.alumni_connect_ai_redesign.data.repository.RealAcademicRepository"),
    (MAIN + "/core/di/AppContainer.kt",
     "import com.example.alumni_connect_ai_redesign.data.repository.RealSettingsRepository"),
]

README_NEW = '''
الجولة ٣٧ — الإعدادات الحقيقية والسجل الأكاديمي
================================================
- الإعدادات: مفاتيح الخصوصية من `graduate_profiles.hidden_fields` (location،
  career_interests، work_preferences، avatar_url). الصورة = `avatar_url`.
- حذف الحساب: `rpc/request_account_deletion` بيرجّع معرّف الطلب، والسيرفر
  بيحوّل الحالة لـ SUSPENDED فوراً؛ التنفيذ بعد مراجعة الإدارة.
- السجل الأكاديمي: `student_academic_records` (RLS، صف واحد). اسم البرنامج
  والمستوى الرقمي بيتعرضوا زي ما هما جايين من السجل.
- الوضع الحقيقي بيشتغل بس لما SUPABASE_URL و SUPABASE_ANON_KEY موجودين؛ غير
  كده الـ Fake زي ما هو.
'''


def ensure_import(text, line):
    if line in text:
        return text
    lines = text.split("\n")
    last = -1
    for i, current in enumerate(lines):
        if current.strip().startswith("import "):
            last = i
    if last < 0:
        return text
    lines.insert(last + 1, line)
    return "\n".join(lines)


def main():
    root = os.getcwd()
    if not os.path.exists(os.path.join(root, "gradlew")) and not os.path.exists(
            os.path.join(root, "app", "src", "main", "AndroidManifest.xml")):
        print("! شكلك مش في جذر المشروع. شغّل السكربت من نفس مكان gradlew.")
        return 1

    changed = False

    for path, content in NEW_FILES:
        full = os.path.join(root, path)
        if os.path.exists(full):
            with open(full, encoding="utf-8") as fh:
                if fh.read() == content:
                    print("= " + path + ": موجود بنفس المحتوى")
                    continue
            print("= " + path + ": موجود بمحتوى مختلف — سيبه زي ما هو")
            continue
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(content)
        changed = True
        print("+ " + path)

    texts = {}
    failed = False
    for path, old, new, marker in EDITS:
        full = os.path.join(root, path)
        if not os.path.exists(full):
            print("!! مش لاقي " + path)
            failed = True
            continue
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        text = texts[full]
        if new in text:
            print("= " + path + ": متطبّق خلاص")
            continue
        if old not in text:
            print("!! " + path + ": مش لاقي البلوك المتوقع")
            failed = True
            continue
        texts[full] = text.replace(old, new, 1)
        changed = True
        print("+ " + path)

    if failed:
        print("!! التعديلات فيها مشكلة — الملفات الجديدة اتكتبت، لكن التعديلات لا.")
        print("   راجع السطور اللي فوق، ومفيش أي كتابة نص-نص.")
        return 1

    for path, line in IMPORTS:
        full = os.path.join(root, path)
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        before = texts[full]
        texts[full] = ensure_import(before, line)
        if texts[full] != before:
            changed = True
            print("+ " + path + ": استيراد " + line.rsplit(".", 1)[-1])

    for full, text in texts.items():
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(text)

    readme = os.path.join(root, "README.txt")
    if not os.path.exists(readme):
        print("= مفيش README.txt — قسم الـ README اتخطى")
    else:
        with open(readme, encoding="utf-8") as fh:
            text = fh.read()
        if "الجولة ٣٧" in text:
            print("= README: متطبّق خلاص")
        else:
            with open(readme, "w", encoding="utf-8") as fh:
                fh.write(text.rstrip("\n") + "\n" + README_NEW)
            changed = True
            print("+ README")

    if not changed:
        print("= مفيش أي تغيير — كل حاجة متطبّقة خلاص")
    print("تم.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
