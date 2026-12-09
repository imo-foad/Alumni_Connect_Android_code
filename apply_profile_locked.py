#!/usr/bin/env python3
"""apply_profile_locked — شاشة «ملفي» لهوية الطالب: حالة مقفولة بدل كارت الخطأ 403.

المشكلة: الطالب مالوش صف في graduate_profiles ولا سجل هيئة تدريس، فـ
RealProfileRepository.loadProfile بترجّع Forbidden("GRADUATE_PROFILE_REQUIRED")
والشاشة بترسمها كارت خطأ عام "ليس لديك صلاحية" مع زر إعادة المحاولة.

الحل (كله داخل حزمة الملف الشخصي، من غير RPC جديد):
  1. ProfileModels.kt      : نموذج StudentProfileSummary (الاسم والحرف والقسم).
  2. ProfileRepository.kt  : دالة loadStudentSummary() بتنفيذ افتراضي بيرجّع Forbidden.
  3. RealProfileRepository : تنفيذها من profiles + student_academic_records (قراءة بس).
  4. ProfileViewModel.kt   : لو الفشل Forbidden(GRADUATE_PROFILE_REQUIRED) بنحمّل
                             ملخص الطالب بدل ما نعرض خطأ. أي خطأ تاني زي ما هو.
  5. ProfileScreen.kt      : واجهة الطالب: رأس بالبيانات الحقيقية، لافتة أدوات الملف
                             المهني (نفس نص لوحة الطالب sd_banner_tools)، والصفوف
                             المتاحة (المعلومات الأكاديمية، الهويات، الإعدادات)، والصفوف
                             المقفولة بسطر سبب لكل صف.
  6. strings.xml (en + ar) : نص سبب القفل profile_locked_reason.

مسار الخريج ومسار هيئة التدريس ما بيتغيّروش: الفشل بيحصل بعد ما الاثنين يرجعوا نجاح.

الاستخدام:  python3 apply_profile_locked.py [ROOT]
Idempotent. بيرفض يلمس أي ملف لو ROOT غلط أو أي anchor مش لاقيه (كل التعديلات
بتتحسب في الذاكرة الأول). نسخة احتياطية في .apply_profile_locked_backup-<timestamp>/
exit 0 = تمام، 2 = حاجة فشلت (ومفيش ملف اتعدّل).
"""
import os
import sys
import time

DEFAULT_ROOT = "/home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2"
PKG = os.path.join("app", "src", "main", "java", "com", "example", "alumni_connect_ai_redesign")
PROFILE_UI = os.path.join(PKG, "feature", "profile", "presentation")
MODELS = os.path.join(PKG, "domain", "model", "ProfileModels.kt")
REPO_IFACE = os.path.join(PKG, "domain", "repository", "ProfileRepository.kt")
REPO_REAL = os.path.join(PKG, "data", "repository", "RealProfileRepository.kt")
VM = os.path.join(PROFILE_UI, "ProfileViewModel.kt")
SCREEN = os.path.join(PROFILE_UI, "ProfileScreen.kt")
STR_EN = os.path.join("app", "src", "main", "res", "values", "strings.xml")
STR_AR = os.path.join("app", "src", "main", "res", "values-ar", "strings.xml")

REQUIRED = ["settings.gradle.kts", os.path.join("app", "build.gradle.kts"),
            MODELS, REPO_IFACE, REPO_REAL, VM, SCREEN, STR_EN, STR_AR]


class Fail(Exception):
    pass


def show(label, text):
    one = text.strip().splitlines()[0] if text.strip() else ""
    print("    matched [%s]: %s%s" % (label, one[:110], " ..." if len(text.strip().splitlines()) > 1 else ""))


def replace_once(src, anchor, new, label):
    n = src.count(anchor)
    if n != 1:
        raise Fail("anchor '%s' found %d times (expected 1)" % (label, n))
    show(label, anchor)
    return src.replace(anchor, new, 1)


