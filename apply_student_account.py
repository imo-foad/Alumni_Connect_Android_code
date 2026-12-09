#!/usr/bin/env python3
"""apply_student_account — زر الحساب في لوحة الطالب + أرقام اللوحة في «ملفي» للطالب.

(أ) StudentDashboardScreen: AccountTopBarButton في DashboardHeader قبل الجرس، بنفس
    نمط الشركة/الإدارة: onOpenAccount في الـRoute (بقيمة افتراضية) والـScreen، ونداء
    navigate(AppRoutes.ACCOUNT_ACTIONS) من StudentDashboardNavigation.
(ب) أرقام لوحة الطالب (فرص جديدة، تسجيلات التدريب) على حالة الطالب في «ملفي»، من
    نفس studentDashboardRepository بتاع التبويب، فالاتنين متطابقين. الوصلة:
    ProfileFeatureDependencies (باراميتر اختياري) <- AlumniConnectApp <- ProfileNavigation
    <- ProfileViewModelFactory <- ProfileViewModel. فشل تحميل الأرقام مش خطأ: الشاشة
    بتعرض الملخص من غيرها.

شروط مسبقة (لو ناقصة بيقف بـ exit 2 ومبيلمسش حاجة):
  - حزمة الحساب اتطبّقت: AccountTopBarButton.kt و AppRoutes.ACCOUNT_ACTIONS و
    accountActionsDestination في AppNavHost.
  - apply_profile_locked اتطبّق قبله (حالة الطالب في «ملفي»).
الاستخدام:  python3 apply_student_account.py [ROOT]
Idempotent. exit 0 = تمام، 2 = حاجة فشلت ومفيش ملف اتعدّل.
"""
import os
import sys
import time

DEFAULT_ROOT = "/home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2"
PKG = os.path.join("app", "src", "main", "java", "com", "example", "alumni_connect_ai_redesign")
SD_UI = os.path.join(PKG, "feature", "studentdashboard", "presentation", "StudentDashboardScreen.kt")
SD_NAV = os.path.join(PKG, "feature", "studentdashboard", "navigation", "StudentDashboardNavigation.kt")
P_DEPS = os.path.join(PKG, "feature", "profile", "di", "ProfileFeatureDependencies.kt")
P_NAV = os.path.join(PKG, "feature", "profile", "navigation", "ProfileNavigation.kt")
P_FACTORY = os.path.join(PKG, "feature", "profile", "presentation", "ProfileViewModelFactory.kt")
P_VM = os.path.join(PKG, "feature", "profile", "presentation", "ProfileViewModel.kt")
P_SCREEN = os.path.join(PKG, "feature", "profile", "presentation", "ProfileScreen.kt")
APP = os.path.join(PKG, "AlumniConnectApp.kt")
ROUTES = os.path.join(PKG, "core", "navigation", "AppRoutes.kt")
NAVHOST = os.path.join(PKG, "core", "navigation", "AppNavHost.kt")
ACCOUNT_BTN = os.path.join(PKG, "feature", "account", "presentation", "AccountTopBarButton.kt")

REQUIRED = ["settings.gradle.kts", os.path.join("app", "build.gradle.kts"), SD_UI, SD_NAV, P_DEPS,
            P_NAV, P_FACTORY, P_VM, P_SCREEN, APP, ROUTES, NAVHOST, ACCOUNT_BTN]

IMP = "import com.example.alumni_connect_ai_redesign."


class Fail(Exception):
    pass


def show(label, text):
    lines = text.strip().splitlines()
    print("    matched [%s]: %s%s" % (label, lines[0][:110] if lines else "", " ..." if len(lines) > 1 else ""))


def rep(src, anchor, new, label):
    n = src.count(anchor)
    if n != 1:
        raise Fail("anchor '%s' found %d times (expected 1)" % (label, n))
    show(label, anchor)
    return src.replace(anchor, new, 1)


def before(src, anchor, block, label):
    return rep(src, anchor, block + anchor, label)


def after(src, anchor, block, label):
    return rep(src, anchor, anchor + block, label)


def read(root, rel):
    with open(os.path.join(root, rel), encoding="utf-8", newline="") as f:
        return f.read().replace("\r\n", "\n")


# ------------------------------------------------------------ part A

