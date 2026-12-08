#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round35a + 35b — إشارات تفاعل التوصيات (الخوارزمية تتعلم) + «مش مهتم».

المشكلة اللي الروند ده بيحلها: السيرفر عنده محرك ترتيب حقيقي (`recommend` +
`get_recommendation_candidates` + أوزان التفاعل في 0014)، بس الأندرويد عمره ما
بعت `record_recommendation_interaction`. يعني VIEW و DISMISS و NOT_INTERESTED
ولا مرة وصلوا، و`interaction_signals` فضلت فاضية، والترتيب مش بيتعلم حاجة.
كمان `STALE_SNAPSHOT` (409) مكانش بيتعامل معاه، فكانت الشاشة بتفضى بدل ما
تفضل على الكاش القديم زي ما العقد بيقول.

اللي بيتعمل:
1) `RecommendationInteraction` في الدومين + `recordInteraction` في العقد.
2) تنفيذ حقيقي على `rpc/record_recommendation_interaction`، وتنفيذ وهمي بيسجل
   في ليستة الاختبارات بيقراها.
3) الـ ViewModel بيسجل VIEW لما المستخدم يفتح كارت، والشاشة بتنقّل بعده.
4) `STALE_SNAPSHOT` بيرجع الكاش المعروض بدل ما يرجّع فشل.
5) 3 اختبارات جديدة.

round35b (في نفس السكربت):
6) دوس مطوّل على كارت التوصية بيفتح حوار تأكيد "مش مهتم".
7) التأكيد بيسجّل NOT_INTERESTED (وزن ‎-2.0) وبيشيل الكارت من القايمة فورًا، ولو
   التسجيل فشل الكارت بيرجع مكانه وقناة أحداث بتقول للمستخدم إن الحفظ مش تم.
8) المشيل بيفضل مشيل حتى لو المستخدم بدّل الفلتر (السيرفر كمان بيستثنيه).
9) سطر تلميح صغير تحت تلميح درجة التوافق بيقول إن الدوس المطوّل بيشيل الكارت.

الحوار نفسه مش مرسوم في الإطارات (زي حوارات الأدمن) — الإضافة الوحيدة على
التصميم هي سطر التلميح. تشغيل تاني = مفيش تغيير.
"""

import sys
from pathlib import Path

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"
PKG = "com.example.alumni_connect_ai_redesign"

MODEL = Path(MAIN + "/domain/model/Recommendation.kt")
IFACE = Path(MAIN + "/domain/repository/RecommendationRepository.kt")
FAKE = Path(MAIN + "/data/repository/FakeRecommendationRepository.kt")
REAL = Path(MAIN + "/data/repository/RealRecommendationRepository.kt")
VM = Path(MAIN + "/feature/recommendations/presentation/RecommendationsViewModel.kt")
NAV = Path(MAIN + "/feature/recommendations/navigation/RecommendationsNavigation.kt")
T_REAL = Path(TEST + "/repository/RealNotificationInsightRecommendationTest.kt")
T_FAKE = Path(TEST + "/repository/FakeRecommendationRepositoryTest.kt")
T_VM = Path(TEST + "/viewmodel/RecommendationsViewModelTest.kt")

FILTER_IMPORT = "import " + PKG + ".domain.model.RecommendationFilter"
INTERACTION_IMPORT = "import " + PKG + ".domain.model.RecommendationInteraction"

ENUM_BLOCK = """
/**
 * إشارة تفاعل على توصية، بتتبعت للسيرفر عشان ترتيب التوصيات يتعلّم.
 *
 * الأوزان في 0014 (`get_recommendation_candidates`) على آخر ٩٠ يوم لكل مجال:
 * IMPRESSION ‎+0.05، VIEW ‎+0.2، DISMISS ‎-1.2، NOT_INTERESTED ‎-2.0.
 * SAVE و APPLY و REGISTER مش هنا — السيرفر بيسجّلهم لوحده من triggers على
 * `saved_opportunities` و`applications` و`event_registrations`.
 */
