#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 38 — إضافة وظيفة سابقة يدويًا (النصف الأول من شغل الجولة)

ليه: العقد بيسمح بإدخال سطر في `career_history` مباشرة، لكن `is_current` مش
قابل للكتابة من العميل والجدول بيفرض `is_current = (end_date is null)`. يعني
السطر اليدوي لازم يكون ليه تاريخ نهاية دايماً، والوظيفة الحالية بتمر بـ
`set_current_job` زي ما هي.

اللي بيتعمل:
1. `ProfileRepository.addPastRole(...)` — عقد جديد، بيرجّع المسار كامل.
2. `RealProfileRepository` — تحقق محلي لتاريخ النهاية قبل أي نداء، ثم تأكيد إن
   الحساب عنده صف خريج (كود `GRADUATE_PROFILE_REQUIRED` واضح بدل خطأ سياسة
   RLS)، ثم INSERT في `career_history` بـ `start_date` و`end_date`، وبعدها
   إعادة تحميل المسار.
3. `FakeProfileRepository` — نفس التحقق، وبيضيف السطر للسجل مرتّب.
4. `CareerViewModel` — حوار تاني للوظيفة السابقة + تحقق إن سنة النهاية مش
   قبل البداية (التحقق الرقمي لكل حقل موجود في الحوار نفسه).
5. `CareerScreen` — زرار "إضافة وظيفة سابقة" جنب زرار الوظيفة الحالية،
   وحواره بأربع حقول.
6. مفتاحين جداد في `values` و`values-ar`.
7. اختبارات: حالة في ViewModel وحالة في المستودع الحقيقي.