def edit_sd_ui(t):
    if "onOpenAccount" in t:
        return t, False
    t = after(t, "import com.example.alumni_connect_ai_redesign.R\n",
              IMP + "feature.account.presentation.AccountTopBarButton\n", "SD import")
    # Route: signature + call into Screen
    t = rep(t,
            "    onOpenProfile: () -> Unit,\n    onSelectTab: (AppTab) -> Unit\n) {\n    val state by",
            "    onOpenProfile: () -> Unit,\n    onSelectTab: (AppTab) -> Unit,\n"
            "    onOpenAccount: () -> Unit = {}\n) {\n    val state by",
            "SD Route signature")
    t = rep(t,
            "        onOpenProfile = onOpenProfile,\n        onSelectTab = onSelectTab\n    )",
            "        onOpenProfile = onOpenProfile,\n        onSelectTab = onSelectTab,\n"
            "        onOpenAccount = onOpenAccount\n    )",
            "SD Route -> Screen call")
    # Screen: signature + call into header
    t = rep(t,
            "    onOpenProfile: () -> Unit,\n    onSelectTab: (AppTab) -> Unit\n) {\n    val palette",
            "    onOpenProfile: () -> Unit,\n    onSelectTab: (AppTab) -> Unit,\n"
            "    onOpenAccount: () -> Unit = {}\n) {\n    val palette",
            "SD Screen signature")
    t = rep(t,
            "            onOpenNotifications = onOpenNotifications,\n            onOpenProfile = onOpenProfile\n        )",
            "            onOpenNotifications = onOpenNotifications,\n            onOpenProfile = onOpenProfile,\n"
            "            onOpenAccount = onOpenAccount\n        )",
            "SD Screen -> Header call")
    # Header: signature + button before the bell
    t = rep(t,
            "    onOpenNotifications: () -> Unit,\n    onOpenProfile: () -> Unit\n) {\n    val palette = LocalAppPalette.current\n\n    Row(",
            "    onOpenNotifications: () -> Unit,\n    onOpenProfile: () -> Unit,\n"
            "    onOpenAccount: () -> Unit\n) {\n    val palette = LocalAppPalette.current\n\n    Row(",
            "SD Header signature")
    t = before(t,
               "        Box(\n            modifier = Modifier\n                .size(36.dp)\n"
               "                .clip(CircleShape)\n                .clickable(role = Role.Button, onClick = onOpenNotifications),",
               "        AccountTopBarButton(onClick = onOpenAccount)\n\n",
               "SD Header bell")
    return t, True


def edit_sd_nav(t):
    if "ACCOUNT_ACTIONS" in t:
        return t, False
    t = rep(t,
            "            onOpenProfile = { navController.navigateToTab(AppTab.PROFILE) },\n"
            "            onSelectTab = { tab -> navController.navigateToTab(tab) }\n",
            "            onOpenProfile = { navController.navigateToTab(AppTab.PROFILE) },\n"
            "            onSelectTab = { tab -> navController.navigateToTab(tab) },\n"
            "            onOpenAccount = { navController.navigate(AppRoutes.ACCOUNT_ACTIONS) }\n",
            "SD nav call")
    return t, True


# ------------------------------------------------------------ part B

def edit_deps(t):
    if "studentDashboardRepository" in t:
        return t, False
    t = after(t, "import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository\n",
              IMP + "domain.repository.StudentDashboardRepository\n", "deps import")
    t = rep(t, "    val profileRepository: ProfileRepository\n)",
            "    val profileRepository: ProfileRepository,\n"
            "    /** اختياري: أرقام لوحة الطالب على «ملفي» لهوية الطالب. */\n"
            "    val studentDashboardRepository: StudentDashboardRepository? = null\n)",
            "deps class")
    return t, True


def edit_app(t):
    if "ProfileFeatureDependencies(\n            profileRepository = container.profileRepository," in t:
        return t, False
    t = rep(t,
            "ProfileFeatureDependencies(profileRepository = container.profileRepository)",
            "ProfileFeatureDependencies(\n            profileRepository = container.profileRepository,\n"
            "            studentDashboardRepository = container.studentDashboardRepository\n        )",
            "App deps call")
    return t, True


def edit_pnav(t):
    if "dependencies.studentDashboardRepository" in t:
        return t, False
    t = rep(t,
            "ProfileViewModelFactory(profileRepository = dependencies.profileRepository)",
            "ProfileViewModelFactory(\n                profileRepository = dependencies.profileRepository,\n"
            "                studentDashboardRepository = dependencies.studentDashboardRepository\n            )",
            "ProfileNavigation factory")
    return t, True


def edit_factory(t):
    if "studentDashboardRepository" in t:
        return t, False
    t = after(t, "import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository\n",
              IMP + "domain.repository.StudentDashboardRepository\n", "factory import")
    t = rep(t, "    private val profileRepository: ProfileRepository\n)",
            "    private val profileRepository: ProfileRepository,\n"
            "    private val studentDashboardRepository: StudentDashboardRepository? = null\n)",
            "factory ctor")
    t = rep(t, "ProfileViewModel(profileRepository = profileRepository) as T",
            "ProfileViewModel(\n            profileRepository = profileRepository,\n"
            "            studentDashboardRepository = studentDashboardRepository\n        ) as T",
            "factory create")
    return t, True