def insert_before(src, anchor, block, label):
    return replace_once(src, anchor, block + anchor, label)


def insert_after(src, anchor, block, label):
    return replace_once(src, anchor, anchor + block, label)


def append_end(src, block):
    return src.rstrip("\n") + "\n" + block


def append_inside_last_brace(src, block, label):
    body = src.rstrip()
    if not body.endswith("}"):
        raise Fail("file does not end with a closing brace: " + label)
    show(label, "(end of file)")
    return body[:-1].rstrip("\n") + "\n" + block + "}\n"


# ---------------------------------------------------------------- edits

def edit_models(t):
    if "data class StudentProfileSummary" in t:
        return t, False
    block = '''
/**
 * ملخص هوية الطالب في «ملفي»: بيانات حقيقية بس (الاسم من `profiles`، والقسم من
 * `student_academic_records`). الطالب مالوش ملف مهني، فمفيش حقول خريج هنا.
 */
data class StudentProfileSummary(
    val fullName: String,
    val initial: String,
    val department: String
)
'''
    return append_end(t, block), True


def edit_iface(t):
    if "loadStudentSummary" in t:
        return t, False
    block = '''
    /**
     * ملخص هوية الطالب لشاشة «ملفي» لما الحساب مالوش صف خريج. التنفيذ الافتراضي
     * بيرجّع Forbidden، فالتنفيذات القديمة (Fake) ما تتأثرش.
     */
    suspend fun loadStudentSummary(): AppResult<com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary> =
        AppResult.Failure(
            com.example.alumni_connect_ai_redesign.core.common.error.AppError.Forbidden("GRADUATE_PROFILE_REQUIRED")
        )
'''
    return append_inside_last_brace(t, block, "ProfileRepository end"), True


def edit_real(t):
    if "override suspend fun loadStudentSummary" in t:
        return t, False
    block = '''    /**
     * ملخص الطالب: الاسم من `profiles` والقسم من `student_academic_records`
     * (RLS بيرجّع صف المستخدم بس). قراءة بس، ومفيش RPC. غياب السجل الأكاديمي مش خطأ:
     * القسم بيفضل فاضي.
     */
    override suspend fun loadStudentSummary(): AppResult<com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "id,full_name", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))
        val record = gateway.rows(
            "rest/v1/student_academic_records",
            mapOf("select" to "department", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
        val name = AppRows.text(account, "full_name") ?: ""
        return AppResult.Success(
            com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary(
                fullName = name,
                initial = AppRows.initial(name),
                department = AppRows.text(record, "department") ?: ""
            )
        )
    }

'''
    return insert_before(t, "    override suspend fun saveProfessional(", block, "RealProfileRepository.saveProfessional"), True