السكربت idempotent، والـ README بيتخطى لو مش موجود.
"""

import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

REPO_OLD = '''    suspend fun setCurrentJob(title: String, organization: String, startYear: Int): AppResult<CareerHistory>
}'''

REPO_NEW = '''    suspend fun setCurrentJob(title: String, organization: String, startYear: Int): AppResult<CareerHistory>

    /**
     * إضافة وظيفة سابقة يدويًا — لازم سنة نهاية، لأن الجدول بيربط
     * `is_current` بتاريخ النهاية والعميل مش بيكتبه. الوظيفة الحالية ليها
     * [setCurrentJob] بس.
     */
    suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory>
}'''

REAL_OLD = '''    private suspend fun allSkills(): AppResult<List<Skill>> {'''

REAL_NEW = '''    override suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory> {
        // تحقق محلي الأول: التاريخ المقلوب بيترفض من السيرفر كمان، بس من غير
        // نداء شبكة عشان الرسالة تبقى واضحة وفورية.
        if (endYear < startYear) {
            return AppResult.Failure(AppError.Validation(INVALID_DATE_RANGE_CODE))
        }
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        // سياسة الإدراج بتطلب صف خريج؛ بنتأكد الأول عشان الكود يبقى مفهوم
        // بدل خطأ سياسة من قاعدة البيانات.
        graduateRow(uid).getOrReturn { return it }
        gateway.insert(
            "rest/v1/career_history",
            linkedMapOf(
                "graduate_id" to uid,
                "company_name" to organization.trim(),
                "job_title" to title.trim(),
                "start_date" to startDate(startYear),
                "end_date" to startDate(endYear)
            )
        ).getOrReturn { return it }
        return loadCareer()
    }

    private suspend fun allSkills(): AppResult<List<Skill>> {'''

COMPANION_OLD = '''        const val SKILL_NOT_FOUND_CODE = "skill_not_found"'''

COMPANION_NEW = '''        const val SKILL_NOT_FOUND_CODE = "skill_not_found"
        const val INVALID_DATE_RANGE_CODE = "INVALID_DATE_RANGE"'''

FAKE_OLD = '''    /** سطر "SQL · Power BI · Excel" في ٢٨ بيتحدّث مع المهارات. */
    private fun syncSkillsPreview() {'''

FAKE_NEW = '''    override suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory> = apiCall(dispatchers) {
        delay(latencyMillis)
        failIfNeeded()
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        if (organization.isBlank()) throw TransportFailure(TransportError.Validation("blank_org"))
        if (startYear < 1950 || startYear > 2100 || endYear < 1950 || endYear > 2100) {
            throw TransportFailure(TransportError.Validation("bad_year"))
        }
        if (endYear < startYear) throw TransportFailure(TransportError.Validation("bad_range"))

        val created = CareerEntryDto(
            id = nextId("cr"),
            title = title.trim(),
            organization = organization.trim(),
            start_year = startYear,
            end_year = endYear
        )
        career = career.copy(
            entries = (career.entries + created).sortedByDescending { it.start_year }
        )
        ProfileMapper.toDomain(career)
    }

    /** سطر "SQL · Power BI · Excel" في ٢٨ بيتحدّث مع المهارات. */
    private fun syncSkillsPreview() {'''

VM_STATE_OLD = '''    val dialogOpen: Boolean = false,
    val isSaving: Boolean = false,'''

VM_STATE_NEW = '''    val dialogOpen: Boolean = false,
    val pastRoleDialogOpen: Boolean = false,
    val isSaving: Boolean = false,'''

VM_METHODS_OLD = '''    fun onDialogDismiss() {
        mutableState.update { it.copy(dialogOpen = false) }
    }'''

VM_METHODS_NEW = '''    fun onDialogDismiss() {
        mutableState.update { it.copy(dialogOpen = false) }
    }

    fun onAddPastClick() {
        mutableState.update { it.copy(pastRoleDialogOpen = true) }
    }

    fun onPastDialogDismiss() {
        mutableState.update { it.copy(pastRoleDialogOpen = false) }
    }

    /** [values] = العنوان، جهة العمل، سنة البداية، سنة النهاية (بالترتيب). */
    fun onPastDialogConfirm(values: List<String>) {
        if (values.size < 4 || mutableState.value.isSaving) return
        val startYear = values[2].trim().toIntOrNull() ?: return
        val endYear = values[3].trim().toIntOrNull() ?: return
        if (endYear < startYear) {
            mutableState.update {
                it.copy(
                    pastRoleDialogOpen = false,
                    actionError = AppError.Validation(YEAR_RANGE_CODE)
                )
            }
            return
        }

        mutableState.update {
            it.copy(pastRoleDialogOpen = false, isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            when (val result = profileRepository.addPastRole(
                title = values[0],
                organization = values[1],
                startYear = startYear,
                endYear = endYear
            )) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isSaving = false, history = result.value)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }'''

VM_TAIL_OLD = '''    fun onNoticeShown() {
        mutableState.update { it.copy(notice = false) }
    }
}'''

VM_TAIL_NEW = '''    fun onNoticeShown() {
        mutableState.update { it.copy(notice = false) }
    }

    private companion object {
        /** نفس كود التحقق المحلي في المستودع الحقيقي. */
        const val YEAR_RANGE_CODE = "INVALID_DATE_RANGE"
    }
}'''

SCREEN_ROUTE_OLD = '''    CareerScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onAddCurrentClick = viewModel::onAddCurrentClick
    )'''

SCREEN_ROUTE_NEW = '''    CareerScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onAddCurrentClick = viewModel::onAddCurrentClick,
        onAddPastClick = viewModel::onAddPastClick
    )'''

SCREEN_SIG_OLD = '''fun CareerScreen(
    state: CareerUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddCurrentClick: () -> Unit
) {'''

SCREEN_SIG_NEW = '''fun CareerScreen(
    state: CareerUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAddCurrentClick: () -> Unit,
    onAddPastClick: () -> Unit
) {'''

SCREEN_CONTENT_OLD = '''                state.history != null -> CareerContent(
                    history = state.history,
                    hasHistory = state.hasHistory,
                    actionError = state.actionError?.let { appString(it.messageRes()) },
                    onAddCurrentClick = onAddCurrentClick
                )'''

SCREEN_CONTENT_NEW = '''                state.history != null -> CareerContent(
                    history = state.history,
                    hasHistory = state.hasHistory,
                    actionError = state.actionError?.let { appString(it.messageRes()) },
                    onAddCurrentClick = onAddCurrentClick,
                    onAddPastClick = onAddPastClick
                )'''

SCREEN_CONTENT_SIG_OLD = '''private fun CareerContent(
    history: CareerHistory,
    hasHistory: Boolean,
    actionError: String?,
    onAddCurrentClick: () -> Unit
) {'''

SCREEN_CONTENT_SIG_NEW = '''private fun CareerContent(
    history: CareerHistory,
    hasHistory: Boolean,
    actionError: String?,
    onAddCurrentClick: () -> Unit,
    onAddPastClick: () -> Unit
) {'''

SCREEN_BUTTON_OLD = '''            AppButton(
                text = appString(R.string.career_add_current),
                onClick = onAddCurrentClick,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                modifier = Modifier.padding(top = 10.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )
        }'''

SCREEN_BUTTON_NEW = '''            AppButton(
                text = appString(R.string.career_add_current),
                onClick = onAddCurrentClick,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                modifier = Modifier.padding(top = 10.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )

            AppButton(
                text = appString(R.string.career_add_past),
                onClick = onAddPastClick,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small,
                modifier = Modifier.padding(top = 8.dp),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                }
            )
        }'''

SCREEN_DIALOG_OLD = '''            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = viewModel::onDialogDismiss,
            onConfirm = viewModel::onDialogConfirm
        )
    }
}'''

SCREEN_DIALOG_NEW = '''            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = viewModel::onDialogDismiss,
            onConfirm = viewModel::onDialogConfirm
        )
    }

    if (state.pastRoleDialogOpen) {
        ProfileFormDialog(
            title = appString(R.string.career_add_past),
            fields = listOf(
                ProfileFormField(label = appString(R.string.career_job_title)),
                ProfileFormField(label = appString(R.string.career_org)),
                ProfileFormField(
                    label = appString(R.string.career_start_year),
                    numeric = true
                ),
                ProfileFormField(
                    label = appString(R.string.career_end_year),
                    numeric = true
                )
            ),
            confirmLabel = appString(R.string.pf_dialog_save),
            onDismiss = viewModel::onPastDialogDismiss,
            onConfirm = viewModel::onPastDialogConfirm
        )
    }
}'''

STRING_EN_OLD = '    <string name="career_start_year">Start year</string>'
STRING_EN_NEW = ('    <string name="career_start_year">Start year</string>\n'
                 '    <string name="career_end_year">End year</string>\n'
                 '    <string name="career_add_past">Add a past role</string>')

STRING_AR_OLD = '    <string name="career_start_year">سنة البداية</string>'
STRING_AR_NEW = ('    <string name="career_start_year">سنة البداية</string>\n'
                 '    <string name="career_end_year">سنة النهاية</string>\n'
                 '    <string name="career_add_past">إضافة وظيفة سابقة</string>')

TEST_VM_OLD = '''    @Test
    fun theDialogOpensSavesAndReportsANotice() = runTest(dispatcher) {'''

TEST_VM_NEW = '''    @Test
    fun addingAPastRoleAppendsItToTheHistory() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.history?.entries?.size ?: 0

        vm.onAddPastClick()
        TerminalReport.expectTrue(
            feature,
            vm.state.value.pastRoleDialogOpen,
            "the past-role dialog must open"
        )

        vm.onPastDialogConfirm(listOf("Junior Analyst", "Nile Apps", "2019", "2021"))
        advanceUntilIdle()

        TerminalReport.expectTrue(
            feature,
            !vm.state.value.pastRoleDialogOpen,
            "the dialog must close after saving"
        )
        TerminalReport.expectTrue(feature, !vm.state.value.isSaving, "the save must settle")
        TerminalReport.expectEquals(
            feature,
            before + 1,
            vm.state.value.history?.entries?.size
        )
        TerminalReport.expectTrue(
            feature,
            vm.state.value.history?.entries?.any { it.endYear == 2021 } == true,
            "the new row must carry its end year"
        )
        TerminalReport.step(feature, "add past role")
    }

    @Test
    fun aBackwardsYearRangeIsRejectedWithoutSaving() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.history?.entries?.size ?: 0

        vm.onAddPastClick()
        vm.onPastDialogConfirm(listOf("Junior Analyst", "Nile Apps", "2021", "2019"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.history?.entries?.size)
        TerminalReport.expectTrue(
            feature,
            vm.state.value.actionError != null,
            "a backwards range must be reported"
        )
        TerminalReport.step(feature, "backwards range")
    }

    @Test
    fun theDialogOpensSavesAndReportsANotice() = runTest(dispatcher) {'''

TEST_REAL_OLD = '''        val student = ScriptedTransport().respond(403, """{"code":"PT403","message":"GRADUATE_PROFILE_REQUIRED"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Forbidden("GRADUATE_PROFILE_REQUIRED"),
            failureOf(repo(student).setCurrentJob("A", "B", 2026))
        )
        TerminalReport.step(feature, "business errors keep their code")
    }
}'''

TEST_REAL_NEW = '''        val student = ScriptedTransport().respond(403, """{"code":"PT403","message":"GRADUATE_PROFILE_REQUIRED"}""")
        TerminalReport.expectEquals(
            feature,
            AppError.Forbidden("GRADUATE_PROFILE_REQUIRED"),
            failureOf(repo(student).setCurrentJob("A", "B", 2026))
        )
        TerminalReport.step(feature, "business errors keep their code")
    }

    @Test
    fun addingAPastRolePostsBothDates() = runBlocking<Unit> {
        val insert = ScriptedTransport()
            .respond(201, "")
            .respond(200, careerRows)
            .respond(200, "[" + graduate("EMPLOYED") + "]")
        TerminalReport.expectSuccess(
            feature,
            repo(insert).addPastRole("Intern", "Cairo Soft", 2023, 2025)
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/career_history", insert.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\\"graduate_id\\":\\"$uid\\",\\"company_name\\":\\"Cairo Soft\\"," +
                "\\"job_title\\":\\"Intern\\",\\"start_date\\":\\"2023-01-01\\"," +
                "\\"end_date\\":\\"2025-01-01\\"}",
            insert.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "past role inserted")

        TerminalReport.expectEquals(
            feature,
            AppError.Validation("INVALID_DATE_RANGE"),
            failureOf(repo(ScriptedTransport()).addPastRole("Intern", "Cairo Soft", 2025, 2023))
        )
        TerminalReport.step(feature, "backwards range never reaches the network")
    }
}'''

EDITS = [
    (MAIN + "/domain/repository/ProfileRepository.kt", REPO_OLD, REPO_NEW, "addPastRole"),
    (MAIN + "/data/repository/RealProfileRepository.kt", REAL_OLD, REAL_NEW, "addPastRole"),
    (MAIN + "/data/repository/RealProfileRepository.kt", COMPANION_OLD, COMPANION_NEW,
     "INVALID_DATE_RANGE_CODE"),
    (MAIN + "/data/repository/FakeProfileRepository.kt", FAKE_OLD, FAKE_NEW, "addPastRole"),
    (MAIN + "/feature/profile/presentation/CareerViewModel.kt", VM_STATE_OLD, VM_STATE_NEW,
     "pastRoleDialogOpen"),
    (MAIN + "/feature/profile/presentation/CareerViewModel.kt", VM_METHODS_OLD, VM_METHODS_NEW,
     "onPastDialogConfirm"),
    (MAIN + "/feature/profile/presentation/CareerViewModel.kt", VM_TAIL_OLD, VM_TAIL_NEW,
     "YEAR_RANGE_CODE"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_ROUTE_OLD, SCREEN_ROUTE_NEW,
     "onAddPastClick = viewModel::onAddPastClick"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_SIG_OLD, SCREEN_SIG_NEW,
     "onAddPastClick: () -> Unit"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_CONTENT_SIG_OLD,
     SCREEN_CONTENT_SIG_NEW, "onAddPastClick: () -> Unit"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_CONTENT_OLD, SCREEN_CONTENT_NEW,
     "onAddPastClick = onAddPastClick"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_BUTTON_OLD, SCREEN_BUTTON_NEW,
     "career_add_past"),
    (MAIN + "/feature/profile/presentation/CareerScreen.kt", SCREEN_DIALOG_OLD, SCREEN_DIALOG_NEW,
     "pastRoleDialogOpen"),
    ("app/src/main/res/values/strings.xml", STRING_EN_OLD, STRING_EN_NEW, "career_end_year"),
    ("app/src/main/res/values-ar/strings.xml", STRING_AR_OLD, STRING_AR_NEW, "career_end_year"),
    (TEST + "/viewmodel/CareerViewModelTest.kt", TEST_VM_OLD, TEST_VM_NEW,
     "addingAPastRoleAppendsItToTheHistory"),
    (TEST + "/repository/RealProfileRepositoryTest.kt", TEST_REAL_OLD, TEST_REAL_NEW,
     "addingAPastRolePostsBothDates"),
]

README_NEW = '''
الجولة ٣٨ — إضافة وظيفة سابقة يدويًا
====================================
- زرار "إضافة وظيفة سابقة" في شاشة المسار الوظيفي: العنوان، جهة العمل، سنة
  البداية، سنة النهاية.
- الإدخال بيروح لـ `career_history` مباشرة بـ `start_date` و`end_date`، لأن
  الجدول بيربط `is_current` بتاريخ النهاية والعميل مش بيكتبه.
- سنة نهاية قبل البداية بترفض محليًا من غير أي نداء شبكة.
- الوظيفة الحالية لسه بتمر بـ `set_current_job` زي ما هي.
'''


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

    for full, text in texts.items():
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(text)

    readme = os.path.join(root, "README.txt")
    if not os.path.exists(readme):
        print("= مفيش README.txt — قسم الـ README اتخطى")
    else:
        with open(readme, encoding="utf-8") as fh:
            text = fh.read()
        if "الجولة ٣٨" in text:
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
