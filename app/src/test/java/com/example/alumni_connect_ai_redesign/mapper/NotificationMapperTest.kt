package com.example.alumni_connect_ai_redesign.mapper

import com.example.alumni_connect_ai_redesign.data.mapper.NotificationMapper
import com.example.alumni_connect_ai_redesign.data.remote.Iso8601
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationDto
import com.example.alumni_connect_ai_redesign.data.remote.dto.NotificationPageDto
import com.example.alumni_connect_ai_redesign.domain.model.NotificationKind
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.expectParse
import org.junit.Test

/** تحويل الإشعارات: كل نوع معروف ليه قيمة، وأي نوع تاني Parse. */
class NotificationMapperTest {

    private val feature = "NotificationMapper"

    @Test
    fun everyKindMaps() {
        mapOf(
            "application_status" to NotificationKind.APPLICATION_STATUS,
            "waitlist_promotion" to NotificationKind.WAITLIST_PROMOTION,
            "recommendation" to NotificationKind.RECOMMENDATION,
            "cv_analysis" to NotificationKind.CV_ANALYSIS,
            "post_comment" to NotificationKind.POST_COMMENT
        ).forEach { (code, kind) ->
            val notification = NotificationMapper.toDomain(dto(kind = code))
            TerminalReport.expectEquals("$feature/$code", kind, notification.kind)
            TerminalReport.step(feature, "kind = $code")
        }
    }

    @Test
    fun unknownKindFailsToParse() {
        expectParse(feature, "unknown kind") { NotificationMapper.toDomain(dto(kind = "promo")) }
    }

    @Test
    fun pageKeepsReadFlagAndPaging() {
        val page = NotificationMapper.toDomain(
            NotificationPageDto(
                items = listOf(dto(read = true), dto(read = false, id = "notif-2")),
                has_more = true,
                next_cursor = "cursor-2"
            )
        )
        TerminalReport.expectEquals(feature, 2, page.items.size)
        TerminalReport.expectTrue(feature, page.items.first().isRead, "read = true must map")
        TerminalReport.expectTrue(feature, !page.items.last().isRead, "read = false must map")
        TerminalReport.expectTrue(feature, page.hasMore, "has_more must map")
        TerminalReport.step(feature, "NotificationPageDto -> Page")
    }

    private fun dto(kind: String = "application_status", read: Boolean = false, id: String = "notif-1") =
        NotificationDto(
            id = id,
            kind = kind,
            title = "تحديث",
            body = "تم تحديث الطلب",
            created_at = Iso8601.format(1_767_600_000_000L),
            read = read
        )
}
