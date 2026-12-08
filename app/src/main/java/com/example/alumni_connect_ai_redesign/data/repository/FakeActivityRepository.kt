package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ActivityAvatarTone
import com.example.alumni_connect_ai_redesign.domain.model.ActivityFeed
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecord
import com.example.alumni_connect_ai_redesign.domain.model.ActivityRecordStatus
import com.example.alumni_connect_ai_redesign.domain.repository.ActivityRepository
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * حالات المستودع:
 * - [DEFAULT]: ستة طلبات زي الإطار ١٤ بالحرف، وتسجيلان، وفرصة محفوظة.
 * - [EMPTY]: التلات قوائم فاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class ActivityScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت لنشاطي — بيانات في الذاكرة.
 *
 * السطور الستة الأولى هي نفس سطور الإطار ١٤ (بما فيها السجلات الموسومة
 * SEED_SAMPLE اللي اللافتة تحت الكارت بتشرحها)، والتسجيلات والمحفوظة
 * بيانات إضافية عشان التبويبين التانيين يبقوا حقيقيين مش فاضيين.
 */
class FakeActivityRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 500L,
    private val scenario: ActivityScenario = ActivityScenario.DEFAULT,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ActivityRepository {

    override suspend fun loadFeed(): AppResult<ActivityFeed> {
        withContext(dispatchers.io) { delay(latencyMillis) }

        if (scenario == ActivityScenario.ERROR) {
            return AppResult.Failure(AppError.NoInternet)
        }
        if (scenario == ActivityScenario.EMPTY) {
            return AppResult.Success(ActivityFeed())
        }
        return AppResult.Success(defaultFeed())
    }

    private fun defaultFeed(): ActivityFeed {
        val today = todayAt(hour = 9, minute = 0)
        val dayMillis = 24L * 60L * 60L * 1000L

        return ActivityFeed(
            applications = listOf(
                ActivityRecord(
                    id = "app-data-analyst",
                    title = "Data Analyst",
                    organizationName = "Nile Analytics",
                    organizationInitial = "N",
                    avatarTone = ActivityAvatarTone.NEUTRAL,
                    sinceEpochMillis = today,
                    status = ActivityRecordStatus.UNDER_REVIEW
                ),
                ActivityRecord(
                    id = "app-bi-developer",
                    title = "Junior BI Developer",
                    organizationName = "Delta Insights",
                    organizationInitial = "D",
                    avatarTone = ActivityAvatarTone.SAND,
                    sinceEpochMillis = today - 3 * dayMillis,
                    status = ActivityRecordStatus.SHORTLISTED
                ),
                ActivityRecord(
                    id = "app-bi-intern",
                    title = "BI Intern",
                    organizationName = "Cairo Data",
                    organizationInitial = "C",
                    avatarTone = ActivityAvatarTone.SAGE,
                    sinceEpochMillis = today - 8 * dayMillis,
                    status = ActivityRecordStatus.INTERVIEW
                ),
                ActivityRecord(
                    id = "app-data-intern",
                    title = "Data Intern",
                    organizationName = "Nile Analytics",
                    organizationInitial = "N",
                    avatarTone = ActivityAvatarTone.NEUTRAL,
                    sinceEpochMillis = yearStart(yearOffset = -2),
                    status = ActivityRecordStatus.ACCEPTED
                ),
                ActivityRecord(
                    id = "app-reporting-analyst",
                    title = "Reporting Analyst",
                    organizationName = "Cairo Data",
                    organizationInitial = "C",
                    avatarTone = ActivityAvatarTone.SAGE,
                    sinceEpochMillis = yearStart(yearOffset = -2),
                    status = ActivityRecordStatus.REJECTED
                ),
                ActivityRecord(
                    id = "app-data-entry",
                    title = "Data Entry Intern",
                    organizationName = "Delta Insights",
                    organizationInitial = "D",
                    avatarTone = ActivityAvatarTone.SAND,
                    sinceEpochMillis = yearStart(yearOffset = -3),
                    status = ActivityRecordStatus.WITHDRAWN
                )
            ),
            registrations = listOf(
                ActivityRecord(
                    id = "reg-power-bi",
                    title = "Power BI Track",
                    organizationName = "Delta Insights",
                    organizationInitial = "D",
                    avatarTone = ActivityAvatarTone.SAND,
                    sinceEpochMillis = today - 2 * dayMillis,
                    status = ActivityRecordStatus.ACCEPTED
                ),
                ActivityRecord(
                    id = "reg-sql",
                    title = "SQL Foundations",
                    organizationName = "Nile Analytics",
                    organizationInitial = "N",
                    avatarTone = ActivityAvatarTone.NEUTRAL,
                    sinceEpochMillis = today - 5 * dayMillis,
                    status = ActivityRecordStatus.UNDER_REVIEW
                )
            ),
            saved = listOf(
                ActivityRecord(
                    id = "saved-graduate-program",
                    title = "Graduate Program 2027",
                    organizationName = "Cairo Data",
                    organizationInitial = "C",
                    avatarTone = ActivityAvatarTone.SAGE,
                    sinceEpochMillis = today - 4 * dayMillis,
                    status = ActivityRecordStatus.UNDER_REVIEW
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

    /** منتصف سنة سابقة — المستند بيكتب السنة لوحدها للسجلات القديمة. */
    private fun yearStart(yearOffset: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now()
        calendar.add(Calendar.YEAR, yearOffset)
        calendar.set(Calendar.MONTH, Calendar.JUNE)
        calendar.set(Calendar.DAY_OF_MONTH, 15)
        calendar.set(Calendar.HOUR_OF_DAY, 12)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
