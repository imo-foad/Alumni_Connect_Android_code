#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
apply_smoke_fix.txt — يصلّح نداء `AppNavHost` جوه `ScreenSmokeTest.kt` عشان
الـandroidTest يترجم من جديد.

المشكلة: `AppNavHost` بقى بياخد `credentialsDependencies` (وبعده
`accountDependencies` بعد باتش شاشة الحساب)، و`ScreenSmokeTest` لسه بينادي
الدالة بالباراميترات القديمة، فالكومبايل بيفشل بـ:

    No value passed for parameter 'credentialsDependencies'
    No value passed for parameter 'accountDependencies'

اللي بيعمله السكربت:
  1. يقرا توقيع `AppNavHost` الحقيقي من الريبو ويعرف الباراميترات الناقصة.
  2. يتأكد إن الحاجات اللي هيمرّرها موجودة فعلاً: `container.credentialsRepository`،
     `container.projectsRepository`، `container.sessionRepository`، وإن
     `CredentialsFeatureDependencies` و`AccountFeatureDependencies` فيهم نفس
     الحقول دي.
  3. يضيف الاستيراد الناقص + السطر الناقص جوه نداء `SmokeGraph`، بنفس القيم اللي
     `AlumniConnectApp` بيستخدمها (نفس الـcontainer، من غير أي fake جديد).
  4. أي مرساة ناقصة = طباعة ٣٠ سطر حول نداء `AppNavHost` وخروج بكود 2 من غير
     أي كتابة.
  5. آمن للتشغيل أكثر من مرة، وباك أب `.bak-smoke-fix` قبل أي تعديل.

مفيش أي تعديل على كود الإنتاج ولا على ملفات الـsweep — التعديل في
`ScreenSmokeTest.kt` بس.

الاستخدام:
    python3 apply_smoke_fix.txt [ROOT]