def edit_vm(t):
    if "studentDashboardRepository" in t:
        return t, False
    if "studentSummary" not in t:
        raise Fail("ProfileViewModel has no studentSummary: run apply_profile_locked first")
    t = after(t, "import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository\n",
              IMP + "domain.repository.StudentDashboardRepository\n", "VM import repo")
    t = after(t, "import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile\n",
              IMP + "domain.model.StudentDashboard\n", "VM import model")
    t = rep(t, "    val studentSummary: StudentProfileSummary? = null\n) {",
            "    val studentSummary: StudentProfileSummary? = null,\n"
            "    /** أرقام لوحة الطالب (اختيارية). */\n"
            "    val studentDashboard: StudentDashboard? = null\n) {",
            "VM state")
    t = rep(t, "class ProfileViewModel(\n    private val profileRepository: ProfileRepository\n) : ViewModel() {",
            "class ProfileViewModel(\n    private val profileRepository: ProfileRepository,\n"
            "    private val studentDashboardRepository: StudentDashboardRepository? = null\n) : ViewModel() {",
            "VM ctor")
    t = rep(t,
            "                            is AppResult.Success -> mutableState.update {\n"
            "                                it.copy(isLoading = false, profile = null, studentSummary = summary.value, error = null)\n"
            "                            }\n",
            "                            is AppResult.Success -> {\n"
            "                                // أرقام اللوحة اختيارية: لو فشلت بنعرض الملخص من غيرها (مش خطأ).\n"
            "                                val dashboard = when (val d = studentDashboardRepository?.loadDashboard()) {\n"
            "                                    is AppResult.Success -> d.value\n"
            "                                    else -> null\n"
            "                                }\n"
            "                                mutableState.update {\n"
            "                                    it.copy(\n"
            "                                        isLoading = false,\n"
            "                                        profile = null,\n"
            "                                        studentSummary = summary.value,\n"
            "                                        studentDashboard = dashboard,\n"
            "                                        error = null\n"
            "                                    )\n"
            "                                }\n"
            "                            }\n",
            "VM student branch")
    return t, True


STATS_BLOCK = '''

/** رقمين من لوحة الطالب (نفس عناوين التبويب الرئيسي): فرص جديدة وتسجيلات التدريب. */
@Composable
private fun StudentStatsRow(dashboard: StudentDashboard) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.line, shape)
    ) {
        StudentStatCell(
            value = dashboard.newOpportunities.toString(),
            label = appString(R.string.sd_stat_opportunities),
            modifier = Modifier.weight(1f)
        )
        StudentStatCell(
            value = dashboard.trainingRegistrations.toString(),
            label = appString(R.string.sd_stat_registrations),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StudentStatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Column(modifier = modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = palette.ink
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}
'''


def edit_screen(t):
    if "StudentStatsRow" in t:
        return t, False
    if "StudentProfileContent" not in t:
        raise Fail("ProfileScreen has no StudentProfileContent: run apply_profile_locked first")
    t = after(t, "import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile\n",
              IMP + "domain.model.StudentDashboard\n", "Screen import")
    t = rep(t, "                    summary = state.studentSummary,\n",
            "                    summary = state.studentSummary,\n                    dashboard = state.studentDashboard,\n",
            "Screen branch call")
    t = rep(t, "    summary: StudentProfileSummary,\n    onOpenAcademic: () -> Unit,",
            "    summary: StudentProfileSummary,\n    dashboard: StudentDashboard?,\n    onOpenAcademic: () -> Unit,",
            "Screen content signature")
    t = before(t, "        AppBanner(\n            text = appString(R.string.sd_banner_tools),",
               "        if (dashboard != null) {\n            StudentStatsRow(dashboard = dashboard)\n        }\n\n",
               "Screen banner")
    return t.rstrip("\n") + "\n" + STATS_BLOCK, True


EDITS = [
    (SD_UI, edit_sd_ui), (SD_NAV, edit_sd_nav),
    (P_DEPS, edit_deps), (APP, edit_app), (P_NAV, edit_pnav),
    (P_FACTORY, edit_factory), (P_VM, edit_vm), (P_SCREEN, edit_screen),
]


def main():
    root = os.path.abspath(sys.argv[1] if len(sys.argv) > 1 else DEFAULT_ROOT)
    missing = [p for p in REQUIRED if not os.path.isfile(os.path.join(root, p))]
    if missing:
        print("ROOT looks wrong or the account bundle is not applied, nothing touched:", root)
        for p in missing:
            print("  missing:", p)
        return 2
    print("ROOT:", root)
    try:
        if "ACCOUNT_ACTIONS" not in read(root, ROUTES):
            raise Fail("AppRoutes has no ACCOUNT_ACTIONS (apply the account bundle first)")
        if "accountActionsDestination(" not in read(root, NAVHOST):
            raise Fail("AppNavHost does not register accountActionsDestination (apply the account bundle first)")
    except Fail as e:
        print("FAILED:", e)
        print("nothing was modified")
        return 2

    results = []
    try:
        for rel, fn in EDITS:
            print("-", rel)
            with open(os.path.join(root, rel), encoding="utf-8", newline="") as f:
                raw = f.read()
            crlf = "\r\n" in raw
            new, changed = fn(raw.replace("\r\n", "\n"))
            if not changed:
                print("    already applied")
                continue
            results.append((rel, raw, new.replace("\n", "\r\n") if crlf else new))
    except Fail as e:
        print("FAILED:", e)
        print("nothing was modified")
        return 2

    if not results:
        print("nothing to do: already applied")
        return 0

    backup = os.path.join(root, ".apply_student_account_backup-" + time.strftime("%Y%m%d-%H%M%S"))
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
