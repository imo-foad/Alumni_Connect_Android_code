#!/usr/bin/env python3
"""
Round 33d: the file picker finds no ActivityResultRegistryOwner. Run from the project root, after 33c:
    python3 round33d_picker_owner.py
Root cause (from his logcat + code): AppLocalization replaces LocalContext with
context.createConfigurationContext(...), a NEW context that is not a wrapper around the Activity,
so walking the context chain from LocalContext never reaches the Activity. Fix: AppLocalization
captures the owner from the ORIGINAL context and provides it through a CompositionLocal;
the CV and community pickers read it from there.
Idempotent. Static edit only: NOT compiled, NOT tested. No new dependency, no manifest change.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
if not os.path.exists(MAIN + "/core/platform/ActivityOwner.kt"):
    sys.exit("run this from the project root (the folder that contains app/)")
changed = []


def patch(path, marker, pairs):
    text = open(path, encoding="utf-8").read()
    if marker in text:
        print("already  " + path)
        return
    for old, new in pairs:
        if old not in text:
            sys.exit("PATCH FAILED: anchor not found in " + path + ":\n" + old)
        text = text.replace(old, new, 1)
    open(path, "w", encoding="utf-8").write(text)
    changed.append(path)
    print("patched  " + path)


OWNER = MAIN + "/core/platform/ActivityOwner.kt"
patch(OWNER, "LocalHostRegistryOwner", [
    ("import androidx.activity.result.ActivityResultRegistryOwner\n",
     "import androidx.activity.result.ActivityResultRegistryOwner\n"
     "import androidx.compose.runtime.Composable\n"
     "import androidx.compose.runtime.compositionLocalOf\n"
     "import androidx.compose.ui.platform.LocalContext\n"),
    ("fun Context.findActivityResultRegistryOwner(): ActivityResultRegistryOwner? {",
     "/**\n * The Activity's registry owner, captured by AppLocalization from the original context\n"
     " * (LocalContext there is a configuration context that no longer leads back to the Activity).\n */\n"
     "val LocalHostRegistryOwner = compositionLocalOf<ActivityResultRegistryOwner?> { null }\n\n"
     "/** Registry owner for pickers: the captured host first, then the context chain. */\n"
     "@Composable\n"
     "fun rememberActivityResultRegistryOwner(): ActivityResultRegistryOwner? {\n"
     "    val host = LocalHostRegistryOwner.current\n"
     "    val context = LocalContext.current\n"
     "    return host ?: context.findActivityResultRegistryOwner()\n"
     "}\n\n"
     "fun Context.findActivityResultRegistryOwner(): ActivityResultRegistryOwner? {")])

patch(MAIN + "/core/localization/AppLocalization.kt", "LocalHostRegistryOwner", [
    ("import androidx.compose.ui.unit.LayoutDirection\n",
     "import androidx.compose.ui.unit.LayoutDirection\n"
     "import com.example.alumni_connect_ai_redesign.core.platform.LocalHostRegistryOwner\n"
     "import com.example.alumni_connect_ai_redesign.core.platform.findActivityResultRegistryOwner\n"),
    ("    val configuration = LocalConfiguration.current\n\n    val localizedContext = remember(context, configuration, language) {\n        createLocalizedContext(context, configuration, language)\n    }\n\n    CompositionLocalProvider(\n        LocalContext provides localizedContext,\n",
     "    val configuration = LocalConfiguration.current\n    val outerOwner = LocalHostRegistryOwner.current\n\n"
     "    val localizedContext = remember(context, configuration, language) {\n        createLocalizedContext(context, configuration, language)\n    }\n"
     "    // Must come from the ORIGINAL context: the localized one is detached from the Activity.\n"
     "    val hostOwner = remember(context, outerOwner) { context.findActivityResultRegistryOwner() ?: outerOwner }\n\n"
     "    CompositionLocalProvider(\n        LocalContext provides localizedContext,\n        LocalHostRegistryOwner provides hostOwner,\n")])

IMPORT_OLD = "import com.example.alumni_connect_ai_redesign.core.platform.findActivityResultRegistryOwner\n"
IMPORT_NEW = "import com.example.alumni_connect_ai_redesign.core.platform.rememberActivityResultRegistryOwner\n"
for rel in ("/feature/cv/presentation/CvFilesScreen.kt", "/feature/community/presentation/CreatePostScreen.kt"):
    patch(MAIN + rel, "rememberActivityResultRegistryOwner", [
        (IMPORT_OLD, IMPORT_NEW),
        ("    val registryOwner = remember(context) { context.findActivityResultRegistryOwner() }\n",
         "    val registryOwner = rememberActivityResultRegistryOwner()\n")])

print("")
print("Done. %d file(s) patched. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
print("  ./gradlew :app:installDebug --no-configuration-cache 2>&1 | grep -E '^e:|BUILD|FAILED' | head")
print("Then tap upload: the system file picker should open. Check: adb logcat -d -s CvPicker CvReader | tail -20")