ROOT الافتراضي: /home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2
"""

import os
import shutil
import sys

ROOT_DEFAULT = "/home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2"
PACKAGE = "com.example.alumni_connect_ai_redesign"
PKG_PATH = PACKAGE.replace(".", "/")

SMOKE_REL = "app/src/androidTest/java/%s/ScreenSmokeTest.kt" % PKG_PATH
NAV_REL = "app/src/main/java/%s/core/navigation/AppNavHost.kt" % PKG_PATH
CONTAINER_REL = "app/src/main/java/%s/core/di/AppContainer.kt" % PKG_PATH
CRED_REL = "app/src/main/java/%s/feature/credentials/di/CredentialsFeatureDependencies.kt" % PKG_PATH
ACCOUNT_REL = "app/src/main/java/%s/feature/account/di/AccountFeatureDependencies.kt" % PKG_PATH

BACKUP_SUFFIX = ".bak-smoke-fix"
CONTEXT_LINES = 30

# مراسي المحتوى (كل واحدة لازم تكون موجودة مرة واحدة بالظبط)
ANCHOR_IMPORT = (
    "import com.example.alumni_connect_ai_redesign.feature.admin.di.AdminFeatureDependencies"
)
ANCHOR_ACADEMIC = (
    "        academicDependencies = AcademicFeatureDependencies(container.academicRepository),"
)
ANCHOR_NAV = "        navController = navController,"
CALL_MARKER = "AppNavHost("

IMPORT_ACCOUNT = (
    "import com.example.alumni_connect_ai_redesign.feature.account.di.AccountFeatureDependencies"
)
IMPORT_CREDENTIALS = (
    "import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies"
)

ARG_CREDENTIALS = """        credentialsDependencies = CredentialsFeatureDependencies(
            credentialsRepository = container.credentialsRepository,
            projectsRepository = container.projectsRepository
        ),"""

ARG_ACCOUNT = (
    "        accountDependencies = "
    "AccountFeatureDependencies(sessionRepository = container.sessionRepository),"
)


def fail(message):
    print("")
    print("✗ " + message)
    sys.exit(2)


def ok(message):
    print("  ✓ " + message)


def read(path, what):
    if not os.path.isfile(path):
        fail("مش لاقي %s: %s" % (what, path))
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def resolve_root():
    if len(sys.argv) > 1:
        return os.path.abspath(os.path.expanduser(sys.argv[1]))
    return ROOT_DEFAULT


def check_root(root):
    if not os.path.isdir(root):
        fail("ROOT مش موجود: %s" % root)
    missing = [
        rel
        for rel in ("app/build.gradle.kts", "gradlew", NAV_REL, SMOKE_REL)
        if not os.path.exists(os.path.join(root, rel))
    ]
    if missing:
        print("")
        print("✗ المسار ده مش مشروع Alumni_Connect_AI_redesign (أو ناقص منه):")
        for rel in missing:
            print("    - " + rel)
        print("")
        print("  شغّل السكربت من جذر المشروع أو اكتب المسار: "
              "python3 apply_smoke_fix.txt /path/to/Alumni_Connect_AI_redesign2")
        sys.exit(2)


def context_dump(text, reason, loose=None):
    """يطبع ٣٠ سطر حول نداء AppNavHost، وده اللي بيحصل لما شكل الكود يختلف."""
    print("")
    print("✗ " + reason)
    lines = text.split("\n")
    index = next((i for i, line in enumerate(lines) if CALL_MARKER in line), None)
    if index is None:
        print("")
        print("  كمان مش لاقي نداء '%s' خالص في الملف." % CALL_MARKER)
        print("  الملف الحالي: %d سطر. ابعته زي ما هو وأنا أظبط السكربت عليه." % len(lines))
        sys.exit(2)
    half = CONTEXT_LINES // 2
    start = max(0, index - half)
    end = min(len(lines), index + half + 1)
    print("")
    print("  نداء AppNavHost في السطر %d. الـ%d سطر حواليه (من %d لـ%d):"
          % (index + 1, end - start, start + 1, end))
    print("  " + "-" * 66)
    for offset in range(start, end):
        print("%5d | %s" % (offset + 1, lines[offset]))
    print("  " + "-" * 66)
    if loose:
        found = next((i for i, line in enumerate(lines) if loose in line), None)
        if found is not None and not (start <= found < end):
            low = max(0, found - 6)
            high = min(len(lines), found + 7)
            print("")
            print("  وأول ظهور لـ'%s' في السطر %d:" % (loose, found + 1))
            print("  " + "-" * 66)
            for offset in range(low, high):
                print("%5d | %s" % (offset + 1, lines[offset]))
            print("  " + "-" * 66)
    print("")
    print("  مفيش أي ملف اتغيّر.")
    sys.exit(2)


def require_once(text, needle, what, loose):
    count = text.count(needle)
    if count != 1:
        context_dump(
            text,
            "مرساة %s المفروض تظهر مرة واحدة، ظهرت %d مرة." % (what, count),
            loose=loose,
        )
    return count


def main():
    root = resolve_root()
    check_root(root)
    print("")
    print("— فحص المشروع —")
    ok("ROOT: %s" % root)

    smoke_path = os.path.join(root, SMOKE_REL)
    nav_path = os.path.join(root, NAV_REL)
    smoke = read(smoke_path, "ScreenSmokeTest.kt")
    nav = read(nav_path, "AppNavHost.kt")

    # ------------------------------------------------------------------
    # ١) إيه اللي AppNavHost بيطلبه فعلاً في النسخة اللي على الجهاز
    # ------------------------------------------------------------------
    print("")
    print("— توقيع AppNavHost —")
    needs_credentials = "credentialsDependencies:" in nav
    needs_account = "accountDependencies:" in nav
    ok("credentialsDependencies: %s" % ("مطلوب" if needs_credentials else "مش موجود"))
    ok("accountDependencies: %s" % ("مطلوب" if needs_account else "مش موجود"))

    if not needs_credentials:
        fail(
            "AppNavHost مش بياخد credentialsDependencies خالص، يعني الخطأ اللي بنصلّحه "
            "مش من النسخة دي. ابعته زي ما هو."
        )

    # ------------------------------------------------------------------
    # ٢) الحاجات اللي هنمرّرها لازم تكون موجودة
    # ------------------------------------------------------------------
    print("")
    print("— فحص الاعتماديات اللي هنمرّرها —")
    container = read(os.path.join(root, CONTAINER_REL), "AppContainer.kt")
    for prop in ("credentialsRepository", "projectsRepository", "sessionRepository"):
        if ("val %s:" % prop) not in container and ("override val %s:" % prop) not in container:
            fail("AppContainer مفيش فيه '%s'، فمش هنقدر نمرّره." % prop)
        ok("container.%s موجود" % prop)

    credentials = read(os.path.join(root, CRED_REL), "CredentialsFeatureDependencies.kt")
    for field in ("credentialsRepository", "projectsRepository"):
        if field not in credentials:
            fail("CredentialsFeatureDependencies مفيش فيه حقل '%s'." % field)
    ok("CredentialsFeatureDependencies(credentialsRepository, projectsRepository)")

    if needs_account:
        account = read(os.path.join(root, ACCOUNT_REL), "AccountFeatureDependencies.kt")
        if "sessionRepository" not in account:
            fail("AccountFeatureDependencies مفيش فيه حقل 'sessionRepository'.")
        ok("AccountFeatureDependencies(sessionRepository)")

    # ------------------------------------------------------------------
    # ٣) إيه الناقص في ScreenSmokeTest
    # ------------------------------------------------------------------
    print("")
    print("— نداء SmokeGraph —")
    have_credentials = "credentialsDependencies =" in smoke
    have_account = "accountDependencies =" in smoke
    add_import_credentials = IMPORT_CREDENTIALS not in smoke
    add_import_account = needs_account and IMPORT_ACCOUNT not in smoke

    todo = []
    if not have_credentials:
        todo.append("credentialsDependencies")
    if needs_account and not have_account:
        todo.append("accountDependencies")

    if not todo and not add_import_credentials and not add_import_account:
        print("")
        print("  = ScreenSmokeTest.kt مصلّح بالفعل (%d سطر)، مفيش أي تعديل." % len(smoke.split("\n")))
        print("")
        print("الخطوة الجاية: ./gradlew :app:compileDebugAndroidTestKotlin")
        return 0

    # المراسي — كلها قبل أي كتابة
    require_once(smoke, ANCHOR_IMPORT, "الاستيرادات", "feature.admin.di")
    require_once(smoke, ANCHOR_ACADEMIC, "سطر academicDependencies", "academicDependencies")
    require_once(smoke, ANCHOR_NAV, "سطر navController", "navController =")

    updated = smoke
    applied = []

    # الاستيرادات
    if add_import_credentials or add_import_account:
        lines = [IMPORT_CREDENTIALS] if add_import_credentials else []
        if add_import_account:
            lines.append(IMPORT_ACCOUNT)
        updated = updated.replace(
            ANCHOR_IMPORT, ANCHOR_IMPORT + "\n" + "\n".join(lines), 1
        )
        applied.append(("استيراد", ANCHOR_IMPORT, lines))

    # credentialsDependencies بعد academicDependencies
    if not have_credentials:
        updated = updated.replace(
            ANCHOR_ACADEMIC, ANCHOR_ACADEMIC + "\n" + ARG_CREDENTIALS, 1
        )
        applied.append(("باراميتر", ANCHOR_ACADEMIC, ARG_CREDENTIALS.split("\n")))

    # accountDependencies قبل navController
    if needs_account and not have_account:
        updated = updated.replace(
            ANCHOR_NAV, ARG_ACCOUNT + "\n" + ANCHOR_NAV, 1
        )
        applied.append(("باراميتر", ANCHOR_NAV, [ARG_ACCOUNT]))

    # فحص أخير: كل سطر مطلوب موجود فعلاً بعد التعديل
    for name in todo:
        if ("%s =" % name) not in updated:
            context_dump(smoke, "التعديل متمّش لـ%s، مش هكتب حاجة." % name)

    print("")
    print("— اللي هيتكتب —")
    for kind, anchor, inserted in applied:
        print("  %s بعد: %s" % (kind, anchor.strip()))
        for line in inserted:
            print("      + " + line)

    backup = smoke_path + BACKUP_SUFFIX
    shutil.copy2(smoke_path, backup)
    with open(smoke_path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(updated)

    print("")
    print("— الخلاصة —")
    print("  اتعدّل: %s" % smoke_path)
    print("  باك أب: %s" % os.path.basename(backup))
    print("  باراميترات اتضافت: %s" % (", ".join(todo) if todo else "لا شيء"))
    print("  استيرادات اتضافت: %s"
          % (", ".join(
              [n for n, f in (("CredentialsFeatureDependencies", add_import_credentials),
                              ("AccountFeatureDependencies", add_import_account)) if f]
          ) or "لا شيء"))
    print("")
    print("الخطوة الجاية:")
    print("  ./gradlew :app:compileDebugAndroidTestKotlin")
    print("")
    print("ملاحظة: السكربت ده مبيعملش build — بيصلّح الكود بس.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
