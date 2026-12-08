package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ActivityEntry
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.ProfileCompletion
import com.example.alumni_connect_ai_redesign.domain.model.Recommendation
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind
import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * الحالات اللي الشاشة بتترسم بيها في التصميم، عشان تتجرّب من غير باك إند.
 *
 * - [DEFAULT]: نفس أرقام الإطار ٠٧ (٨٥٪، ناقص عنصران، توصيتان، آخر نشاط).
 * - [NEW_PROFILE]: حساب جديد — ٢٥٪ وأربع عناصر ناقصة ولا يوجد نشاط.
 * - [EMPTY]: ملف مكتمل ١٠٠٪ من غير توصيات ولا نشاط (شكل الشاشة الفاضية).
 * - [ERROR]: فشل شبكة، عشان حالة الخطأ وزر "إعادة المحاولة" تتشاف.
 */
enum class HomeScenario { DEFAULT, NEW_PROFILE, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للوحة الخريج — بيانات في الذاكرة بتطابق الإطار ٠٧.
 *
 * القيم كلها من المستند: الاسم "سارة"، الهوية "خريج · نظم المعلومات"،
 * الاكتمال ٨٥/١٠٠ وناقص "مشروع · شهادة"، توصيتان بدرجتي ٨٨ و٨١، وآخر نشاط
 * "Data Analyst — Nile Analytics" الساعة ٤:١٥ م قيد المراجعة.
 *
 * [scenario] بيتغيّر من `AppContainer` بسطر واحد لتجربة الحالات التانية،
 * و[latencyMillis] بيحاكي زمن الشبكة عشان حالة التحميل تتشاف فعلاً.
 */
class FakeHomeRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 700L,
    private val scenario: HomeScenario = HomeScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() }
) : HomeRepository {

    override suspend fun loadHome(): AppResult<HomeSnapshot> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == HomeScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }

        return AppResult.Success(
            HomeSnapshot(
                displayName = "سارة",
                avatarInitial = "س",
                identityKind = IdentityKind.GRADUATE,
                program = "نظم المعلومات",
                completion = completionFor(scenario),
                recommendations = recommendationsFor(scenario),
                latestActivity = activityFor(scenario)
            )
        )
    }

    private fun completionFor(scenario: HomeScenario): ProfileCompletion = when (scenario) {
        HomeScenario.DEFAULT -> ProfileCompletion(
            percent = 85,
            missingItems = listOf(CompletionItem.PROJECT, CompletionItem.CERTIFICATE)
        )

        HomeScenario.NEW_PROFILE -> ProfileCompletion(
            percent = 25,
            missingItems = listOf(
                CompletionItem.PROJECT,
                CompletionItem.CERTIFICATE,
                CompletionItem.SKILL,
                CompletionItem.PHOTO
            )
        )

        else -> ProfileCompletion(percent = 100, missingItems = emptyList())
    }

    private fun recommendationsFor(scenario: HomeScenario): List<Recommendation> =
        when (scenario) {
            HomeScenario.DEFAULT -> listOf(
                Recommendation(
                    id = "rec-data-analyst",
                    title = "Data Analyst",
                    source = "Nile Analytics",
                    kind = RecommendationKind.JOB,
                    score = 88,
                    avatarInitial = "N"
                ),
                Recommendation(
                    id = "rec-python",
                    title = "Python لتحليل البيانات",
                    source = "أكاديمية",
                    kind = RecommendationKind.TRAINING_PROGRAM,
                    score = 81,
                    avatarInitial = "P",
                    avatarTint = 0xFFEDE6D6
                )
            )

            HomeScenario.NEW_PROFILE -> listOf(
                Recommendation(
                    id = "rec-python",
                    title = "Python لتحليل البيانات",
                    source = "أكاديمية",
                    kind = RecommendationKind.TRAINING_PROGRAM,
                    score = 74,
                    avatarInitial = "P",
                    avatarTint = 0xFFEDE6D6
                )
            )

            else -> emptyList()
        }

    private fun activityFor(scenario: HomeScenario): ActivityEntry? =
        if (scenario == HomeScenario.DEFAULT) {
            ActivityEntry(
                id = "app-data-analyst",
                title = "Data Analyst — Nile Analytics",
                submittedAtEpochMillis = todayAt(hour = 16, minute = 15),
                status = ActivityStatus.UNDER_REVIEW
            )
        } else {
            null
        }

    /** النهارده الساعة كذا — عشان "قُدّم اليوم · 4:15 م" تفضل صح أي يوم. */
    private fun todayAt(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now()
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