def edit_vm(t):
    if "studentSummary" in t:
        return t, False
    t = insert_after(
        t, "import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile\n",
        "import com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary\n",
        "VM import")
    t = replace_once(
        t,
        "    val profile: GraduateProfile? = null\n) {\n"
        "    val isEmpty: Boolean get() = !isLoading && error == null && profile == null",
        "    val profile: GraduateProfile? = null,\n"
        "    /** هوية طالب: مفيش ملف خريج، فبنعرض ملخص الطالب والأقسام المقفولة بدل خطأ. */\n"
        "    val studentSummary: StudentProfileSummary? = null\n) {\n"
        "    val isEmpty: Boolean get() = !isLoading && error == null && profile == null && studentSummary == null",
        "ProfileUiState")
    t = replace_once(
        t,
        "it.copy(isLoading = false, profile = result.value, error = null)",
        "it.copy(isLoading = false, profile = result.value, studentSummary = null, error = null)",
        "VM success copy")
    t = replace_once(
        t,
        "                is AppResult.Failure -> mutableState.update {\n"
        "                    it.copy(isLoading = false, error = result.error)\n"
        "                }\n",
        "                is AppResult.Failure -> {\n"
        "                    val failure = result.error\n"
        "                    if (failure is AppError.Forbidden && failure.code == GRADUATE_REQUIRED_CODE) {\n"
        "                        // طالب: مفيش صف خريج. مش خطأ، بنحمّل ملخص الطالب ونقفل الأقسام المهنية.\n"
        "                        when (val summary = profileRepository.loadStudentSummary()) {\n"
        "                            is AppResult.Success -> mutableState.update {\n"
        "                                it.copy(isLoading = false, profile = null, studentSummary = summary.value, error = null)\n"
        "                            }\n\n"
        "                            is AppResult.Failure -> mutableState.update {\n"
        "                                it.copy(isLoading = false, studentSummary = null, error = summary.error)\n"
        "                            }\n"
        "                        }\n"
        "                    } else {\n"
        "                        mutableState.update {\n"
        "                            it.copy(isLoading = false, studentSummary = null, error = failure)\n"
        "                        }\n"
        "                    }\n"
        "                }\n",
        "VM failure branch")
    t = replace_once(
        t, "    fun retry() = load()\n",
        "    fun retry() = load()\n\n"
        "    private companion object {\n"
        "        const val GRADUATE_REQUIRED_CODE = \"GRADUATE_PROFILE_REQUIRED\"\n"
        "    }\n",
        "VM retry")
    return t, True


SCREEN_BLOCK = '''

/**
 * «ملفي» لهوية الطالب: بيانات حقيقية في الرأس (الاسم والقسم والحرف)، ولافتة أدوات
 * الملف المهني بنفس نص لوحة الطالب. المتاح للطالب فعلاً (المعلومات الأكاديمية
 * والهويات والإعدادات) بيفتح عادي، والباقي مقفول بسطر سبب لكل صف.
 */
@Composable
private fun StudentProfileContent(
    summary: StudentProfileSummary,
    onOpenAcademic: () -> Unit,
    onOpenIdentities: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = appString(R.string.profile_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 31.sp
                ),
                color = palette.ink,
                modifier = Modifier.padding(top = 2.dp)
            )

            ProfileIconButton(
                icon = R.drawable.ic_gear,
                contentDescription = appString(R.string.profile_open_settings),
                onClick = onOpenSettings
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppAvatar(initial = summary.initial, size = AppDimens.avatarLargeSize)

            Spacer(modifier = Modifier.size(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 23.4.sp
                    ),
                    color = palette.ink
                )
                if (summary.department.isNotBlank()) {
                    Text(
                        text = summary.department,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp
                        ),
                        color = palette.inkTertiary,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
                Row(modifier = Modifier.padding(top = 6.dp)) {
                    AppChip(text = appString(R.string.sd_role))
                }
            }
        }

        AppBanner(
            text = appString(R.string.sd_banner_tools),
            icon = R.drawable.ic_alert,
            modifier = Modifier.padding(top = 14.dp)
        )

        AppSectionLabel(
            text = appString(R.string.profile_section),
            topPadding = 20.dp
        )

        val shape = RoundedCornerShape(14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.card)
                .border(1.dp, palette.line, shape)
                .padding(horizontal = 13.dp)
        ) {
            AppListRow(
                title = appString(R.string.profile_row_academic),
                subtitle = appString(R.string.profile_row_academic_sub),
                leading = { ProfileTile(icon = R.drawable.ic_book) },
                trailing = { ProfileChevron() },
                onClick = onOpenAcademic
            )

            AppListRow(
                title = appString(R.string.identities_title),
                subtitle = appString(R.string.profile_row_identities_sub),
                leading = { ProfileTile(icon = R.drawable.ic_shield) },
                trailing = { ProfileChevron() },
                onClick = onOpenIdentities
            )

            StudentLockedRow(title = appString(R.string.profile_row_professional))
            StudentLockedRow(title = appString(R.string.profile_row_skills))
            StudentLockedRow(title = appString(R.string.profile_row_career))
            StudentLockedRow(title = appString(R.string.profile_row_credentials))
            StudentLockedRow(title = appString(R.string.insights_title))
            StudentLockedRow(title = appString(R.string.profile_row_cv), showDivider = false)
        }

        AppListRow(
            title = appString(R.string.profile_row_settings),
            subtitle = appString(R.string.profile_row_settings_sub),
            leading = { ProfileTile(icon = R.drawable.ic_gear) },
            trailing = { ProfileChevron() },
            showDivider = false,
            onClick = onOpenSettings
        )
    }
}

/** صف مقفول: مش بيتفتح، بأيقونة قفل وسطر سبب، وباهت شوية. */
@Composable
private fun StudentLockedRow(
    title: String,
    showDivider: Boolean = true
) {
    AppListRow(
        title = title,
        subtitle = appString(R.string.profile_locked_reason),
        modifier = Modifier.alpha(0.6f),
        leading = { ProfileTile(icon = R.drawable.ic_lock) },
        showDivider = showDivider
    )
}
'''


