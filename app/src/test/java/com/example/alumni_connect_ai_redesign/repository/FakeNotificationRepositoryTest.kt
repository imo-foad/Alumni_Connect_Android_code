package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.data.repository.FakeNotificationRepository
import com.example.alumni_connect_ai_redesign.data.repository.NotificationScenario
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.failed
import com.example.alumni_connect_ai_redesign.testkit.ok
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الإشعارات — القراءة والتحديد، والترقيم. */
class FakeNotificationRepositoryTest {

    private val feature = "Notifications"

    @Test
    fun defaultScenarioCoversPagingAndReads() = runBlocking<Unit> {
        val repo = FakeNotificationRepository(TestDispatchers, latencyMillis = 0L)
        val page = ok(feature, "loadNotifications(page 1)") { repo.loadNotifications(PageRequest.First) }
        TerminalReport.expectTrue(feature, page.items.isNotEmpty(), "default must carry notifications")

        val first = page.items.first()
        val marked = ok(feature, "markRead(${first.id})") { repo.markRead(first.id) }
        TerminalReport.expectTrue(feature, marked.isRead, "markRead must return the notification as read")

        val all = ok(feature, "markAllRead") { repo.markAllRead() }
        TerminalReport.expectTrue(feature, all.all { it.isRead }, "markAllRead must leave every item read")

        page.nextCursor?.let { cursor ->
            ok(feature, "loadNotifications(cursor = $cursor)") {
                repo.loadNotifications(PageRequest(cursor = cursor, limit = PageRequest.DEFAULT_LIMIT))
            }
            Unit
        }
    }

    @Test
    fun emptyScenarioReturnsEmptyPage() = runBlocking<Unit> {
        val repo = FakeNotificationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = NotificationScenario.EMPTY
        )
        val page = ok(feature, "loadNotifications under EMPTY") { repo.loadNotifications(PageRequest.First) }
        TerminalReport.expectTrue(feature, page.items.isEmpty(), "EMPTY must return no items")
        TerminalReport.expectTrue(feature, !page.hasMore, "EMPTY must not claim more pages")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {
        val repo = FakeNotificationRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = NotificationScenario.ERROR
        )
        failed(feature, "loadNotifications under ERROR") { repo.loadNotifications(PageRequest.First) }
        failed(feature, "markRead under ERROR") { repo.markRead("notif-1") }
        failed(feature, "markAllRead under ERROR") { repo.markAllRead() }
    }
}
