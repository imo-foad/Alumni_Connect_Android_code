package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.DocumentKind
import com.example.alumni_connect_ai_redesign.domain.model.DocumentRequirement
import com.example.alumni_connect_ai_redesign.domain.model.Eligibility
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentType
import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus
import com.example.alumni_connect_ai_redesign.domain.model.SkillRequirement
import com.example.alumni_connect_ai_redesign.domain.repository.OpportunityRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * حالات شاشة الفرص اللي التصميم بيرسمها.
 *
 * - [DEFAULT]: ست فرص — ثلاث وظائف مفتوحة زي الإطار ١٠، ووظيفة مغلقة
 *   (عشان حالة "مغلقة" في الإطار ١١)، وتدريب وبرنامج للشريط المقسّم.
 * - [EMPTY]: مفيش فرص (قائمة فاضية).
 * - [ERROR]: فشل شبكة.
 */
enum class OpportunityScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للفرص — بيانات في الذاكرة مطابقة للإطارين ١٠ و١١:
 *
 * - Data Analyst / Nile Analytics / القاهرة / يتطلب CV، آخر موعد ٣٠ ديسمبر،
 *   مفتوحة، وتفاصيلها هي الإطار ١١ بالحرف (مستوفٍ للشروط، سيرة نشطة إلزامية،
 *   مهارات SQL وPower BI وExcel عندك وPython لا، ونفس نص الوصف).
 * - Junior BI Developer / Delta Insights / القاهرة / محفوظة (أيقونة الكتاب
 *   بلون برتقالي).
 * - Reporting Analyst / Cairo Data / هجين / من غير شرط CV.
 * - وظيفة مغلقة، وتدريب، وبرنامج.
 *
 * [toggleSaved] بتقلب الحفظ في الذاكرة وبترجّع الفرصة المحدّثة، و[latencyMillis]
 * بيحاكي زمن الشبكة.
 */
class FakeOpportunityRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 600L,
    private val scenario: OpportunityScenario = OpportunityScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() }
) : OpportunityRepository {

    private var opportunities: List<Opportunity> = if (scenario == OpportunityScenario.DEFAULT) {
        defaultOpportunities()
    } else {
        emptyList()
    }

    override suspend fun loadOpportunities(): AppResult<List<Opportunity>> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == OpportunityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        return AppResult.Success(opportunities)
    }

    override suspend fun loadOpportunity(id: String): AppResult<OpportunityDetail> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == OpportunityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        val opportunity = opportunities.firstOrNull { it.id == id }
            ?: return AppResult.Failure(AppError.Validation(code = OPPORTUNITY_NOT_FOUND_CODE))

        return AppResult.Success(detailFor(opportunity))
    }

    override suspend fun toggleSaved(id: String): AppResult<Opportunity> {
        withContext(dispatchers.io) { delay(latencyMillis / 2) }

        if (scenario == OpportunityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        val current = opportunities.firstOrNull { it.id == id }
            ?: return AppResult.Failure(AppError.Validation(code = OPPORTUNITY_NOT_FOUND_CODE))

        val updated = current.copy(isSaved = !current.isSaved)
        opportunities = opportunities.map { if (it.id == id) updated else it }
        return AppResult.Success(updated)
    }

    private fun defaultOpportunities(): List<Opportunity> = listOf(
        Opportunity(
            id = ID_DATA_ANALYST,
            title = "Data Analyst",
            organizationName = "Nile Analytics",
            organizationInitial = "N",
            organizationVerified = true,
            location = "القاهرة",
            kind = OpportunityKind.JOB,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2026, Calendar.DECEMBER, 30),
            publishedAtEpochMillis = daysAgo(2),
            requiresCv = true
        ),
        Opportunity(
            id = ID_BI_DEVELOPER,
            title = "Junior BI Developer",
            organizationName = "Delta Insights",
            organizationInitial = "D",
            organizationTint = 0xFFE6DECD,
            location = "القاهرة",
            kind = OpportunityKind.JOB,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2027, Calendar.JANUARY, 15),
            publishedAtEpochMillis = daysAgo(4),
            isSaved = true,
            requiresCv = true
        ),
        Opportunity(
            id = ID_REPORTING_ANALYST,
            title = "Reporting Analyst",
            organizationName = "Cairo Data",
            organizationInitial = "C",
            organizationTint = 0xFFE3E6DD,
            location = "هجين",
            kind = OpportunityKind.JOB,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2027, Calendar.JANUARY, 10),
            publishedAtEpochMillis = daysAgo(6),
            requiresCv = false
        ),
        Opportunity(
            id = ID_BI_INTERN,
            title = "BI Intern",
            organizationName = "Cairo Data",
            organizationInitial = "C",
            organizationTint = 0xFFE3E6DD,
            location = "هجين",
            kind = OpportunityKind.INTERNSHIP,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2027, Calendar.JANUARY, 25),
            publishedAtEpochMillis = daysAgo(3),
            requiresCv = true
        ),
        Opportunity(
            id = ID_CLOSED_ANALYST,
            title = "Business Analyst",
            organizationName = "Nile Analytics",
            organizationInitial = "N",
            location = "القاهرة",
            kind = OpportunityKind.JOB,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.CLOSED,
            deadlineEpochMillis = date(2026, Calendar.NOVEMBER, 20),
            publishedAtEpochMillis = daysAgo(30),
            requiresCv = true
        ),
        Opportunity(
            id = ID_PYTHON_TRAINING,
            title = "Python لتحليل البيانات",
            organizationName = "أكاديمية",
            organizationInitial = "P",
            organizationTint = 0xFFEDE6D6,
            location = "أونلاين",
            kind = OpportunityKind.INTERNSHIP,
            employmentType = EmploymentType.FLEXIBLE,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2027, Calendar.JANUARY, 20),
            publishedAtEpochMillis = daysAgo(8),
            requiresCv = false
        ),
        Opportunity(
            id = ID_GRADUATE_PROGRAM,
            title = "برنامج إعداد الخريجين",
            organizationName = "معهد مصر العالي",
            organizationInitial = "م",
            location = "المنصورة",
            kind = OpportunityKind.PROGRAM,
            employmentType = EmploymentType.FULL_TIME,
            status = OpportunityStatus.OPEN,
            deadlineEpochMillis = date(2027, Calendar.FEBRUARY, 1),
            publishedAtEpochMillis = daysAgo(10),
            requiresCv = true
        )
    )

    /** تفاصيل الفرصة — الإطار ١١ بيوصف Data Analyst بالكامل. */
    private fun detailFor(opportunity: Opportunity): OpportunityDetail {
        val isDesignCase = opportunity.id == ID_DATA_ANALYST

        return OpportunityDetail(
            opportunity = opportunity,
            eligibility = Eligibility(
                isEligible = opportunity.status == OpportunityStatus.OPEN,
                hasActiveCv = opportunity.requiresCv
            ),
            documents = if (opportunity.requiresCv) {
                listOf(DocumentRequirement(kind = DocumentKind.ACTIVE_CV, isMandatory = true))
            } else {
                emptyList()
            },
            skills = if (isDesignCase) {
                listOf(
                    SkillRequirement(name = "SQL", matched = true),
                    SkillRequirement(name = "Power BI", matched = true),
                    SkillRequirement(name = "Excel", matched = true),
                    SkillRequirement(name = "Python", matched = false)
                )
            } else {
                emptyList()
            },
            description = if (isDesignCase) {
                "تحليل بيانات المبيعات وبناء تقارير Power BI لفريق التسويق، مع متابعة " +
                    "مؤشرات الأداء الشهرية وإعداد ملخص تنفيذي للإدارة."
            } else {
                "فرصة معروضة من ${opportunity.organizationName}، والتفاصيل الكاملة هتظهر " +
                    "لما الباك إند يتوصل."
            }
        )
    }

    private fun date(year: Int, monthIndex: Int, day: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.set(year, monthIndex, day, 23, 59, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun daysAgo(days: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        return calendar.timeInMillis
    }

    companion object {
        const val ID_DATA_ANALYST = "opp-data-analyst"
        const val ID_BI_DEVELOPER = "opp-bi-developer"
        const val ID_BI_INTERN = "opp-bi-intern"
        const val ID_REPORTING_ANALYST = "opp-reporting-analyst"
        const val ID_CLOSED_ANALYST = "opp-closed-analyst"
        const val ID_PYTHON_TRAINING = "opp-python-training"
        const val ID_GRADUATE_PROGRAM = "opp-graduate-program"

        /** كود رفض التحقق لما الفرصة مش موجودة. */
        const val OPPORTUNITY_NOT_FOUND_CODE = "opportunity_not_found"
    }
}