def edit_screen(t):
    if "StudentProfileContent" in t:
        return t, False
    t = insert_after(
        t, "import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile\n",
        "import com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary\n",
        "Screen import model")
    t = insert_after(
        t, "import androidx.compose.ui.draw.clip\n",
        "import androidx.compose.ui.draw.alpha\n",
        "Screen import alpha")
    t = insert_before(
        t, "                state.profile != null -> ProfileContent(",
        "                state.studentSummary != null -> StudentProfileContent(\n"
        "                    summary = state.studentSummary,\n"
        "                    onOpenAcademic = onOpenAcademic,\n"
        "                    onOpenIdentities = onOpenIdentities,\n"
        "                    onOpenSettings = onOpenSettings\n"
        "                )\n\n",
        "Screen when branch")
    return append_end(t, SCREEN_BLOCK), True


def string_edit(value):
    def _edit(t):
        if 'name="profile_locked_reason"' in t:
            return t, False
        line = '    <string name="profile_locked_reason">%s</string>\n' % value
        return insert_before(t, '    <string name="profile_open_settings">', line, "strings anchor"), True
    return _edit


EDITS = [
    (MODELS, edit_models),
    (REPO_IFACE, edit_iface),
    (REPO_REAL, edit_real),
    (VM, edit_vm),
    (SCREEN, edit_screen),
    (STR_EN, string_edit("Opens with a verified graduate identity.")),
    (STR_AR, string_edit("تفتح مع هوية خريج موثّقة.")),
]


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_ROOT
    root = os.path.abspath(root)
    missing = [p for p in REQUIRED if not os.path.isfile(os.path.join(root, p))]
    if missing:
        print("ROOT looks wrong, nothing touched:", root)
        for p in missing:
            print("  missing:", p)
        return 2
    print("ROOT:", root)

    results = []
    try:
        for rel, fn in EDITS:
            print("-", rel)
            with open(os.path.join(root, rel), encoding="utf-8", newline="") as f:
                raw = f.read()
            crlf = "\r\n" in raw
            text = raw.replace("\r\n", "\n")
            new, changed = fn(text)
            if not changed:
                print("    already applied")
                continue
            if crlf:
                new = new.replace("\n", "\r\n")
            results.append((rel, raw, new))
    except Fail as e:
        print("FAILED:", e)
        print("nothing was modified")
        return 2

    if not results:
        print("nothing to do: already applied")
        return 0

    backup = os.path.join(root, ".apply_profile_locked_backup-" + time.strftime("%Y%m%d-%H%M%S"))
    for rel, raw, _ in results:
        dest = os.path.join(backup, rel)
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, "w", encoding="utf-8", newline="") as f:
            f.write(raw)
    for rel, _, new in results:
        with open(os.path.join(root, rel), "w", encoding="utf-8", newline="") as f:
            f.write(new)
        print("patched:", rel)
    print("backup:", backup)
    print("done: %d file(s) changed" % len(results))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
