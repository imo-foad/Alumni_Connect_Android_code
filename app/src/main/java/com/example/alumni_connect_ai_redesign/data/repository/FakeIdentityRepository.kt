package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.data.mapper.AccountEntryMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.AccountIdentitiesDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.IdentityDto
import com.example.alumni_connect_ai_redesign.domain.model.AccountIdentities
import com.example.alumni_connect_ai_redesign.domain.repository.AccountEntryRepository
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityNote
import com.example.alumni_connect_ai_redesign.domain.model.IdentityPermission
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * حالات شاشة الهويات اللي في التصميم.
 *
 * - [DEFAULT]: هويتان موثّقتان — خريج نشطة وطالب غير مفعّلة (الإطار ٠٨).
 * - [NONE]: لا توجد هويات مرتبطة (الإطار ٠٩).
 * - [ERROR]: فشل شبكة، عشان حالة الخطأ تتشاف.
 */
enum class IdentityScenario { DEFAULT, NONE, ERROR }

/**
 * اللي بيرجع لقرار الدخول:
 * - [SINGLE_DEFAULT]: هوية واحدة (الافتراضية) — الديمو الحالي، بيدخل على لوحة هيئة التدريس.
 * - [MULTIPLE]: كل الهويات — الدخول بيروح لشاشة الهويات.
 * - [NONE]: ولا هوية — شاشة الهويات بحالتها الفاضية.
 * - [ERROR]: فشل شبكة — شاشة الدخول بإعادة محاولة.
 */
enum class AccountEntryScenario { SINGLE_DEFAULT, MULTIPLE, NONE, ERROR }

/**
 * تنفيذ مؤقت للهويات — بيطابق الإطارين ٠٨ و٠٩ حرفياً:
 *
 * - خريج · نظم المعلومات، موثّقة ١٢ نوفمبر ٢٠٢٦، نشطة، وصلاحياتها
 *   عرض الفرص + التقديم + التوصيات.
 * - طالب · نظم المعلومات، موثّقة وغير مفعّلة، وصلاحياتها عرض الفرص + التدريب
 *   وملاحظة "لا حاجة لحساب جديد".
 *
 * [activateIdentity] بتنقل التفعيل للهوية المطلوبة وبترجّع القائمة الجديدة،
 * ولو الهوية مش موجودة بترجّع رفض تحقق بالكود [IDENTITY_NOT_FOUND_CODE].
 */
class FakeIdentityRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 600L,
    private val scenario: IdentityScenario = IdentityScenario.DEFAULT,
    private val entry: AccountEntryScenario = AccountEntryScenario.SINGLE_DEFAULT,
    private val demoAccount: DemoAccount = DemoAccount()
) : IdentityRepository, AccountEntryRepository {

    /** قرار الدخول: [AccountEntryScenario] بيحدد كام هوية الحساب بيرجّعها للدخول. */
    override suspend fun loadAccountIdentities(): AppResult<AccountIdentities> {
        withContext(dispatchers.io) { delay(latencyMillis) }
        if (scenario == IdentityScenario.ERROR || entry == AccountEntryScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        // الديمو: الهوية الافتراضية بتتبع بريد الدخول (مرة واحدة). بدون دخول جديد الهوية الحالية تفضل.
        if (entry == AccountEntryScenario.SINGLE_DEFAULT) {
            demoAccount.takePreferredKind()?.let { kind ->
                if (identities.any { it.kind == kind }) {
                    identities = identities.map { it.copy(isActive = it.kind == kind) }
                }
            }
        }
        val visible = when (entry) {
            // الديمو: الحساب بيدخل على هويته الافتراضية (هيئة التدريس identity-faculty) → لوحة الهيئة.
            AccountEntryScenario.SINGLE_DEFAULT -> identities.filter { it.isActive }.take(1)
            AccountEntryScenario.MULTIPLE -> identities
            AccountEntryScenario.NONE -> emptyList()
            AccountEntryScenario.ERROR -> emptyList()
        }
        val dto = AccountIdentitiesDto(
            identities = visible.map {
                IdentityDto(
                    id = it.id,
                    kind = it.kind.name,
                    program = it.program,
                    verified_at = Iso8601.format(it.verifiedAtEpochMillis),
                    is_active = it.isActive,
                    avatar_initial = it.avatarInitial
                )
            },
            default_identity_id = identities.firstOrNull { it.isActive }?.id
        )
        // الـmapper هو المسار الوحيد للتحويل زي الشبكة الحقيقية.
        return AppResult.Success(AccountEntryMapper.toDomain(dto))
    }

    /** هوية هيئة التدريس — بتتضاف فوق هويتَي الإطار ٠٨ عشان دور الهيئة يبقى متاح. */
    private val facultyIdentity = Identity(
        id = ID_FACULTY,
        kind = IdentityKind.FACULTY,
        program = "نظم المعلومات",
        verifiedAtEpochMillis = verifiedDate(year = 2026, monthIndex = Calendar.NOVEMBER, day = 12),
        isActive = true,
        permissions = listOf(IdentityPermission.VIEW_OPPORTUNITIES),
        avatarInitial = "م"
    )

    /** هوية شركة موثّقة — بتفتح لوحة الشركة (الإطار ٣٩). */
    private val companyIdentity = Identity(
        id = ID_COMPANY,
        kind = IdentityKind.COMPANY,
        program = "النيل للتقنية",
        verifiedAtEpochMillis = verifiedDate(year = 2026, monthIndex = Calendar.NOVEMBER, day = 12),
        isActive = false,
        permissions = listOf(IdentityPermission.VIEW_OPPORTUNITIES),
        avatarInitial = "ن"
    )

    /** هوية أدمن (الإطار ٥١): بتفتح لوحة الإدارة. الصلاحية الحقيقية بيتحقق منها السيرفر. */
    private val adminIdentity = Identity(
        id = ID_ADMIN,
        kind = IdentityKind.ADMIN,
        program = "إدارة المنصة",
        verifiedAtEpochMillis = verifiedDate(year = 2026, monthIndex = Calendar.NOVEMBER, day = 12),
        isActive = false,
        permissions = emptyList(),
        avatarInitial = "أ"
    )

    private var identities: List<Identity> = when (scenario) {
        IdentityScenario.DEFAULT -> listOf(
            Identity(
                id = ID_GRADUATE,
                kind = IdentityKind.GRADUATE,
                program = "نظم المعلومات",
                verifiedAtEpochMillis = verifiedDate(year = 2026, monthIndex = Calendar.NOVEMBER, day = 12),
                isActive = false,
                permissions = listOf(
                    IdentityPermission.VIEW_OPPORTUNITIES,
                    IdentityPermission.APPLY,
                    IdentityPermission.RECOMMENDATIONS
                ),
                avatarInitial = "خ"
            ),
            Identity(
                id = ID_STUDENT,
                kind = IdentityKind.STUDENT,
                program = "نظم المعلومات",
                verifiedAtEpochMillis = verifiedDate(year = 2026, monthIndex = Calendar.NOVEMBER, day = 12),
                isActive = false,
                permissions = listOf(
                    IdentityPermission.VIEW_OPPORTUNITIES,
                    IdentityPermission.TRAINING
                ),
                note = IdentityNote.NO_NEW_ACCOUNT,
                avatarInitial = "ط",
                avatarTint = 0xFFE2DACA
            ),
            facultyIdentity,
            companyIdentity,
            adminIdentity
        )

        else -> emptyList()
    }

    override suspend fun loadIdentities(): AppResult<List<Identity>> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == IdentityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        return AppResult.Success(identities)
    }

    override suspend fun activateIdentity(identityId: String): AppResult<List<Identity>> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == IdentityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (identities.none { it.id == identityId }) {
            return AppResult.Failure(AppError.Validation(code = IDENTITY_NOT_FOUND_CODE))
        }

        identities = identities.map { it.copy(isActive = it.id == identityId) }
        return AppResult.Success(identities)
    }

    private fun verifiedDate(year: Int, monthIndex: Int, day: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(year, monthIndex, day, 9, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    companion object {
        const val ID_GRADUATE = "identity-graduate"
        const val ID_STUDENT = "identity-student"
        const val ID_FACULTY = "identity-faculty"
        const val ID_COMPANY = "identity-company"
        const val ID_ADMIN = "identity-admin"

        /** كود رفض التحقق لما الهوية المطلوبة مش موجودة. */
        const val IDENTITY_NOT_FOUND_CODE = "identity_not_found"
    }
}
