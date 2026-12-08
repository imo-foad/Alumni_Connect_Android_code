#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 37b — قرارين على شغل الجولة ٣٧

1. بعد طلب حذف الحساب بنسجّل خروج على طول. السيرفر بيحوّل الحساب لـ SUSPENDED
   في نفس النداء، فأي طلب بعده بيرجع 401. التنبيه (Toast) بيفضل ظاهر بعد
   التنقّل، فالمستخدم لسه شايف إن الطلب اتسجّل.
2. السجل الأكاديمي: حالة فاضية مخصّصة لما الحساب مالوش صف
   (`NotFound`) بدل كارت الخطأ العام.

السكربت بيتطبّق فوق ٣٧، idempotent، والـ README بيتخطى لو مش موجود.
"""

import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

VM_OLD = '''            when (val result = settingsRepository.requestAccountDeletion()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        dialog = SettingsDialog.NONE,
                        notice = SettingsNotice.DELETE_REQUESTED
                    )
                }
'''

VM_NEW = '''            when (val result = settingsRepository.requestAccountDeletion()) {
                is AppResult.Success -> {
                    // السيرفر بيحوّل الحساب لـ SUSPENDED في نفس النداء، فالجلسة
                    // بقت مش صالحة لأي طلب بعده — بنسجّل خروج على طول. التنبيه
                    // Toast بيفضل ظاهر بعد التنقّل، فالمستخدم لسه شايف النتيجة.
                    sessionRepository.clear()
                    mutableState.update {
                        it.copy(
                            isSubmitting = false,
                            dialog = SettingsDialog.NONE,
                            notice = SettingsNotice.DELETE_REQUESTED,
                            signedOut = true
                        )
                    }
                }
'''

SCREEN_OLD = '''            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )
'''

SCREEN_NEW = '''            error is AppError.NotFound -> AppEmptyState(
                icon = R.drawable.ic_book,
                title = appString(R.string.acad_empty_title),
                body = appString(R.string.acad_empty_body),
                modifier = Modifier.weight(1f)
            )

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )
'''

STRINGS = [
    ("app/src/main/res/values/strings.xml",
     '    <string name="acad_level_number">Level %1$d</string>',
     '    <string name="acad_level_number">Level %1$d</string>\n'
     '    <string name="acad_empty_title">No academic record yet</string>\n'
     '    <string name="acad_empty_body">This account has no academic record on the institute side yet. '
     'Nothing is missing on your device.</string>'),
    ("app/src/main/res/values-ar/strings.xml",
     '    <string name="acad_level_number">المستوى %1$d</string>',
     '    <string name="acad_level_number">المستوى %1$d</string>\n'
     '    <string name="acad_empty_title">مفيش سجل أكاديمي لحد الآن</string>\n'
     '    <string name="acad_empty_body">الحساب ده مالوش سجل أكاديمي عند المعهد لحد الآن. '
     'مفيش حاجة ناقصة عندك على الجهاز.</string>'),
]

TEST_OLD = '''        TerminalReport.expectEquals(feature, SettingsDialog.NONE, vm.state.value.dialog)
        TerminalReport.step(feature, "dismissDialog")
    }
}
'''

TEST_NEW = '''        TerminalReport.expectEquals(feature, SettingsDialog.NONE, vm.state.value.dialog)
        TerminalReport.step(feature, "dismissDialog")
    }

    @Test
    fun deletingTheAccountSignsOutBecauseTheServerSuspendsIt() = runTest(dispatcher) {
        val session = FakeSessionRepository(TestDispatchers)
        val vm = viewModel(session = session)
        advanceUntilIdle()

        vm.confirmDeleteAccount()
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            vm.state.value.signedOut,
            "a deletion request must sign the user out"
        )
        TerminalReport.expectTrue(
            feature,
            session.state.value is SessionState.SignedOut,
            "the session must be cleared"
        )
        TerminalReport.expectEquals(
            feature,
            SettingsNotice.DELETE_REQUESTED,
            vm.state.value.notice
        )
        TerminalReport.step(feature, "delete -> sign out")
    }
}
'''

EDITS = [
    (MAIN + "/feature/settings/presentation/SettingsViewModel.kt", VM_OLD, VM_NEW,
     "SUSPENDED"),
    (MAIN + "/feature/academic/presentation/AcademicScreen.kt", SCREEN_OLD, SCREEN_NEW,
     "acad_empty_title"),
    (TEST + "/viewmodel/SettingsViewModelTest.kt", TEST_OLD, TEST_NEW,
     "deletingTheAccountSignsOutBecauseTheServerSuspendsIt"),
    (STRINGS[0][0], STRINGS[0][1], STRINGS[0][2], "acad_empty_title"),
    (STRINGS[1][0], STRINGS[1][1], STRINGS[1][2], "acad_empty_title"),
]

IMPORTS = [
    (MAIN + "/feature/academic/presentation/AcademicScreen.kt",
     "import com.example.alumni_connect_ai_redesign.core.common.error.AppError"),
    (MAIN + "/feature/academic/presentation/AcademicScreen.kt",
     "import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState"),
]

README_NEW = '''
الجولة ٣٧ب — قرارين على الإعدادات والسجل الأكاديمي
==================================================
- طلب حذف الحساب بيسجّل خروج على طول، لأن السيرفر بيحوّل الحساب لـ SUSPENDED
  في نفس النداء.
- السجل الأكاديمي: حالة فاضية مخصّصة لما الحساب مالوش سجل، بدل كارت الخطأ.
'''


def ensure_import(text, line):
    if line in text:
        return text
    lines = text.split("\n")
    last = -1
    for i, current in enumerate(lines):
        if current.strip().startswith("import "):
            last = i
    if last < 0:
        return text
    lines.insert(last + 1, line)
    return "\n".join(lines)


def main():
    root = os.getcwd()
    if not os.path.exists(os.path.join(root, "app", "src", "main", "AndroidManifest.xml")):
        print("! شكلك مش في جذر المشروع. شغّل السكربت من نفس مكان gradlew.")
        return 1

    texts = {}
    changed = False
    failed = False

    for path, old, new, marker in EDITS:
        full = os.path.join(root, path)
        if not os.path.exists(full):
            print("!! مش لاقي " + path)
            failed = True
            continue
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        text = texts[full]
        if new in text:
            print("= " + path + ": متطبّق خلاص")
            continue
        if old not in text:
            print("!! " + path + ": مش لاقي البلوك المتوقع (" + marker + ")")
            failed = True
            continue
        texts[full] = text.replace(old, new, 1)
        changed = True
        print("+ " + path)

    if failed:
        print("!! مفيش أي كتابة — التعديلات كلها أو لا حاجة.")
        return 1

    for path, line in IMPORTS:
        full = os.path.join(root, path)
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        before = texts[full]
        texts[full] = ensure_import(before, line)
        if texts[full] != before:
            changed = True
            print("+ " + path + ": استيراد " + line.rsplit(".", 1)[-1])

    for full, text in texts.items():
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(text)

    readme = os.path.join(root, "README.txt")
    if not os.path.exists(readme):
        print("= مفيش README.txt — قسم الـ README اتخطى")
    else:
        with open(readme, encoding="utf-8") as fh:
            text = fh.read()
        if "الجولة ٣٧ب" in text:
            print("= README: متطبّق خلاص")
        else:
            with open(readme, "w", encoding="utf-8") as fh:
                fh.write(text.rstrip("\n") + "\n" + README_NEW)
            changed = True
            print("+ README")

    if not changed:
        print("= مفيش أي تغيير — كل حاجة متطبّقة خلاص")
    print("تم.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
