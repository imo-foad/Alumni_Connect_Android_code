#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round35d — إصلاح اختبارين «مش مهتم» اللي فشلوا على جهازه.

الاختبارين كانوا بيعتمدوا على `backgroundScope.launch { vm.events.collect { ... } }`
عشان يلمّوا التنبيهات، وده النمط الوحيد في المشروع اللي بيعمل كده: كل اختبار
تاني بيقرا الحدث مباشرة بـ `vm.events.first()` بعد `advanceUntilIdle()`.
الكوليكتور في الخلفية مش مضمون إنه يستقبل قبل نهاية الاختبار، فالتنبيهات كانت
بتوصل فاضية والـ assert بيفشل.

الإصلاح:
1) الاختبارين بقوا يقرأوا الحدث بـ `vm.events.first()` بعد `advanceUntilIdle()`
   — نفس نمط ApplyViewModelTest و CommunityFeedViewModelTest.
2) كل خطوة بقى ليها `TerminalReport.step`، فأي فشل جاي بيقول بالظبط عند أنهي
   نقطة، مش رسالة واحدة في الآخر.
3) استيراد `kotlinx.coroutines.launch` (اللي مكانش بيستخدم غير في الكوليكتور)
   اتشال، و`kotlinx.coroutines.flow.first` اتضاف.

مفيش تغيير في كود التطبيق خالص: الـ ViewModel والمستودعات زي ما هي. تشغيل تاني
= مفيش تغيير.
"""

import sys
from pathlib import Path

TEST = Path("app/src/test/java/com/example/alumni_connect_ai_redesign/viewmodel/RecommendationsViewModelTest.kt")

MARKER = "a failed signal must still tell the user"

LAUNCH_IMPORT = "import kotlinx.coroutines.launch"
FIRST_IMPORT = "import kotlinx.coroutines.flow.first"
NOTICE_IMPORT = "import com.example.alumni_connect_ai_redesign.feature.recommendations.presentation.RecommendationNotice"

FIRST_ANCHOR = "    @Test\n    fun notInterestedHidesThePickAndRecordsTheSignal()"
SECOND_ANCHOR = "    @Test\n    fun aFailedSignalPutsThePickBack()"
END_ANCHOR = "    @Test\n    fun explanationOpensOneCardAtATimeAndFilterClosesIt()"

NEW_TESTS = '''    @Test
    fun notInterestedHidesThePickAndRecordsTheSignal() = runTest(dispatcher) {
        val repo = FakeRecommendationRepository(TestDispatchers, latencyMillis = 0L)
        val vm = RecommendationsViewModel(repo)
        advanceUntilIdle()
        val first = vm.state.value.items.first()

        vm.onRecommendationLongPressed(first)
        TerminalReport.expectEquals(feature, first.id, vm.state.value.pendingDismiss?.id)
        vm.onDismissCancelled()
        TerminalReport.expectEquals(feature, null, vm.state.value.pendingDismiss)
        TerminalReport.expectTrue(feature, repo.interactions.isEmpty(), "cancel must not record anything")
        TerminalReport.step(feature, "long press then cancel")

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
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is RecommendationsEvent.Notice,
            "a notice must follow the removal"
        )
        TerminalReport.step(feature, "not interested")

        // تبديل الفلتر بيعيد الطلب من الكاش، والمشيل لازم يفضل مشيل.
        vm.onFilterSelected(RecommendationFilter.JOBS)
        advanceUntilIdle()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.items.none { it.id == first.id },
            "a filter change must not bring the dismissed pick back"
        )
        TerminalReport.step(feature, "filter keeps it hidden")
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
        val before = vm.state.value.items.map { it.id }
        val first = vm.state.value.items.first()

        vm.onRecommendationLongPressed(first)
        vm.onNotInterestedConfirmed()
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.items.map { it.id })
        TerminalReport.expectTrue(
            feature,
            vm.events.first() is RecommendationsEvent.Notice,
            "a failed signal must still tell the user"
        )
        TerminalReport.step(feature, "a failed signal restores the pick")
    }

'''


def main() -> int:
    if not TEST.exists():
        print("!! مش لاقي " + str(TEST))
        return 1

    text = TEST.read_text(encoding="utf-8")
    if MARKER in text:
        print("= اختبارات مش مهتم: متطبّقة خلاص — مفيش تغيير.")
        return 0

    for anchor in (FIRST_ANCHOR, SECOND_ANCHOR, END_ANCHOR):
        if anchor not in text:
            print("!! مش لاقي البلوك المتوقع في " + str(TEST))
            return 1

    start = text.index(FIRST_ANCHOR)
    end = text.index(END_ANCHOR)
    text = text[:start] + NEW_TESTS + text[end:]

    if LAUNCH_IMPORT in text:
        text = text.replace(LAUNCH_IMPORT + "\n", "", 1)
    if FIRST_IMPORT not in text:
        text = text.replace("import kotlinx.coroutines.Dispatchers\n", "import kotlinx.coroutines.Dispatchers\n" + FIRST_IMPORT + "\n", 1)
    if NOTICE_IMPORT + "\n" in text:
        text = text.replace(NOTICE_IMPORT + "\n", "", 1)

    TEST.write_text(text, encoding="utf-8")
    print("+ الاختبارين اتصلحوا (events.first بدل الكوليكتور في الخلفية)")
    print("تم. الخطوة الجاية: compileDebugUnitTestKotlin ثم printUnitSummary.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