enum class RecommendationInteraction { IMPRESSION, VIEW, DISMISS, NOT_INTERESTED }
"""

IFACE_OLD = """    ): AppResult<Page<RecommendedOpportunity>>
}"""

IFACE_NEW = """    ): AppResult<Page<RecommendedOpportunity>>

    /**
     * تسجيل إشارة تفاعل (فتح، إخفاء، مش مهتم) — دي اللي بتخلي الترتيب يتعلّم.
     * الفشل هنا مش بيمنع المستخدم من حاجة، فاللي بيستدعيها بيتجاهل النتيجة.
     */
    suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit>
}"""

FAKE_OLD = "    private fun matches(dto: RecommendedOpportunityDto, filter: RecommendationFilter): Boolean ="

FAKE_NEW = """    /** الإشارات اللي المستودع سجّلها — الاختبارات بتقراها. */
    val interactions: MutableList<Pair<String, RecommendationInteraction>> = mutableListOf()

    override suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == RecommendationScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        // نفس قاعدة السيرفر: توصية مش موجودة = 404.
        if (items().none { it.id == opportunityId }) {
            throw TransportFailure(TransportError.NotFound())
        }
        interactions += opportunityId to interaction
    }

    private fun matches(dto: RecommendedOpportunityDto, filter: RecommendationFilter): Boolean ="""

REAL_OLD_LOAD = """        val cached = loaded
        val all = if (page.cursor != null && cached != null) {
            cached
        } else {
            fetch().getOrReturn { return it }.also { loaded = it }
        }
        return AppResult.Success(OffsetPaging.slice(all.filter { matches(it, filter) }, page))"""

REAL_NEW_LOAD = """        val cached = loaded
        val all = if (page.cursor != null && cached != null) {
            cached
        } else {
            when (val fresh = fetch()) {
                is AppResult.Success -> fresh.value.also { loaded = it }
                is AppResult.Failure -> {
                    // §9: STALE_SNAPSHOT = الملف اتغيّر أثناء الحساب والكاش القديم سليم،
                    // فبنفضل نعرض اللي كان معروض بدل ما نفضّي الشاشة.
                    if (!isStaleSnapshot(fresh.error) || cached == null) {
                        return AppResult.Failure(fresh.error)
                    }
                    cached
                }
            }
        }
        return AppResult.Success(OffsetPaging.slice(all.filter { matches(it, filter) }, page))"""

REAL_OLD_TAIL = """            RecommendationFilter.PROGRAMS -> item.kind == RecommendationKind.TRAINING_PROGRAM
        }
}"""

REAL_NEW_TAIL = """            RecommendationFilter.PROGRAMS -> item.kind == RecommendationKind.TRAINING_PROGRAM
        }

    /**
     * إشارة تفاعل على توصية — اللي بيخلي أوزان 0014 تتحرك فعلاً.
     * اللي بيستدعيها (الـ ViewModel) بيتجاهل الفشل: فتح الفرصة أهم من التسجيل.
     */
    override suspend fun recordInteraction(
        opportunityId: String,
        interaction: RecommendationInteraction
    ): AppResult<Unit> {
        if (!AppRows.isUuid(opportunityId)) {
            return AppResult.Failure(AppError.NotFound(NOT_RECOMMENDED_CODE))
        }
        val body = linkedMapOf<String, Any?>(
            "p_opportunity_id" to opportunityId,
            "p_interaction_type" to interaction.name
        )
        return when (val result = gateway.rpcRow(INTERACTION_RPC, body)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(Unit)
        }
    }

    /** 409 STALE_SNAPSHOT: الملف اتغيّر أثناء الحساب، والسيرفر سايب الكاش زي ما هو. */
    private fun isStaleSnapshot(error: AppError): Boolean = when (error) {
        is AppError.Conflict -> error.code == STALE_SNAPSHOT_CODE
        is AppError.Validation -> error.code == STALE_SNAPSHOT_CODE
        else -> false
    }

    private companion object {
        const val INTERACTION_RPC = "record_recommendation_interaction"
        const val STALE_SNAPSHOT_CODE = "STALE_SNAPSHOT"
        const val NOT_RECOMMENDED_CODE = "RECOMMENDATION_NOT_FOUND"
    }
}"""

VM_OLD = "    fun onFilterSelected(filter: RecommendationFilter) {"

VM_NEW = """    /**
     * المستخدم فتح كارت توصية: بنسجّل VIEW (وزن +0.2 لكل مجال) وبعدها الشاشة
     * بتنقّل. الفشل مش بيوقف الفتح، فمفيش حالة خطأ هنا.
     */
    fun onRecommendationOpened(item: RecommendedOpportunity) {
        viewModelScope.launch {
            recommendationRepository.recordInteraction(item.id, RecommendationInteraction.VIEW)
        }
    }

    fun onFilterSelected(filter: RecommendationFilter) {"""

NAV_OLD = """            onOpenRecommendation = { item ->
                if (item.isProgram) {"""

NAV_NEW = """            onOpenRecommendation = { item ->
                // إشارة الترتيب: بنسجّل الفتح قبل التنقّل، والفشل مش بيمنعه.
                viewModel.onRecommendationOpened(item)
                if (item.isProgram) {"""

T_REAL_ANCHOR = """        TerminalReport.expectEquals(feature, AppError.RateLimited(30L), failureOf(limited))
        TerminalReport.step(feature, "rate limit")
    }
}"""

# سلسلة Kotlin عادية بـ escapes بدل \"\"\" عشان تتنقل جوه سكربت بايثون.
T_REAL_NEW = '''        TerminalReport.expectEquals(feature, AppError.RateLimited(30L), failureOf(limited))
        TerminalReport.step(feature, "rate limit")
    }

    @Test
    fun interactionsAreRecordedAndStaleSnapshotsKeepTheCache() = runBlocking<Unit> {
        val item = "{\\"opportunity_id\\":\\"$opp1\\",\\"score\\":80,\\"band\\":\\"HIGH\\"," +
            "\\"availability_status\\":null,\\"matched_skill_ids\\":[],\\"missing_skill_ids\\":[]," +
            "\\"reasons\\":[],\\"explanation_ar\\":\\"\\",\\"opportunity\\":{\\"id\\":\\"$opp1\\"," +
            "\\"type\\":\\"JOB\\",\\"title\\":\\"T\\",\\"company_name\\":\\"C\\",\\"status\\":\\"OPEN\\"}}"
        val transport = ScriptedTransport()
            .respond(200, "{\\"source\\":\\"computed\\",\\"items\\":[$item]}")
            .respond(200, "{\\"recorded\\":true,\\"interaction_type\\":\\"VIEW\\"}")
            .respond(409, "{\\"error\\":\\"STALE_SNAPSHOT\\"}")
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
            "{\\"p_opportunity_id\\":\\"$opp1\\",\\"p_interaction_type\\":\\"VIEW\\"}",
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
}'''

T_FAKE_ANCHOR = """    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {"""

T_FAKE_NEW = """    @Test
    fun recordInteractionKeepsSignalsAndRejectsUnknownPicks() = runBlocking<Unit> {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val page = ok(feature, "loadRecommendations") {
            repo.loadRecommendations(RecommendationFilter.ALL, PageRequest.First)
        }
        val id = page.items.first().id
        ok(feature, "recordInteraction(VIEW)") { repo.recordInteraction(id, RecommendationInteraction.VIEW) }
        ok(feature, "recordInteraction(DISMISS)") { repo.recordInteraction(id, RecommendationInteraction.DISMISS) }
        TerminalReport.expectEquals(
            feature,
            listOf(id to RecommendationInteraction.VIEW, id to RecommendationInteraction.DISMISS),
            repo.interactions
        )
        failed(feature, "recordInteraction(unknown pick)") {
            repo.recordInteraction("not-a-pick", RecommendationInteraction.VIEW)
        }
        TerminalReport.expectEquals(feature, 2, repo.interactions.size)
        TerminalReport.step(feature, "signals are kept, unknown picks rejected")
    }

    @Test
    fun errorScenarioReturnsFailure() = runBlocking<Unit> {"""

T_VM_ANCHOR = """    @Test
    fun explanationOpensOneCardAtATimeAndFilterClosesIt() = runTest(dispatcher) {"""

T_VM_NEW = """    @Test
    fun openingAPickRecordsAViewSignal() = runTest(dispatcher) {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()
        val first = vm.state.value.items.first()

        vm.onRecommendationOpened(first)
        advanceUntilIdle()

        TerminalReport.expectEquals(
            feature,
            listOf(first.id to RecommendationInteraction.VIEW),
            repo.interactions
        )
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "recording must not touch the screen state")
        TerminalReport.step(feature, "onRecommendationOpened -> VIEW")
    }

    @Test
    fun explanationOpensOneCardAtATimeAndFilterClosesIt() = runTest(dispatcher) {"""


def add_import(text: str) -> str:
    if INTERACTION_IMPORT in text:
        return text
    if FILTER_IMPORT not in text:
        return text
    return text.replace(FILTER_IMPORT, FILTER_IMPORT + "\n" + INTERACTION_IMPORT, 1)


# (الملف، القديم، الجديد، العلامة، الوصف)
PATCHES = [
    (MODEL, None, ENUM_BLOCK, "enum class RecommendationInteraction", "domain: RecommendationInteraction"),
    (IFACE, IFACE_OLD, IFACE_NEW, "suspend fun recordInteraction(", "عقد: recordInteraction"),
    (FAKE, FAKE_OLD, FAKE_NEW, "val interactions: MutableList", "وهمي: بيسجّل الإشارات"),
    (REAL, REAL_OLD_LOAD, REAL_NEW_LOAD, "isStaleSnapshot(fresh.error)", "حقيقي: STALE_SNAPSHOT بيرجع الكاش"),
    (REAL, REAL_OLD_TAIL, REAL_NEW_TAIL, "const val INTERACTION_RPC", "حقيقي: RPC الإشارات"),
    (VM, VM_OLD, VM_NEW, "fun onRecommendationOpened(", "ViewModel: VIEW عند الفتح"),
    (NAV, NAV_OLD, NAV_NEW, "viewModel.onRecommendationOpened(item)", "التنقّل: بيسجّل قبل ما يفتح"),
    (T_REAL, T_REAL_ANCHOR, T_REAL_NEW, "interactionsAreRecordedAndStaleSnapshotsKeepTheCache", "اختبار المستودع الحقيقي"),
    (T_FAKE, T_FAKE_ANCHOR, T_FAKE_NEW, "recordInteractionKeepsSignalsAndRejectsUnknownPicks", "اختبار المستودع الوهمي"),
    (T_VM, T_VM_ANCHOR, T_VM_NEW, "openingAPickRecordsAViewSignal", "اختبار الـ ViewModel"),
]

IMPORT_TARGETS = [IFACE, FAKE, REAL, VM, T_REAL, T_FAKE, T_VM]


# ==================== round 35b — "مش مهتم" (دوس مطوّل) ====================

RES = Path("app/src/main/res/values/strings.xml")
RES_AR = Path("app/src/main/res/values-ar/strings.xml")
COMP = Path(MAIN + "/feature/recommendations/presentation/RecommendationComponents.kt")
SCREEN = Path(MAIN + "/feature/recommendations/presentation/RecommendationsScreen.kt")

STATE_OLD = '''    /** الكارت اللي قسم "ليه الترشيح ده؟" مفتوح عنده (واحد بس). */
    val expandedId: String? = null
) {'''

STATE_NEW = '''    /** الكارت اللي قسم "ليه الترشيح ده؟" مفتوح عنده (واحد بس). */
    val expandedId: String? = null,
    /** الكارت اللي المستخدم دوس عليه مطوّل وبيسأل نشيله ولا لأ. */
    val pendingDismiss: RecommendedOpportunity? = null
) {'''

EVENTS_OLD = '''    private val mutableState = MutableStateFlow(RecommendationsUiState())
    val state: StateFlow<RecommendationsUiState> = mutableState.asStateFlow()'''

EVENTS_NEW = '''    private val mutableState = MutableStateFlow(RecommendationsUiState())
    val state: StateFlow<RecommendationsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<RecommendationsEvent>(Channel.BUFFERED)
    val events: Flow<RecommendationsEvent> = eventChannel.receiveAsFlow()

    /**
     * اللي المستخدم قال عليه "مش مهتم". السيرفر بيقلل ظهوره بنفسه (وزن ‎-2.0)،
     * بس الكاش المحلي بيرجّعه مع تبديل الفلتر، فبنستثنيه هنا كمان.
     */
    private val dismissedIds = mutableSetOf<String>()'''

DECL_OLD = '''/**
 * حالة شاشة التوصيات (١٩).'''

DECL_NEW = '''/** تنبيه لمرة واحدة بعد "مش مهتم" — الشاشة بتعرضه Toast ومش بتخزنه. */
enum class RecommendationNotice { REMOVED, FAILED }

/** أحداث شاشة التوصيات اللي بتتعرض مرة واحدة. */
sealed interface RecommendationsEvent {
    data class Notice(val notice: RecommendationNotice) : RecommendationsEvent
}

/**
 * حالة شاشة التوصيات (١٩).'''

LOAD_OLD = "                        items = result.value.items,"

LOAD_NEW = "                        items = result.value.items.filterNot { pick -> pick.id in dismissedIds },"

FUNCS_OLD = "    fun onFilterSelected(filter: RecommendationFilter) {"

FUNCS_NEW = '''    /** دوس مطوّل على كارت: بنسأل الأول قبل ما نشيله. */
    fun onRecommendationLongPressed(item: RecommendedOpportunity) {
        mutableState.update { it.copy(pendingDismiss = item) }
    }

    fun onDismissCancelled() {
        mutableState.update { it.copy(pendingDismiss = null) }
    }

    /**
     * "مش مهتم" مؤكّد: الكارت بيختفي فورًا وإشارة NOT_INTERESTED (وزن ‎-2.0)
     * بتتبعت. لو التسجيل فشل، الكارت بيرجع مكانه وقناة الأحداث بتقول للمستخدم
     * إن الحفظ مش تم — القايمة مش بتكدب عليه.
     */
    fun onNotInterestedConfirmed() {
        val item = mutableState.value.pendingDismiss ?: return
        val index = mutableState.value.items.indexOfFirst { pick -> pick.id == item.id }

        mutableState.update {
            it.copy(
                pendingDismiss = null,
                items = it.items.filterNot { pick -> pick.id == item.id }
            )
        }

        viewModelScope.launch {
            val result = recommendationRepository.recordInteraction(
                item.id,
                RecommendationInteraction.NOT_INTERESTED
            )
            if (result is AppResult.Success) {
                dismissedIds += item.id
                eventChannel.send(RecommendationsEvent.Notice(RecommendationNotice.REMOVED))
            } else {
                mutableState.update { current ->
                    if (current.items.any { pick -> pick.id == item.id }) {
                        current
                    } else {
                        current.copy(
                            items = current.items.toMutableList().apply {
                                add(index.coerceIn(0, size), item)
                            }
                        )
                    }
                }
                eventChannel.send(RecommendationsEvent.Notice(RecommendationNotice.FAILED))
            }
        }
    }

    fun onFilterSelected(filter: RecommendationFilter) {'''

CARD_SIG_OLD = '''internal fun RecommendationCard(
    item: RecommendedOpportunity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {'''

CARD_SIG_NEW = '''@OptIn(ExperimentalFoundationApi::class)
internal fun RecommendationCard(
    item: RecommendedOpportunity,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {'''

CARD_CLICK_OLD = "            .clickable(role = Role.Button, onClick = onClick)"

CARD_CLICK_NEW = '''            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )'''

DIALOG_NEW = '''
/**
 * حوار تأكيد "مش مهتم" — نفس شكل حوارات الحذف في باقي الشاشات، ومش مرسوم في
 * الإطارات (زي حوارات الأدمن). الإجراء مش مدمّر: الفرصة نفسها مش بتتحذف.
 */
@Composable
internal fun RecommendationDismissDialog(
    title: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(R.string.rec_dismiss_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.ink
            )
        },
        text = {
            Column {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = appString(R.string.rec_dismiss_body),
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = palette.inkSecondary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = appString(R.string.rec_dismiss_confirm),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = appString(R.string.co_cancel),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.inkTertiary
                )
            }
        }
    )
}
'''

ROUTE_OLD = '''    val state by viewModel.state.collectAsStateWithLifecycle()

    RecommendationsScreen(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::retry,
        onOpenRecommendation = onOpenRecommendation,
        onToggleExplanation = viewModel::onToggleExplanation,
        onSelectTab = onSelectTab
    )'''

ROUTE_NEW = '''    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // تنبيه "مش مهتم" بيعدّي مرة واحدة، ومش بيتخزن في الحالة.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is RecommendationsEvent.Notice -> {
                    val messageRes = when (event.notice) {
                        RecommendationNotice.REMOVED -> R.string.rec_dismiss_notice_removed
                        RecommendationNotice.FAILED -> R.string.rec_dismiss_notice_failed
                    }
                    Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    RecommendationsScreen(
        state = state,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::retry,
        onOpenRecommendation = onOpenRecommendation,
        onToggleExplanation = viewModel::onToggleExplanation,
        onLongPress = viewModel::onRecommendationLongPressed,
        onDismissCancelled = viewModel::onDismissCancelled,
        onNotInterestedConfirmed = viewModel::onNotInterestedConfirmed,
        onSelectTab = onSelectTab
    )'''

SCR_SIG_OLD = '''fun RecommendationsScreen(
    state: RecommendationsUiState,
    onFilterSelected: (RecommendationFilter) -> Unit,
    onRetry: () -> Unit,
    onOpenRecommendation: (RecommendedOpportunity) -> Unit,
    onToggleExplanation: (String) -> Unit,
    onSelectTab: (AppTab) -> Unit
) {'''

SCR_SIG_NEW = '''fun RecommendationsScreen(
    state: RecommendationsUiState,
    onFilterSelected: (RecommendationFilter) -> Unit,
    onRetry: () -> Unit,
    onOpenRecommendation: (RecommendedOpportunity) -> Unit,
    onToggleExplanation: (String) -> Unit,
    onLongPress: (RecommendedOpportunity) -> Unit,
    onDismissCancelled: () -> Unit,
    onNotInterestedConfirmed: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {'''

CARD_CALL_OLD = '''                        RecommendationCard(
                            item = item,
                            onClick = { onOpenRecommendation(item) }
                        )'''

CARD_CALL_NEW = '''                        RecommendationCard(
                            item = item,
                            onClick = { onOpenRecommendation(item) },
                            onLongClick = { onLongPress(item) }
                        )'''

HINT_OLD = '''                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
                )'''

HINT_NEW = '''                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 10.dp, bottom = 3.dp)
                )

                Text(
                    text = appString(R.string.recommendations_longpress_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 16.8.sp
                    ),
                    color = palette.inkQuaternary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )'''

TABBAR_OLD = "        AppTabBar(active = AppTab.RECOMMENDATIONS, onTabSelected = onSelectTab)"

TABBAR_NEW = '''        val pending = state.pendingDismiss
        if (pending != null) {
            RecommendationDismissDialog(
                title = pending.title,
                onConfirm = onNotInterestedConfirmed,
                onDismiss = onDismissCancelled
            )
        }

        AppTabBar(active = AppTab.RECOMMENDATIONS, onTabSelected = onSelectTab)'''

T_DISMISS_ANCHOR = '''    @Test
    fun explanationOpensOneCardAtATimeAndFilterClosesIt() = runTest(dispatcher) {'''

T_DISMISS_NEW = '''    @Test
    fun notInterestedHidesThePickAndRecordsTheSignal() = runTest(dispatcher) {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()

        val notices = mutableListOf<RecommendationNotice>()
        backgroundScope.launch {
            vm.events.collect { event ->
                if (event is RecommendationsEvent.Notice) notices += event.notice
            }
        }
        advanceUntilIdle()

        val first = vm.state.value.items.first()
        vm.onRecommendationLongPressed(first)
        TerminalReport.expectEquals(feature, first.id, vm.state.value.pendingDismiss?.id)

        vm.onDismissCancelled()
        TerminalReport.expectEquals(feature, null, vm.state.value.pendingDismiss)
        TerminalReport.expectTrue(feature, repo.interactions.isEmpty(), "cancel must not record anything")

        vm.onRecommendationLongPressed(first)
        vm.onNotInterestedConfirmed()
        advanceUntilIdle()

        TerminalReport.expectEquals(
            feature,
            listOf(first.id to RecommendationInteraction.NOT_INTERESTED),
            repo.interactions
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.none { it.id == first.id },
            "the dismissed pick must leave the list"
        )
        TerminalReport.expectEquals(feature, listOf(RecommendationNotice.REMOVED), notices)

        // تبديل الفلتر بيعيد الطلب من الكاش، والمشيل لازم يفضل مشيل.
        vm.onFilterSelected(RecommendationFilter.JOBS)
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.none { it.id == first.id },
            "a filter change must not bring the dismissed pick back"
        )
        TerminalReport.step(feature, "not interested")
    }

    @Test
    fun aFailedSignalPutsThePickBack() = runTest(dispatcher) {
        val fake = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val repo = object : RecommendationRepository by fake {
            override suspend fun recordInteraction(
                opportunityId: String,
                interaction: RecommendationInteraction
            ): AppResult<Unit> = AppResult.Failure(AppError.NoInternet)
        }
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()

        val notices = mutableListOf<RecommendationNotice>()
        backgroundScope.launch {
            vm.events.collect { event ->
                if (event is RecommendationsEvent.Notice) notices += event.notice
            }
        }
        advanceUntilIdle()

        val before = vm.state.value.items.map { it.id }
        val first = vm.state.value.items.first()
        vm.onRecommendationLongPressed(first)
        vm.onNotInterestedConfirmed()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.items.map { it.id })
        TerminalReport.expectEquals(feature, listOf(RecommendationNotice.FAILED), notices)
        TerminalReport.step(feature, "a failed signal restores the pick")
    }

    @Test
    fun explanationOpensOneCardAtATimeAndFilterClosesIt() = runTest(dispatcher) {'''

PATCHES += [
    (VM, STATE_OLD, STATE_NEW, "val pendingDismiss: RecommendedOpportunity?", "ViewModel: حالة الكارت المعلّق"),
    (VM, DECL_OLD, DECL_NEW, "sealed interface RecommendationsEvent", "ViewModel: قناة أحداث"),
    (VM, EVENTS_OLD, EVENTS_NEW, "private val eventChannel = Channel<RecommendationsEvent>", "ViewModel: القناة والمشيل"),
    (VM, LOAD_OLD, LOAD_NEW, "filterNot { pick -> pick.id in dismissedIds }", "ViewModel: التحميل بيستثني المشيل"),
    (VM, FUNCS_OLD, FUNCS_NEW, "fun onNotInterestedConfirmed()", "ViewModel: مش مهتم"),
    (COMP, CARD_SIG_OLD, CARD_SIG_NEW, "onLongClick: () -> Unit,", "الكارت: باراميتر الدوس المطوّل"),
    (COMP, CARD_CLICK_OLD, CARD_CLICK_NEW, "combinedClickable(", "الكارت: combinedClickable"),
    (COMP, None, DIALOG_NEW, "fun RecommendationDismissDialog(", "حوار التأكيد"),
    (SCREEN, ROUTE_OLD, ROUTE_NEW, "onLongPress = viewModel::onRecommendationLongPressed", "الشاشة: الأحداث والباراميترات"),
    (SCREEN, SCR_SIG_OLD, SCR_SIG_NEW, "onNotInterestedConfirmed: () -> Unit,", "الشاشة: توقيع جديد"),
    (SCREEN, CARD_CALL_OLD, CARD_CALL_NEW, "onLongClick = { onLongPress(item) }", "الشاشة: تمرير الدوس المطوّل"),
    (SCREEN, HINT_OLD, HINT_NEW, "R.string.recommendations_longpress_hint", "الشاشة: سطر التلميح"),
    (SCREEN, TABBAR_OLD, TABBAR_NEW, "RecommendationDismissDialog(", "الشاشة: عرض الحوار"),
    (T_VM, T_DISMISS_ANCHOR, T_DISMISS_NEW, "notInterestedHidesThePickAndRecordsTheSignal", "اختبارات مش مهتم"),
]

STRINGS = [
    ("recommendations_longpress_hint",
     "Long-press a card to remove it from your picks.",
     "دوس مطوّل على الكارت عشان تشيله من التوصيات."),
    ("rec_dismiss_title", "Not interested?", "مش مهتم؟"),
    ("rec_dismiss_body",
     "This hides the pick and teaches matching to show fewer like it. The opportunity itself is not deleted.",
     "هنخفي التوصية دي من القايمة ونخلّي الترشيح يقلل حاجات زيها. الفرصة نفسها مش بتتحذف."),
    ("rec_dismiss_confirm", "Not interested", "مش مهتم"),
    ("rec_dismiss_notice_removed", "Removed from your picks", "شيلنا التوصية دي من قائمتك"),
    ("rec_dismiss_notice_failed", "Could not save that just now", "مش قادرين نسجّل ده دلوقتي"),
]

EXTRA_IMPORTS = [
    (VM, "import kotlinx.coroutines.channels.Channel"),
    (VM, "import kotlinx.coroutines.flow.Flow"),
    (VM, "import kotlinx.coroutines.flow.receiveAsFlow"),
    (COMP, "import androidx.compose.foundation.ExperimentalFoundationApi"),
    (COMP, "import androidx.compose.foundation.combinedClickable"),
    (COMP, "import androidx.compose.material3.AlertDialog"),
    (COMP, "import androidx.compose.material3.TextButton"),
    (SCREEN, "import android.widget.Toast"),
    (SCREEN, "import androidx.compose.runtime.LaunchedEffect"),
    (SCREEN, "import androidx.compose.ui.platform.LocalContext"),
    (SCREEN, "import com.example.alumni_connect_ai_redesign.core.localization.plainString"),
    (T_VM, "import com.example.alumni_connect_ai_redesign.core.common.AppResult"),
    (T_VM, "import com.example.alumni_connect_ai_redesign.core.common.error.AppError"),
    (T_VM, "import com.example.alumni_connect_ai_redesign.domain.repository.RecommendationRepository"),
    (T_VM, "import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationNotice"),
    (T_VM, "import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationsEvent"),
    (T_VM, "import kotlinx.coroutines.launch"),
]


def ensure_import(text: str, line: str) -> str:
    lines = text.split("\n")
    if line in lines:
        return text
    import_idx = [i for i, l in enumerate(lines) if l.startswith("import ")]
    if not import_idx:
        return text
    target = None
    for i in import_idx:
        if lines[i] > line:
            target = i
            break
    if target is None:
        target = import_idx[-1] + 1
    lines.insert(target, line)
    return "\n".join(lines)


DROP_IMPORTS = [
    (COMP, "import androidx.compose.foundation.clickable"),
]


def apply_extra_imports(texts) -> None:
    for path, line in DROP_IMPORTS:
        if path in texts and (line + "\n") in texts[path]:
            texts[path] = texts[path].replace(line + "\n", "", 1)
            print("- " + str(path) + ": شال استيراد مش مستخدم")
    for path, line in EXTRA_IMPORTS:
        if path in texts:
            texts[path] = ensure_import(texts[path], line)


def patch_strings(texts) -> bool:
    failed = False
    for path, index in ((RES, 1), (RES_AR, 2)):
        if not path.exists():
            print("!! مش لاقي " + str(path))
            failed = True
            continue
        text = texts[path] if path in texts else path.read_text(encoding="utf-8")
        added = []
        for row in STRINGS:
            if ('name="' + row[0] + '"') in text:
                continue
            added.append('    <string name="' + row[0] + '">' + row[index] + "</string>")
        if not added:
            print("= نصوص مش مهتم: متطبّقة خلاص — مفيش تغيير.")
            continue
        if "</resources>" not in text:
            print("!! " + str(path) + ": مفيش </resources>")
            failed = True
            continue
        texts[path] = text.replace("</resources>", "\n".join(added) + "\n</resources>", 1)
        print("+ " + str(path) + ": " + str(len(added)) + " مفتاح")
    return failed


def main() -> int:
    texts = {}
    failed = False

    for path in IMPORT_TARGETS:
        if not path.exists():
            print("!! مش لاقي " + str(path))
            failed = True
            continue
        texts[path] = path.read_text(encoding="utf-8")

    for path, old, new, marker, label in PATCHES:
        if not path.exists():
            print("!! مش لاقي " + str(path))
            failed = True
            continue
        if path not in texts:
            texts[path] = path.read_text(encoding="utf-8")
        text = texts[path]
        if marker in text:
            print("= " + label + ": متطبّق خلاص — مفيش تغيير.")
            continue
        if old is None:
            texts[path] = text.rstrip("\n") + "\n" + new
            print("+ " + label)
            continue
        if old not in text:
            print("!! " + label + ": مش لاقي البلوك المتوقع في " + str(path))
            failed = True
            continue
        texts[path] = text.replace(old, new, 1)
        print("+ " + label)

    for path in IMPORT_TARGETS:
        if path in texts:
            texts[path] = add_import(texts[path])

    apply_extra_imports(texts)
    failed = patch_strings(texts) or failed

    if failed:
        print("!! مفيش أي حاجة اتكتبت — التعديلات كلها أو لا حاجة.")
        return 1

    for path, text in texts.items():
        path.write_text(text, encoding="utf-8")

    print("تم. الخطوة الجاية: compileDebugUnitTestKotlin ثم printUnitSummary.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
