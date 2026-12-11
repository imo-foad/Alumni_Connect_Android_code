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
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationInteraction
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
        TerminalReport.expectEquals(feature, AppError.RateLimited(30L, "RATE_LIMIT_EXCEEDED"), failureOf(limited))
        TerminalReport.step(feature, "rate limit")
    }

    @Test
    fun interactionsAreRecordedAndStaleSnapshotsKeepTheCache() = runBlocking<Unit> {
        val item = "{\"opportunity_id\":\"$opp1\",\"score\":80,\"band\":\"HIGH\"," +
            "\"availability_status\":null,\"matched_skill_ids\":[],\"missing_skill_ids\":[]," +
            "\"reasons\":[],\"explanation_ar\":\"\",\"opportunity\":{\"id\":\"$opp1\"," +
            "\"type\":\"JOB\",\"title\":\"T\",\"company_name\":\"C\",\"status\":\"OPEN\"}}"
        val transport = ScriptedTransport()
            .respond(200, "{\"source\":\"computed\",\"items\":[$item]}")
            .respond(200, "{\"recorded\":true,\"interaction_type\":\"VIEW\"}")
            .respond(409, "{\"error\":\"STALE_SNAPSHOT\"}")
        val repo = RealRecommendationRepository(gateway(transport))
        val first = TerminalReport.expectSuccess(
            feature,
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        )
        TerminalReport.expectEquals(feature, 1, first.items.size)

        TerminalReport.expectSuccess(feature, repo.recordInteraction(opp1, RecommendationInteraction.VIEW))
        val call = transport.requests[1]
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/record_recommendation_interaction", call.url)
        TerminalReport.expectEquals(feature, "POST", call.method)
        TerminalReport.expectEquals(
            feature,
            "{\"p_opportunity_id\":\"$opp1\",\"p_interaction_type\":\"VIEW\"}",
            call.body.orEmpty()
        )
        TerminalReport.expectEquals(
            feature,
            AppError.NotFound("RECOMMENDATION_NOT_FOUND"),
            failureOf(repo.recordInteraction("not-a-uuid", RecommendationInteraction.VIEW))
        )
        TerminalReport.step(feature, "record an interaction")

        // STALE_SNAPSHOT: الشاشة بتفضل على الكاش القديم بدل ما تفضى.
        val stale = TerminalReport.expectSuccess(
            feature,
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        )
        TerminalReport.expectEquals(feature, listOf(opp1), stale.items.map { it.id })
        TerminalReport.step(feature, "stale snapshot keeps the previous list")
    }
}
