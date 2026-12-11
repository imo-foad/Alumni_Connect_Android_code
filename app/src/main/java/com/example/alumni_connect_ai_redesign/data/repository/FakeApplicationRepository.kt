package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationDraft
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationEvent
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus
import com.example.alumni_connect_ai_redesign.domain.model.ApplicationTarget
import com.example.alumni_connect_ai_redesign.domain.model.CvDocument
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * حالات المستودع التجريبي:
 * - [DEFAULT]: سيرتان في المكتبة (واحدة نشطة ومتحللة، وواحدة مش متحللة)
 *   مطابقتين للإطار ١٢، والطلب المسجّل بيطابق الإطار ١٣.
 * - [NO_CV]: مكتبة السير فاضية — لتجربة رسالة "ارفع سيرة الأول".
 * - [ERROR]: فشل شبكة في كل العمليات.
 */
/** [SUBMIT_FAILS]: التحميل ينجح والإرسال يفشل. */
enum class ApplicationScenario { DEFAULT, NO_CV, ERROR, SUBMIT_FAILS }

/**
 * تنفيذ مؤقت للتقديم — بيانات في الذاكرة.
 *
 * [requiresCv] بيحاكي مفتاح `requires_cv` على الفرصة: لما يكون `true` السيرة
 * بتتحول من اختيارية لإلزامية، والتحقق هنا بيرفض الإرسال من غيرها.
 *
 * الطلبات المرسلة بتتخزن في [submitted] فبتفضل موجودة طول عمر التطبيق،
 * و[loadApplication] بترجّع طلباً تجريبياً لأي معرّف تاني عشان صف "آخر نشاط"
 * في لوحة الخريج يفتح شاشة ١٣ على طول.
 */
class FakeApplicationRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 500L,
    private val scenario: ApplicationScenario = ApplicationScenario.DEFAULT,
    private val requiresCv: Boolean = false,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ApplicationRepository {

    private val submitted = ConcurrentHashMap<String, Application>()

    override suspend fun loadTarget(opportunityId: String): AppResult<ApplicationTarget> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ApplicationScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        return AppResult.Success(targetFor(opportunityId))
    }

    override suspend fun loadCvLibrary(): AppResult<List<CvDocument>> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ApplicationScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (scenario == ApplicationScenario.NO_CV) {
            return AppResult.Success(emptyList())
        }
        return AppResult.Success(cvLibrary())
    }

    override suspend fun submit(draft: ApplicationDraft): AppResult<Application> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ApplicationScenario.ERROR || scenario == ApplicationScenario.SUBMIT_FAILS) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (requiresCv && draft.cvDocumentId == null) {
            return AppResult.Failure(AppError.Validation(code = CV_REQUIRED_CODE))
        }

        val target = targetFor(draft.opportunityId)
        val attached = cvLibrary().firstOrNull { it.id == draft.cvDocumentId }
        val sentAt = now()

        val application = Application(
            id = "app-${target.opportunityId}",
            target = target,
            status = ApplicationStatus.SUBMITTED,
            submittedAtEpochMillis = sentAt,
            attachedCv = attached,
            events = listOf(ApplicationEvent(status = ApplicationStatus.SUBMITTED, atEpochMillis = sentAt))
        )
        submitted[application.id] = application
        return AppResult.Success(application)
    }

    override suspend fun loadApplication(applicationId: String): AppResult<Application> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ApplicationScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        return AppResult.Success(submitted[applicationId] ?: demoApplication(applicationId))
    }

    override suspend fun withdraw(applicationId: String): AppResult<Application> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ApplicationScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        val current = submitted[applicationId] ?: demoApplication(applicationId)
        val withdrawn = current.copy(
            status = ApplicationStatus.WITHDRAWN,
            events = current.events + ApplicationEvent(
                status = ApplicationStatus.WITHDRAWN,
                atEpochMillis = now()
            )
        )
        submitted[applicationId] = withdrawn
        return AppResult.Success(withdrawn)
    }

    private fun targetFor(opportunityId: String): ApplicationTarget = ApplicationTarget(
        opportunityId = opportunityId,
        title = "Data Analyst",
        organizationName = "Nile Analytics",
        kind = OpportunityKind.JOB,
        referenceCode = "#A-2041",
        requiresCv = requiresCv
    )

    /** سيرتان مطابقتان للإطار ١٢: واحدة نشطة ومتحللة، وواحدة مش متحللة. */
    private fun cvLibrary(): List<CvDocument> = listOf(
        CvDocument(
            id = CV_ACTIVE,
            fileName = "CV_Sara_2026.pdf",
            uploadedAtEpochMillis = date(month = Calendar.NOVEMBER, day = 20),
            sizeKb = 214,
            isActive = true,
            isParsed = true
        ),
        CvDocument(
            id = CV_DRAFT,
            fileName = "CV_Sara_Data.docx",
            uploadedAtEpochMillis = date(month = Calendar.NOVEMBER, day = 12),
            sizeKb = 96,
            isActive = false,
            isParsed = false
        )
    )

    /** طلب تجريبي مطابق للإطار ١٣: قُدّم اليوم ٤:١٥ م وقيد المراجعة. */
    private fun demoApplication(applicationId: String): Application {
        val sentAt = todayAt(hour = 16, minute = 15)
        return Application(
            id = applicationId,
            target = targetFor(opportunityId = applicationId.removePrefix("app-")),
            status = ApplicationStatus.UNDER_REVIEW,
            submittedAtEpochMillis = sentAt,
            attachedCv = cvLibrary().first(),
            events = listOf(
                ApplicationEvent(status = ApplicationStatus.SUBMITTED, atEpochMillis = sentAt),
                ApplicationEvent(
                    status = ApplicationStatus.UNDER_REVIEW,
                    atEpochMillis = sentAt + 2 * 60 * 60 * 1000L + 25 * 60 * 1000L
                )
            )
        )
    }

    private fun todayAt(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun date(month: Int, day: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now()
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, day)
        calendar.set(Calendar.HOUR_OF_DAY, 12)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    companion object {
        const val CV_ACTIVE = "cv-sara-2026"
        const val CV_DRAFT = "cv-sara-data"

        /** كود رفض الإرسال لما السيرة إلزامية ومفيش سيرة مختارة. */
        const val CV_REQUIRED_CODE = "cv_required"
    }
}
