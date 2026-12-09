#!/usr/bin/env python3
"""apply_student_locked_rows — صفوف «ملفي» المقفولة للطالب تبقى قابلة للّمس (حاضرة في الشجرة).

الوضع قبل: apply_profile_locked رسم الصفوف الستة المقفولة (الملف المهني، المهارات،
المسار الوظيفي، الإنجازات، رؤى مهنية، سيري الذاتية) بـ AppListRow من غير onClick، يعني
مفيش clickable ولا Role.Button في شجرة الدلالات: العنصر مرسوم بس مش «صف» ممكن
الوصول له باللمس. الخريج صفوفه كلها clickable فبتتلقى.

التعديل (ProfileScreen.kt بس، مسار الخريج ما بيتغيّرش): StudentLockedRow بياخد onClick
بيعرض Toast قصير بسطر السبب (profile_locked_reason) ومبيفتحش أي شاشة خريج.
مفيش تعديل في app/src/androidTest.

الاستخدام:  python3 apply_student_locked_rows.py [ROOT]
شرط مسبق: apply_profile_locked اتطبّق. Idempotent، exit 0 = تمام، 2 = فشل ومفيش ملف اتعدّل.
"""
import os
import sys
import time

DEFAULT_ROOT = "/home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2"
SCREEN = os.path.join("app", "src", "main", "java", "com", "example", "alumni_connect_ai_redesign",
                      "feature", "profile", "presentation", "ProfileScreen.kt")
REQUIRED = ["settings.gradle.kts", os.path.join("app", "build.gradle.kts"), SCREEN]


class Fail(Exception):
    pass


def rep(src, anchor, new, label):
    n = src.count(anchor)
    if n != 1:
        raise Fail("anchor '%s' found %d times (expected 1)" % (label, n))
    lines = anchor.strip().splitlines()
    print("    matched [%s]: %s%s" % (label, lines[0][:100], " ..." if len(lines) > 1 else ""))
    return src.replace(anchor, new, 1)


OLD_FN = '''private fun StudentLockedRow(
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
}'''

NEW_FN = '''private fun StudentLockedRow(
    title: String,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val reason = appString(R.string.profile_locked_reason)

    AppListRow(
        title = title,
        subtitle = reason,
        modifier = Modifier.alpha(0.6f),
        leading = { ProfileTile(icon = R.drawable.ic_lock) },
        showDivider = showDivider,
        // صف مقفول لكن قابل للّمس: بيقول السبب ومبيفتحش أي شاشة خريج.
        onClick = { Toast.makeText(context, reason, Toast.LENGTH_SHORT).show() }
    )
}'''


def edit(t):
    if "Toast.makeText(context, reason" in t:
        return t, False
    if "StudentLockedRow" not in t:
        raise Fail("ProfileScreen has no StudentLockedRow: run apply_profile_locked first")
    if "import android.widget.Toast\n" not in t:
        t = rep(t, "import androidx.compose.foundation.background\n",
                "import android.widget.Toast\nimport androidx.compose.foundation.background\n", "import Toast")
    if "import androidx.compose.ui.platform.LocalContext\n" not in t:
        t = rep(t, "import androidx.compose.ui.draw.alpha\n",
                "import androidx.compose.ui.draw.alpha\nimport androidx.compose.ui.platform.LocalContext\n",
                "import LocalContext")
    t = rep(t, OLD_FN, NEW_FN, "StudentLockedRow")
    return t, True


def main():
    root = os.path.abspath(sys.argv[1] if len(sys.argv) > 1 else DEFAULT_ROOT)
    missing = [p for p in REQUIRED if not os.path.isfile(os.path.join(root, p))]
    if missing:
        print("ROOT looks wrong, nothing touched:", root)
        for p in missing:
            print("  missing:", p)
        return 2
    print("ROOT:", root)
    print("-", SCREEN)
    path = os.path.join(root, SCREEN)
    with open(path, encoding="utf-8", newline="") as f:
        raw = f.read()
    crlf = "\r\n" in raw
    try:
        new, changed = edit(raw.replace("\r\n", "\n"))
    except Fail as e:
        print("FAILED:", e)
        print("nothing was modified")
        return 2
    if not changed:
        print("nothing to do: already applied")
        return 0
    if crlf:
        new = new.replace("\n", "\r\n")
    backup = os.path.join(root, ".apply_student_locked_rows_backup-" + time.strftime("%Y%m%d-%H%M%S"), SCREEN)
    os.makedirs(os.path.dirname(backup), exist_ok=True)
    with open(backup, "w", encoding="utf-8", newline="") as f:
        f.write(raw)
    with open(path, "w", encoding="utf-8", newline="") as f:
        f.write(new)
    print("patched:", SCREEN)
    print("backup:", backup)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
