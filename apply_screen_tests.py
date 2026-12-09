#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
apply_screen_tests.txt — يكتب حزمة اختبارات Compose UI اللي بتلف على كل شاشات
التطبيق بالدور (طالب، إدارة، شركة، هيئة تدريس، خريج) وتقولك الشاشة اللي بايظة.

الاستخدام:
    python3 apply_screen_tests.txt [ROOT]

ROOT الافتراضي: /home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2

اللي بيعمله بالترتيب:
  1. يتأكد إن ROOT هو مشروع Alumni_Connect_AI_redesign الصح، وإلا يخرج بكود 2
     من غير ما يلمس أي ملف.
  2. يتأكد إن كل رمز بيستخدمه التست موجود فعلاً في الريبو: كل مفاتيح R.string
     (في values وvalues-ar)، ودوال تسجيل الوجهات في AppNavHost، واعتماديات
     التست في build.gradle.kts. أي مرساة ناقصة = خروج بكود 2 وطباعة الناقص.
  3. يكتب ٦ ملفات Kotlin في app/src/androidTest/java/.../sweep/.
     أي ملف موجود بمحتوى مختلف بيتعملّه باك أب (.bak-screen-tests) قبل الكتابة.
  4. آمن للتشغيل أكثر من مرة: الملفات المطابقة بتتخطى من غير ما تتلمس.

مفيش أي تعديل على كود الإنتاج: التست بيمطابق النصوص والـcontentDescription
الموجودة أصلاً، فمش محتاج testTag ولا أي سطر جديد في app/src/main.
"""

import os
import re
import shutil
import sys

ROOT_DEFAULT = "/home/mohamed/Kotlin_Project/Alumni_Connect_AI_redesign2"
PACKAGE = "com.example.alumni_connect_ai_redesign"
PACKAGE_PATH = PACKAGE.replace(".", "/")
MAIN = "app/src/main/java/" + PACKAGE_PATH
TESTS_REL = "app/src/androidTest/java/" + PACKAGE_PATH + "/sweep"
BACKUP_SUFFIX = ".bak-screen-tests"

REQUIRED_PATHS = [
    ("app/build.gradle.kts", "ملف بناء وحدة التطبيق"),
    ("gradlew", "سكربت Gradle"),
    (MAIN + "/MainActivity.kt", "نشاط التطبيق الوحيد"),
    (MAIN + "/core/navigation/AppNavHost.kt", "الرسم البياني للتنقّل"),
    ("app/src/main/res/values/strings.xml", "النصوص الإنجليزية"),
    ("app/src/main/res/values-ar/strings.xml", "النصوص العربية"),
]

# (الملف، النص المطلوب، وصفه) — كل واحدة لازم تكون موجودة حرفيًا.
ANCHORS = [
    ("app/build.gradle.kts",
     'testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"',
     "اسم الـinstrumentation runner"),
    ("app/build.gradle.kts",
     "androidTestImplementation(libs.androidx.compose.ui.test.junit4)",
     "اعتمادية Compose UI test"),
    ("app/build.gradle.kts",
     "debugImplementation(libs.androidx.compose.ui.test.manifest)",
     "manifest التست للـdebug"),
    ("app/build.gradle.kts",
     "androidTestImplementation(libs.androidx.junit)",
     "اعتمادية JUnit أندرويد"),
    ("app/build.gradle.kts",
     "androidTestImplementation(libs.androidx.espresso.core)",
     "اعتمادية Espresso (زر الرجوع)"),
    ("app/build.gradle.kts",
     'namespace = "com.example.alumni_connect_ai_redesign"',
     "namespace التطبيق"),
    (MAIN + "/MainActivity.kt",
     "class MainActivity : ComponentActivity()",
     "MainActivity"),
    (MAIN + "/feature/auth/presentation/LoginScreen.kt",
     "R.string.auth_login_action",
     "زر الدخول على شاشة تسجيل الدخول"),
    (MAIN + "/core/navigation/AppNavHost.kt", "studentDashboardDestination(", "وجهة لوحة الطالب"),
    (MAIN + "/core/navigation/AppNavHost.kt", "facultyDashboardDestination(", "وجهة لوحة هيئة التدريس"),
    (MAIN + "/core/navigation/AppNavHost.kt", "facultyAcademicDestination(", "وجهة السجل الأكاديمي للهيئة"),
    (MAIN + "/core/navigation/AppNavHost.kt", "facultyProjectsDestination(", "وجهة مشاريع التخرج"),
    (MAIN + "/core/navigation/AppNavHost.kt", "facultyProfileDestination(", "وجهة ملف هيئة التدريس"),
    (MAIN + "/core/navigation/AppNavHost.kt", "companyDestinations(", "وجهات الشركة"),
    (MAIN + "/core/navigation/AppNavHost.kt", "adminDestinations(", "وجهات الإدارة"),
    (MAIN + "/core/navigation/AppNavHost.kt", "profileDestination(", "تبويب ملفي"),
    (MAIN + "/core/navigation/AppNavHost.kt", "profileProfessionalDestination(", "الملف المهني"),
    (MAIN + "/core/navigation/AppNavHost.kt", "profileSkillsDestination(", "المهارات"),
    (MAIN + "/core/navigation/AppNavHost.kt", "profileCareerDestination(", "المسار الوظيفي"),
    (MAIN + "/core/navigation/AppNavHost.kt", "credentialsDestination(", "الإنجازات"),
    (MAIN + "/core/navigation/AppNavHost.kt", "academicDestination(", "المعلومات الأكاديمية"),
    (MAIN + "/core/navigation/AppNavHost.kt", "settingsDestination(", "الإعدادات"),
    (MAIN + "/core/navigation/AppNavHost.kt", "identitiesDestination(", "هوياتي"),
    (MAIN + "/core/navigation/AppNavHost.kt", "notificationsDestination(", "الإشعارات"),
    (MAIN + "/core/navigation/AppNavHost.kt", "activityDestination(", "نشاطي"),
    (MAIN + "/core/navigation/AppNavHost.kt", "cvFilesDestination(", "سيري الذاتية"),
    (MAIN + "/core/navigation/AppNavHost.kt", "cvSuggestionsDestination(", "اقتراحات السيرة"),
    (MAIN + "/core/navigation/AppNavHost.kt", "createPostDestination(", "إنشاء منشور"),
    (MAIN + "/core/navigation/AppNavHost.kt", "threadDestination(", "خيط المنشور"),
    (MAIN + "/core/navigation/AppNavHost.kt", "opportunityDetailDestination(", "تفاصيل الفرصة"),
    (MAIN + "/core/navigation/AppNavHost.kt", "applyDestination(", "التقديم"),
    (MAIN + "/core/navigation/AppNavHost.kt", "applicationDetailDestination(", "تفاصيل الطلب"),
    (MAIN + "/core/navigation/AppNavHost.kt", "registrationDetailDestination(", "تفاصيل التسجيل"),
    (MAIN + "/core/navigation/AppNavHost.kt", "insightsDestination(", "رؤى مهنية"),
]

FILES = {}
FILES["SweepCore.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import android.content.res.Configuration
import android.content.res.Resources
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import com.example.alumni_connect_ai_redesign.MainActivity
import com.example.alumni_connect_ai_redesign.R
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import java.io.File
import java.util.Locale

/**
 * فحص تنقّل كامل لكل دور على جهاز/محاكي حقيقي.
 *
 * الفكرة: كل تست بيدخل من شاشة الدخول الحقيقية بحساب الدور، وبعدين بيمشي على
 * الوجهة بخطوات نقر حقيقية (تبويبات، صفوف الملف، صفوف لوحة الإدارة، زر الحساب
 * في الشريط العلوي)، وبعد ما يوصل بيتأكد من ٣ حاجات:
 *
 *  1. إنه وصل فعلاً (نص مميّز للشاشة موجود) — النقر اللي مش بيعمل حاجة أو
 *     بيفتح شاشة تانية بيفشل باسم الوجهة.
 *  2. إن مفيش واجهة خطأ على الشاشة: «حدث خطأ»، «تعذّر العثور على العنصر المطلوب»،
 *     «ليس لديك صلاحية للقيام بذلك»، «إعادة المحاولة»، أو «مش مصرّح».
 *  3. إن زر الرجوع بيرجّعه للشاشة اللي جه منها (مش بيقفل التطبيق ولا بيهبط
 *     في مكان غريب).
 *
 * كل نتيجة بتتكتب في logcat بالوسم [TAG] وفي stdout وفي ملف على الجهاز، وكمان
 * كل تست بيفشل برسالته الكاملة، فتقارير الـJUnit XML بتسمّي الشاشة البايظة.
 */
object DemoAccounts {
    const val STUDENT_PHONE = "12125550100"
    const val FACULTY_EMAIL = "faculty.demo01@alumni.test"
    const val ADMIN_PHONE = "12125550130"
    const val COMPANY_EMAIL = "demo.company@alumni.local"
    const val GRADUATE_EMAIL = "graduate.demo@alumni.test"
    const val PASSWORD = "Passw0rd2026x"
}

/** نصوص التطبيق بالعربي والإنجليزي — التست بيطابق أي لغة ظهرت. */
object SweepTexts {

    private fun resourcesFor(tag: String): Resources {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(configuration).resources
    }

    private val arabic: Resources by lazy { resourcesFor("ar") }
    private val english: Resources by lazy { resourcesFor("en") }

    fun of(@StringRes id: Int): List<String> =
        listOf(arabic.getString(id), english.getString(id)).distinct()
}

/** سطر نتيجة لكل شاشة: الحالة، الدور، الشاشة، التفاصيل. */
object SweepReport {

    const val TAG = "ALUMNI_SCREEN_SWEEP"
    private const val FILE_NAME = "screen-sweep.txt"

    fun record(role: String, screen: String, status: String, detail: String) {
        val line = "$status\t$role\t$screen\t$detail"
        Log.i(TAG, line)
        println("$TAG  $line")
        runCatching {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            File(context.filesDir, FILE_NAME).appendText(line + "\n")
        }
    }
}

/** خطوة تنقّل واحدة: النقر + النص اللي لازم يظهر بعده. */
class Hop(
    /** وصف العنصر اللي بنضغطه — بيظهر في رسالة الفشل. */
    val label: String,
    /** نصوص الشاشة اللي متوقعة بعد النقر (أي واحد منها يكفي). */
    val anchors: List<String>,
    /**
     * نصوص لازم تختفي بعد النقر — بتستخدم لما عنوان الشاشة الجديدة بيساوي نص
     * موجود أصلاً على الشاشة اللي إحنا فيها (زي صف وعنوان بنفس الكلمة)، عشان
     * نقرة بايظة ما تتحسبش وصول.
     */
    val gone: List<String> = emptyList(),
    /** اختياري: العنصر مش موجود في نسخة الريبو من غير الباتش، فغيابه مش فشل. */
    val optional: Boolean = false,
    val action: () -> Boolean
)

abstract class ScreenSweepTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    protected abstract val roleLabel: String
    protected abstract val loginIdentifier: String
    protected abstract val homeAnchors: List<String>
    protected abstract val identityKindAnchors: List<String>

    protected fun t(@StringRes id: Int): List<String> = SweepTexts.of(id)

    private val errorAnchors: List<String>
        get() = t(R.string.error_title) +
            t(R.string.error_not_found) +
            t(R.string.error_forbidden) +
            t(R.string.action_retry) +
            t(R.string.admin_not_authorized_title)

    // ------------------------------------------------------------------
    // الدخول
    // ------------------------------------------------------------------

    @Before
    fun openRoleHome() {
        val loginTitle = t(R.string.auth_login_title)
        if (!waitFor(homeAnchors + loginTitle, START_TIMEOUT_MS)) {
            fail(
                screen = "login ($roleLabel)",
                status = STATUS_WRONG_SCREEN,
                detail = "مش ظهرت لا شاشة الدخول ولا لوحة الدور. اتأكد إن Supabase المحلي شغّال وإن التطبيق متثبت صح."
            )
        }
        if (isShowing(homeAnchors)) return

        signIn()

        val identities = t(R.string.identities_title)
        if (!waitFor(homeAnchors + identities, HOME_TIMEOUT_MS)) {
            fail(
                screen = "login ($roleLabel)",
                status = STATUS_WRONG_SCREEN,
                detail = "بعد الدخول بـ$loginIdentifier مظهرتش لا لوحة الدور ولا شاشة الهويات. " +
                    "غالبًا الدخول فشل (لافتة خطأ على شاشة الدخول) أو الحساب مش موثّق."
            )
        }
        if (!isShowing(homeAnchors) && isShowing(identities)) {
            if (!tap(identityKindAnchors, substring = true)) {
                fail(
                    screen = "identities ($roleLabel)",
                    status = STATUS_WRONG_SCREEN,
                    detail = "الحساب فتح شاشة الهويات ومفيش فيها هوية '${identityKindAnchors.first()}' تتفعّل."
                )
            }
            if (!waitFor(homeAnchors, HOME_TIMEOUT_MS)) {
                fail(
                    screen = "identities ($roleLabel)",
                    status = STATUS_WRONG_SCREEN,
                    detail = "تفعيل هوية '${identityKindAnchors.first()}' مفتحش لوحة الدور."
                )
            }
        }
    }

    private fun signIn() {
        val fields = allNodes(hasSetTextAction())
        if (fields.size < 2) {
            fail(
                screen = "login ($roleLabel)",
                status = STATUS_WRONG_SCREEN,
                detail = "شاشة الدخول فيها ${fields.size} حقل نص بس، المتوقع ٢ (المعرّف وكلمة المرور)."
            )
        }
        rule.onAllNodes(hasSetTextAction())[0].performTextReplacement(loginIdentifier)
        rule.onAllNodes(hasSetTextAction())[1].performTextReplacement(DemoAccounts.PASSWORD)
        runCatching { Espresso.closeSoftKeyboard() }

        if (!tap(t(R.string.auth_login_action))) {
            fail(
                screen = "login ($roleLabel)",
                status = STATUS_WRONG_SCREEN,
                detail = "زر 'دخول' مش موجود على شاشة الدخول."
            )
        }
    }

    // ------------------------------------------------------------------
    // الفحص
    // ------------------------------------------------------------------

    protected fun sweepRoot(screen: String) = runSweep(screen, checkBack = false, hops = emptyList())

    protected fun sweep(screen: String, vararg hops: Hop) = runSweep(screen, checkBack = true, hops = hops.toList())

    private fun runSweep(screen: String, checkBack: Boolean, hops: List<Hop>) {
        if (!isShowing(homeAnchors)) openRoleHome()

        for ((index, hop) in hops.withIndex()) {
            val clicked = runCatching { hop.action() }.getOrDefault(false)
            if (!clicked) {
                val detail = buildString {
                    append("تعذّر الوصول لـ'")
                    append(hop.label)
                    append("' في الخطوة ")
                    append(index + 1)
                    append(
                        if (hop.optional) {
                            " — عنصر اختياري: الشاشة دي بتتضاف بالباتش أو مش متاحة للحساب ده."
                        } else {
                            " — العنصر مش على الشاشة (قائمة فاضية، أو المحتوى ديناميكي، أو الصلاحية مش مفعّلة)."
                        }
                    )
                    val hint = skipHint()
                    if (hint.isNotEmpty()) {
                        append(' ')
                        append(hint)
                    }
                }
                skip(screen, detail)
            }
            if (!waitForArrival(hop.anchors, hop.gone, STEP_TIMEOUT_MS)) {
                // لو الشاشة فتحت على واجهة خطأ، التشخيص الصح «خطأ» مش «تنقّل بايظ».
                val shownError = findErrorUi()
                if (shownError != null) {
                    fail(
                        screen = screen,
                        status = STATUS_ERROR_CARD,
                        detail = "بعد الضغط على '${hop.label}' الشاشة فتحت بواجهة خطأ: \"$shownError\""
                    )
                }
                fail(
                    screen = screen,
                    status = STATUS_WRONG_SCREEN,
                    detail = "بعد الضغط على '${hop.label}' المتوقع كان '${hop.anchors.first()}'، " +
                        "واللي ظهر مش الشاشة المطلوبة (تنقّل بايظ أو الشاشة فتحت غير اللي المفروض)."
                )
            }
        }

        val errorText = findErrorUi()
        if (errorText != null) {
            fail(
                screen = screen,
                status = STATUS_ERROR_CARD,
                detail = "الشاشة بتعرض واجهة خطأ: \"$errorText\""
            )
        }

        if (checkBack) {
            val parentAnchors = if (hops.size >= 2) hops[hops.size - 2].anchors else homeAnchors
            val lastAnchors = hops.last().anchors
            val pressed = runCatching { Espresso.pressBack() }.isSuccess
            if (!pressed) {
                fail(
                    screen = screen,
                    status = STATUS_BACK_BROKEN,
                    detail = "زر الرجوع رمى استثناء (غالبًا التطبيق قفل أو النشاط اختفى)."
                )
            }
            val backOk = waitFor(parentAnchors, STEP_TIMEOUT_MS)
            val stillThere = isShowing(lastAnchors)
            if (!backOk || stillThere) {
                fail(
                    screen = screen,
                    status = STATUS_BACK_BROKEN,
                    detail = "بعد الرجوع المتوقع '${parentAnchors.first()}'؛ " +
                        (if (stillThere) "الشاشة الحالية لسه مكانها" else "الرجوع طلع بره الشاشة")
                )
            }
        }

        SweepReport.record(roleLabel, screen, STATUS_OK, "وصل + مفيش خطأ" + if (checkBack) " + الرجوع تمام" else "")
    }

    /** تلميح إضافي بيتحط في سبب التخطي — بيتجاوزه الدور اللي عنده حالة فاضية معروفة. */
    protected open fun skipHint(): String = ""

    // ------------------------------------------------------------------
    // أدوات الشجرة
    // ------------------------------------------------------------------

    private fun allNodes(matcher: SemanticsMatcher): List<SemanticsNode> =
        runCatching {
            rule.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false)
        }.getOrDefault(emptyList())

    private fun anyText(values: List<String>, substring: Boolean): SemanticsMatcher {
        val first = hasText(values.first(), substring)
        return values.drop(1).fold(first) { acc, value -> acc or hasText(value, substring) }
    }

    private fun anyDescription(values: List<String>): SemanticsMatcher {
        val first = hasContentDescription(values.first())
        return values.drop(1).fold(first) { acc, value -> acc or hasContentDescription(value) }
    }

    private fun screenTexts(): List<String> {
        val texts = ArrayList<String>()
        for (node in allNodes(SemanticsMatcher("أي عنصر") { true })) {
            node.config.getOrNull(SemanticsProperties.Text)?.forEach { texts.add(it.text) }
            node.config.getOrNull(SemanticsProperties.EditableText)?.let { texts.add(it.text) }
            node.config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { texts.add(it) }
        }
        return texts
    }

    protected fun isShowing(anchors: List<String>): Boolean {
        if (anchors.isEmpty()) return false
        val texts = screenTexts()
        return anchors.any { anchor -> texts.any { it == anchor } }
    }

    protected fun waitFor(anchors: List<String>, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (isShowing(anchors)) return true
            Thread.sleep(POLL_MS)
        }
        return isShowing(anchors)
    }

    protected fun waitForGone(anchors: List<String>, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (!isShowing(anchors)) return true
            Thread.sleep(POLL_MS)
        }
        return !isShowing(anchors)
    }

    private fun waitForArrival(anchors: List<String>, gone: List<String>, timeoutMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (isShowing(anchors) && (gone.isEmpty() || !isShowing(gone))) return true
            Thread.sleep(POLL_MS)
        }
        return isShowing(anchors) && (gone.isEmpty() || !isShowing(gone))
    }

    /** جزء ثابت من نص فيه مكان محجوز (زي «%1$d تعليقًا») — للمطابقة الجزئية. */
    protected fun textFragment(@StringRes id: Int): List<String> =
        t(id).map { it.replace(PLACEHOLDER, "").trim() }.filter { it.isNotEmpty() }

    /** نص واجهة الخطأ الظاهر، أو null. */
    private fun findErrorUi(): String? {
        val texts = screenTexts()
        return texts.firstOrNull { text -> errorAnchors.any { it == text } }
    }

    // ------------------------------------------------------------------
    // أدوات النقر
    // ------------------------------------------------------------------

    protected fun tap(values: List<String>, substring: Boolean = false): Boolean {
        val matcher = anyText(values, substring) and hasClickAction()
        if (allNodes(matcher).isEmpty()) return false
        val target = rule.onAllNodes(matcher)[0]
        runCatching { target.performScrollTo() }
        return runCatching { target.performClick() }.isSuccess
    }

    protected fun tapDescription(values: List<String>): Boolean {
        val matcher = anyDescription(values) and hasClickAction()
        if (allNodes(matcher).isEmpty()) return false
        val target = rule.onAllNodes(matcher)[0]
        return runCatching { target.performClick() }.isSuccess
    }

    /**
     * أول صف/كارت حقيقي في محتوى الشاشة.
     *
     * بيستبعد الشريط العلوي (أول ١٥٠dp) وشريط التبويبات (آخر ١٥٠dp) والعناصر
     * الصغيرة زي الشرائح والأيقونات، وبكده بيلاقي أول صف قائمة أو كارت.
     */
    protected fun tapFirstContentRow(): Boolean {
        val metrics = rule.activity.resources.displayMetrics
        val density = metrics.density
        val topLimit = TOP_CHROME_DP * density
        val bottomLimit = metrics.heightPixels - BOTTOM_CHROME_DP * density
        val minHeight = MIN_ROW_HEIGHT_DP * density
        val minWidth = metrics.widthPixels * MIN_ROW_WIDTH_RATIO

        val matcher = hasClickAction()
        val nodes = allNodes(matcher)
        var bestIndex = -1
        var bestTop = Float.MAX_VALUE
        nodes.forEachIndexed { index, node ->
            val bounds = node.boundsInRoot
            if (bounds.top < topLimit || bounds.bottom > bottomLimit) return@forEachIndexed
            if (bounds.height < minHeight || bounds.width < minWidth) return@forEachIndexed
            val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            if (texts.isEmpty()) return@forEachIndexed
            if (bounds.top < bestTop) {
                bestTop = bounds.top
                bestIndex = index
            }
        }
        if (bestIndex < 0) return false

        val target = rule.onAllNodes(matcher)[bestIndex]
        runCatching { target.performScrollTo() }
        return runCatching { target.performClick() }.isSuccess
    }

    /** مهلة قصيرة بين نقرتين متتاليتين لما الشاشة بتحدّث نفسها بعد الاختيار. */
    protected fun pause(millis: Long = 600L) {
        Thread.sleep(millis)
    }

    /** ضغطة على أول عنصر قابل للنقر نصه فيه واحد من [substrings] (زي زر «تعليق»). */
    protected fun tapFirstContaining(substrings: List<String>): Boolean {
        val matcher = anyText(substrings, substring = true) and hasClickAction()
        if (allNodes(matcher).isEmpty()) return false
        val target = rule.onAllNodes(matcher)[0]
        runCatching { target.performScrollTo() }
        return runCatching { target.performClick() }.isSuccess
    }

    // ------------------------------------------------------------------
    // النتائج
    // ------------------------------------------------------------------

    private fun fail(screen: String, status: String, detail: String): Nothing {
        SweepReport.record(roleLabel, screen, status, detail)
        throw AssertionError("[$roleLabel] $screen → $status: $detail")
    }

    private fun skip(screen: String, detail: String): Nothing {
        SweepReport.record(roleLabel, screen, STATUS_SKIPPED, detail)
        Assume.assumeTrue("[$roleLabel] $screen → SKIPPED: $detail", false)
        throw AssertionError("unreachable")
    }

    private companion object {
        const val STATUS_OK = "OK"
        const val STATUS_ERROR_CARD = "ERROR_CARD"
        const val STATUS_WRONG_SCREEN = "WRONG_SCREEN"
        const val STATUS_BACK_BROKEN = "BACK_BROKEN"
        const val STATUS_SKIPPED = "SKIPPED"

        private const val POLL_MS = 120L
        private const val START_TIMEOUT_MS = 30_000L
        private const val HOME_TIMEOUT_MS = 45_000L
        private const val STEP_TIMEOUT_MS = 20_000L

        private const val TOP_CHROME_DP = 150f
        private const val BOTTOM_CHROME_DP = 150f
        private const val MIN_ROW_HEIGHT_DP = 56f
        private const val MIN_ROW_WIDTH_RATIO = 0.55f

        private val PLACEHOLDER = Regex("%\\d+\\$[sd]|%[sd]")
    }
}
"""
FILES["GraduateSweepTest.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الخريج: التبويبات الخمسة، الجرس، «آخر نشاط»، وكل صفوف الملف
 * الشخصي، وتفاصيل الفرصة والتقديم وخيط المنشور واقتراحات السيرة.
 *
 * الحساب: graduate.demo@alumni.test — الدخول من شاشة الدخول الحقيقية.
 */
@RunWith(AndroidJUnit4::class)
class GraduateSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "GRADUATE"
    override val loginIdentifier: String = DemoAccounts.GRADUATE_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.home_recommendations_label)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_graduate)

    private val home get() = t(R.string.home_recommendations_label)
    private val profile get() = t(R.string.profile_section)
    private val opportunities get() = t(R.string.opp_filter) + t(R.string.opp_empty_title)
    private val community get() = t(R.string.cm_title)
    private val recommendations get() = t(R.string.recommendations_hint)

    private fun toProfile() = Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    private fun toOpportunities() = Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    private fun toCommunity() = Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }

    @Test
    fun s01_home() = sweepRoot("home — الرئيسية")

    @Test
    fun s02_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s03_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s04_tab_recommendations() = sweep(
        "recommendations — تبويب التوصيات",
        Hop("تبويب التوصيات", recommendations) { tap(t(R.string.tab_recommendations)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "profile — تبويب ملفي",
        Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s06_notifications() = sweep(
        "notifications — الإشعارات",
        Hop(
            label = "جرس الإشعارات",
            anchors = t(R.string.ntf_title),
            gone = home
        ) { tapDescription(t(R.string.home_notifications_description)) }
    )

    @Test
    fun s07_activity() = sweep(
        "activity — نشاطي",
        Hop("«الكل» في آخر نشاط", t(R.string.activity_title)) { tap(t(R.string.home_activity_see_all)) }
    )

    @Test
    fun s08_profile_professional() = sweep(
        "profile/professional — الملف المهني",
        toProfile(),
        Hop("صف الملف المهني", t(R.string.prof_title), gone = profile) { tap(t(R.string.profile_row_professional)) }
    )

    @Test
    fun s09_profile_skills() = sweep(
        "profile/skills — المهارات",
        toProfile(),
        Hop("صف المهارات", t(R.string.skills_title), gone = profile) { tap(t(R.string.profile_row_skills)) }
    )

    @Test
    fun s10_profile_career() = sweep(
        "profile/career — المسار الوظيفي",
        toProfile(),
        Hop("صف المسار الوظيفي", t(R.string.career_title), gone = profile) { tap(t(R.string.profile_row_career)) }
    )

    @Test
    fun s11_profile_credentials() = sweep(
        "profile/credentials — الإنجازات",
        toProfile(),
        Hop("صف الإنجازات", t(R.string.credentials_title), gone = profile) { tap(t(R.string.profile_row_credentials)) }
    )

    @Test
    fun s12_profile_insights() = sweep(
        "insights — رؤى مهنية",
        toProfile(),
        Hop("صف رؤى مهنية", t(R.string.insights_demand_label) + t(R.string.insights_empty), gone = profile) { tap(t(R.string.insights_title)) }
    )

    @Test
    fun s13_profile_cv() = sweep(
        "cv — سيري الذاتية",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) }
    )

    @Test
    fun s14_profile_academic() = sweep(
        "profile/academic — المعلومات الأكاديمية",
        toProfile(),
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = profile) { tap(t(R.string.profile_row_academic)) }
    )

    @Test
    fun s15_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede), gone = profile) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s16_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = profile) { tap(t(R.string.profile_row_settings)) }
    )

    @Test
    fun s17_community_create_post() = sweep(
        "community/create — إنشاء منشور",
        toCommunity(),
        Hop("زر منشور جديد", t(R.string.cp_title), gone = community) { tapDescription(t(R.string.cm_new_post)) }
    )

    @Test
    fun s18_opportunity_detail() = sweep(
        "opportunities/{id} — تفاصيل الفرصة",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() }
    )

    @Test
    fun s19_apply() = sweep(
        "apply/{id} — التقديم",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() },
        Hop("زر «تقدّم الآن»", t(R.string.apply_cv_section), gone = t(R.string.opp_detail_title)) {
            tap(t(R.string.opp_apply))
        }
    )

    @Test
    fun s20_thread() = sweep(
        "community/{id}/thread — خيط المنشور",
        toCommunity(),
        Hop("زر «تعليق» تحت أول منشور", t(R.string.th_composer_hint), gone = community) {
            tapFirstContaining(textFragment(R.string.cm_comments))
        }
    )

    @Test
    fun s21_cv_suggestions() = sweep(
        "cv/suggestions/{id} — اقتراحات السيرة",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) },
        Hop("زر «تحليل السيرة»", t(R.string.cvs_title), gone = t(R.string.cv_analyze)) { tap(t(R.string.cv_analyze)) }
    )

    @Test
    fun s22_activity_detail() = sweep(
        "applications|registrations/{id} — تفاصيل من نشاطي",
        Hop("«الكل» في آخر نشاط", t(R.string.activity_title)) { tap(t(R.string.home_activity_see_all)) },
        Hop(
            label = "أول صف في نشاطي",
            anchors = t(R.string.application_title) + t(R.string.registration_title),
            gone = t(R.string.activity_title)
        ) { tapFirstContentRow() }
    )
}
"""
FILES["StudentSweepTest.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الطالب: لوحة الطالب (dashboard/student) وصفوفها، التبويبات
 * الخمسة، الجرس، وكل صفوف الملف الشخصي، وإنشاء منشور، وتفاصيل الفرصة،
 * وخيط المنشور، واقتراحات السيرة.
 *
 * الحساب: 12125550100 — الدخول من شاشة الدخول الحقيقية.
 */
@RunWith(AndroidJUnit4::class)
class StudentSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "STUDENT"
    override val loginIdentifier: String = DemoAccounts.STUDENT_PHONE
    override val homeAnchors: List<String> get() = t(R.string.sd_row_jobs)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_student)

    private val dashboard get() = t(R.string.sd_row_jobs)
    private val profile get() = t(R.string.profile_section)
    private val opportunities get() = t(R.string.opp_filter) + t(R.string.opp_empty_title)
    private val community get() = t(R.string.cm_title)

    private fun toProfile() = Hop("تبويب ملفي", profile) { tap(t(R.string.tab_profile)) }
    private fun toOpportunities() = Hop("تبويب الفرص", opportunities) { tap(t(R.string.tab_opportunities)) }
    private fun toCommunity() = Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }

    @Test
    fun s01_dashboard() = sweepRoot("dashboard/student — لوحة الطالب")

    @Test
    fun s02_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s03_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", community) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s04_tab_recommendations() = sweep(
        "recommendations — تبويب التوصيات",
        Hop("تبويب التوصيات", t(R.string.recommendations_hint)) { tap(t(R.string.tab_recommendations)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "profile — تبويب ملفي",
        Hop("تبويب ملفي", profile, gone = dashboard) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s06_notifications() = sweep(
        "notifications — الإشعارات",
        Hop("جرس الإشعارات", t(R.string.ntf_title), gone = dashboard) { tapDescription(t(R.string.ntf_title)) }
    )

    @Test
    fun s07_row_jobs() = sweep(
        "opportunities — صف «الوظائف والتدريب الداخلي»",
        Hop("صف الوظائف والتدريب", opportunities, gone = dashboard) { tap(t(R.string.sd_row_jobs)) }
    )

    @Test
    fun s08_row_programs() = sweep(
        "activity — صف «البرامج التدريبية»",
        Hop("صف البرامج التدريبية", t(R.string.activity_title), gone = dashboard) { tap(t(R.string.sd_row_programs)) }
    )

    @Test
    fun s09_row_academic() = sweep(
        "profile/academic — صف «المعلومات الأكاديمية»",
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = dashboard) { tap(t(R.string.sd_row_academic)) }
    )

    @Test
    fun s10_profile_professional() = sweep(
        "profile/professional — الملف المهني",
        toProfile(),
        Hop("صف الملف المهني", t(R.string.prof_title), gone = profile) { tap(t(R.string.profile_row_professional)) }
    )

    @Test
    fun s11_profile_skills() = sweep(
        "profile/skills — المهارات",
        toProfile(),
        Hop("صف المهارات", t(R.string.skills_title), gone = profile) { tap(t(R.string.profile_row_skills)) }
    )

    @Test
    fun s12_profile_career() = sweep(
        "profile/career — المسار الوظيفي",
        toProfile(),
        Hop("صف المسار الوظيفي", t(R.string.career_title), gone = profile) { tap(t(R.string.profile_row_career)) }
    )

    @Test
    fun s13_profile_credentials() = sweep(
        "profile/credentials — الإنجازات",
        toProfile(),
        Hop("صف الإنجازات", t(R.string.credentials_title), gone = profile) { tap(t(R.string.profile_row_credentials)) }
    )

    @Test
    fun s14_profile_insights() = sweep(
        "insights — رؤى مهنية",
        toProfile(),
        Hop("صف رؤى مهنية", t(R.string.insights_demand_label) + t(R.string.insights_empty), gone = profile) { tap(t(R.string.insights_title)) }
    )

    @Test
    fun s15_profile_cv() = sweep(
        "cv — سيري الذاتية",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) }
    )

    @Test
    fun s16_profile_academic() = sweep(
        "profile/academic — المعلومات الأكاديمية",
        toProfile(),
        Hop("صف المعلومات الأكاديمية", t(R.string.acad_banner) + t(R.string.acad_empty_body), gone = profile) { tap(t(R.string.profile_row_academic)) }
    )

    @Test
    fun s17_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede), gone = profile) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s18_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = profile) { tap(t(R.string.profile_row_settings)) }
    )

    @Test
    fun s19_community_create_post() = sweep(
        "community/create — إنشاء منشور",
        toCommunity(),
        Hop("زر منشور جديد", t(R.string.cp_title), gone = community) { tapDescription(t(R.string.cm_new_post)) }
    )

    @Test
    fun s20_opportunity_detail() = sweep(
        "opportunities/{id} — تفاصيل الفرصة",
        toOpportunities(),
        Hop("أول كارت فرصة", t(R.string.opp_detail_title), gone = opportunities) { tapFirstContentRow() }
    )

    @Test
    fun s21_thread() = sweep(
        "community/{id}/thread — خيط المنشور",
        toCommunity(),
        Hop("زر «تعليق» تحت أول منشور", t(R.string.th_composer_hint), gone = community) {
            tapFirstContaining(textFragment(R.string.cm_comments))
        }
    )

    @Test
    fun s22_cv_suggestions() = sweep(
        "cv/suggestions/{id} — اقتراحات السيرة",
        toProfile(),
        Hop("صف سيري الذاتية", t(R.string.cv_lede), gone = profile) { tap(t(R.string.profile_row_cv)) },
        Hop("زر «تحليل السيرة»", t(R.string.cvs_title), gone = t(R.string.cv_analyze)) { tap(t(R.string.cv_analyze)) }
    )
}
"""
FILES["FacultySweepTest.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات هيئة التدريس: اللوحة، السجل الأكاديمي (كارت السجل نفسه)، مشاريع
 * التخرج، تبويب المجتمع والفرص، وصفحة «ملفي» بصفوفها (المشاريع، الهويات،
 * الإعدادات).
 *
 * الحساب: faculty.demo01@alumni.test.
 */
@RunWith(AndroidJUnit4::class)
class FacultySweepTest : ScreenSweepTest() {

    override val roleLabel: String = "FACULTY"
    override val loginIdentifier: String = DemoAccounts.FACULTY_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.fac_access_community)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_faculty)

    private val dashboard get() = t(R.string.fac_access_community)
    private val accessSection get() = t(R.string.fac_section_access)
    private val facultyProfile get() = t(R.string.identities_title)

    private fun toProfile() = Hop("تبويب ملفي", facultyProfile, gone = dashboard) { tap(t(R.string.tab_profile)) }

    @Test
    fun s01_dashboard() = sweepRoot("dashboard/faculty — لوحة هيئة التدريس")

    @Test
    fun s02_academic() = sweep(
        "faculty/academic — السجل الأكاديمي",
        Hop("كارت السجل الأكاديمي", t(R.string.fac_label_degree), gone = accessSection) {
            tap(t(R.string.fac_label_department))
        }
    )

    @Test
    fun s03_projects() = sweep(
        "faculty/projects — مشاريع التخرج",
        Hop("صف مشاريع التخرج", t(R.string.fac_projects_title), gone = accessSection) {
            tap(t(R.string.fac_access_projects))
        }
    )

    @Test
    fun s04_tab_community() = sweep(
        "community — تبويب الاجتماعي",
        Hop("تبويب الاجتماعي", t(R.string.cm_title), gone = accessSection) { tap(t(R.string.tab_community)) }
    )

    @Test
    fun s05_tab_opportunities() = sweep(
        "opportunities — تبويب الفرص",
        Hop("تبويب الفرص", t(R.string.opp_filter) + t(R.string.opp_empty_title)) { tap(t(R.string.tab_opportunities)) }
    )

    @Test
    fun s06_tab_profile() = sweep(
        "faculty/profile — ملفي",
        Hop("تبويب ملفي", facultyProfile, gone = dashboard) { tap(t(R.string.tab_profile)) }
    )

    @Test
    fun s07_profile_projects() = sweep(
        "faculty/projects — من صفحة ملفي",
        toProfile(),
        Hop("صف مشاريع التخرج", t(R.string.fac_projects_title), gone = facultyProfile) {
            tap(t(R.string.fac_access_projects))
        }
    )

    @Test
    fun s08_profile_identities() = sweep(
        "identities — هوياتي",
        toProfile(),
        Hop("صف هوياتي", t(R.string.identities_lede), gone = facultyProfile) { tap(t(R.string.identities_title)) }
    )

    @Test
    fun s09_profile_settings() = sweep(
        "settings — الإعدادات",
        toProfile(),
        Hop("صف الإعدادات", t(R.string.set_section_language), gone = facultyProfile) {
            tap(t(R.string.profile_row_settings))
        }
    )
}
"""
FILES["CompanySweepTest.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الشركة: اللوحة، تبويبات الفرص/المتقدمون/الفريق/الشركة، إنشاء فرصة،
 * فتح فرصة موجودة، مراجعة متقدم، وزر الحساب في الشريط العلوي (اللي بيتضاف
 * بالباتش، فغيابه مش فشل).
 *
 * الحساب: demo.company@alumni.local.
 */
@RunWith(AndroidJUnit4::class)
class CompanySweepTest : ScreenSweepTest() {

    override val roleLabel: String = "COMPANY"
    override val loginIdentifier: String = DemoAccounts.COMPANY_EMAIL
    override val homeAnchors: List<String> get() = t(R.string.co_dash_title)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_company)

    private val dashboard get() = t(R.string.co_manage)
    private val opportunities get() = t(R.string.co_opps_title)

    override fun skipHint(): String =
        if (isShowing(t(R.string.co_create_company))) {
            "اللوحة بتعرض حالة «مفيش شركة» — الحساب محتاج شركة موثّقة الأول."
        } else {
            ""
        }

    @Test
    fun s01_dashboard() = sweepRoot("company/dashboard — لوحة الشركة")

    @Test
    fun s02_tab_opportunities() = sweep(
        "company/opportunities — تبويب الفرص",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) }
    )

    @Test
    fun s03_tab_applicants() = sweep(
        "company/applicants — تبويب المتقدمون",
        Hop("تبويب المتقدمون", t(R.string.co_app_hint), gone = dashboard) { tap(t(R.string.ctab_applicants)) }
    )

    @Test
    fun s04_tab_team() = sweep(
        "company/team — تبويب الفريق",
        Hop("تبويب الفريق", t(R.string.co_team_title), gone = dashboard) { tap(t(R.string.ctab_team)) }
    )

    @Test
    fun s05_tab_profile() = sweep(
        "company/profile — تبويب الشركة",
        Hop("تبويب الشركة", t(R.string.co_profile_title), gone = dashboard) { tap(t(R.string.ctab_profile)) }
    )

    @Test
    fun s06_opportunity_new() = sweep(
        "company/opportunities/new — إنشاء فرصة",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) },
        Hop("زر إنشاء فرصة", t(R.string.co_form_title), gone = opportunities) { tapDescription(t(R.string.co_opps_add)) }
    )

    @Test
    fun s07_opportunity_open() = sweep(
        "company/opportunities/{id}/edit — فرصة موجودة",
        Hop("تبويب الفرص", opportunities, gone = dashboard) { tap(t(R.string.ctab_opportunities)) },
        Hop(
            label = "أول صف فرصة",
            anchors = t(R.string.co_form_edit_title) + t(R.string.co_form_view_title),
            gone = opportunities
        ) { tapFirstContentRow() }
    )

    @Test
    fun s08_applicant_review() = sweep(
        "company/applicants/{id} — مراجعة متقدم",
        Hop("تبويب المتقدمون", t(R.string.co_app_hint), gone = dashboard) { tap(t(R.string.ctab_applicants)) },
        Hop("أول صف متقدم", t(R.string.co_review_title), gone = t(R.string.co_app_hint)) { tapFirstContentRow() }
    )

    @Test
    fun s09_account_actions() = sweep(
        "account/actions — شاشة الحساب (زر الشريط العلوي)",
        Hop("زر الحساب في الشريط العلوي", ACCOUNT_SCREEN_TITLE, optional = true) {
            tapDescription(ACCOUNT_BUTTON_DESCRIPTION)
        }
    )

    @Test
    fun s10_company_new() = sweep(
        "company/new — إنشاء شركة (لما الحساب مالوش شركة)",
        Hop("زر إنشاء شركة", t(R.string.co_create_title), optional = true) { tap(t(R.string.co_create_company)) }
    )

    private companion object {
        /**
         * نصّان مكتوبان حرفيًا في باتش شاشة الحساب (مش في strings.xml)، فبنطابقهم
         * زي ما هما: وصف زر الحساب في الشريط العلوي وعنوان الشاشة.
         */
        val ACCOUNT_BUTTON_DESCRIPTION = listOf("الحساب")
        val ACCOUNT_SCREEN_TITLE = listOf("تبديل الهوية")
    }
}
"""
FILES["AdminSweepTest.kt"] = r"""package com.example.alumni_connect_ai_redesign.sweep

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.alumni_connect_ai_redesign.R
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مسح شاشات الإدارة: اللوحة، تبويبات الشركات/الإشراف/الهويات/الصلاحيات،
 * وظائف المنصة (قائمة + نموذج جديد + تعديل مسودة)، طلبات حذف الحساب، نقل
 * الملكية (مالك ومنشئ)، وزر الحساب في الشريط العلوي (من الباتش).
 *
 * الحساب: 12125550130 — لازم يكون في private.platform_admins.
 */
@RunWith(AndroidJUnit4::class)
class AdminSweepTest : ScreenSweepTest() {

    override val roleLabel: String = "ADMIN"
    override val loginIdentifier: String = DemoAccounts.ADMIN_PHONE
    override val homeAnchors: List<String> get() = t(R.string.ad_dash_title)
    override val identityKindAnchors: List<String> get() = t(R.string.identity_kind_admin)

    private val dashboard get() = t(R.string.ad_dash_lock)
    private val permissions get() = t(R.string.ad_perm_title)
    private val jobs get() = t(R.string.ad_jobs_title)

    private fun toPermissions() = Hop("تبويب الصلاحيات", permissions, gone = dashboard) {
        tap(t(R.string.atab_permissions))
    }

    private fun toJobs() = Hop("صف وظائف المنصة", jobs, gone = dashboard) { tap(t(R.string.ad_row_jobs)) }

    @Test
    fun s01_dashboard() = sweepRoot("admin/dashboard — لوحة الإدارة")

    @Test
    fun s02_tab_companies() = sweep(
        "admin/companies — تبويب الشركات",
        Hop("تبويب الشركات", t(R.string.ad_co_title), gone = dashboard) { tap(t(R.string.atab_companies)) }
    )

    @Test
    fun s03_tab_moderation() = sweep(
        "admin/moderation — تبويب الإشراف",
        Hop("تبويب الإشراف", t(R.string.ad_mod_title), gone = dashboard) { tap(t(R.string.atab_moderation)) }
    )

    @Test
    fun s04_tab_identities() = sweep(
        "admin/identities — تبويب الهويات",
        Hop("تبويب الهويات", t(R.string.ad_id_title), gone = dashboard) { tap(t(R.string.atab_identities)) }
    )

    @Test
    fun s05_tab_permissions() = sweep(
        "admin/permissions — تبويب الصلاحيات",
        Hop("تبويب الصلاحيات", permissions, gone = dashboard) { tap(t(R.string.atab_permissions)) }
    )

    @Test
    fun s06_jobs() = sweep(
        "admin/jobs — وظائف المنصة",
        Hop("صف وظائف المنصة", jobs, gone = dashboard) { tap(t(R.string.ad_row_jobs)) }
    )

    @Test
    fun s07_deletions() = sweep(
        "admin/deletions — طلبات حذف الحساب",
        Hop("صف طلبات الحذف", t(R.string.ad_del_title), gone = dashboard) { tap(t(R.string.ad_row_deletions)) }
    )

    @Test
    fun s08_job_new() = sweep(
        "admin/jobs/new — وظيفة منصة جديدة",
        toJobs(),
        Hop("زر «وظيفة جديدة»", t(R.string.ad_jobform_new_title), gone = jobs) { tap(t(R.string.ad_jobs_new)) }
    )

    @Test
    fun s09_job_edit() = sweep(
        "admin/jobs/{id}/edit — تعديل مسودة",
        toJobs(),
        Hop("أول صف وظيفة ثم «تعديل المسودة»", t(R.string.ad_jobform_edit_title), gone = jobs) {
            tapFirstContentRow() && run { pause(); tap(t(R.string.ad_jobs_edit)) }
        }
    )

    @Test
    fun s10_ownership_owner() = sweep(
        "admin/ownership/OWNER — نقل مالك الشركة",
        toPermissions(),
        Hop("صف نقل مالك الشركة", t(R.string.ad_own_company_id), gone = permissions) {
            tap(t(R.string.ad_own_owner))
        }
    )

    @Test
    fun s11_ownership_creator() = sweep(
        "admin/ownership/CREATOR — نقل منشئ الشركة",
        toPermissions(),
        Hop("صف نقل منشئ الشركة", t(R.string.ad_own_company_id), gone = permissions) {
            tap(t(R.string.ad_own_creator))
        }
    )

    @Test
    fun s12_account_actions() = sweep(
        "account/actions — شاشة الحساب (زر الشريط العلوي)",
        Hop("زر الحساب في الشريط العلوي", listOf("تبديل الهوية"), optional = true) {
            tapDescription(listOf("الحساب"))
        }
    )
}
"""
def fail(message):
    print("")
    print("✗ " + message)
    sys.exit(2)


def ok(message):
    print("✓ " + message)


def resolve_root():
    root = sys.argv[1] if len(sys.argv) > 1 else ROOT_DEFAULT
    root = os.path.abspath(os.path.expanduser(root))
    if not os.path.isdir(root):
        fail("المسار مش موجود: " + root)
    return root


def check_root(root):
    missing = [rel for rel, _ in REQUIRED_PATHS if not os.path.exists(os.path.join(root, rel))]
    if missing:
        print("✗ المسار ده مش مشروع Alumni_Connect_AI_redesign المتوقع: " + root)
        print("  ناقص:")
        for rel in missing:
            print("    - " + rel)
        print("")
        print("  شغّل السكربت من جذر المشروع أو اكتب المسار: python3 apply_screen_tests.txt /path/to/Alumni_Connect_AI_redesign2")
        sys.exit(2)
    ok("ROOT: " + root)


def check_anchors(root):
    missing = []
    checked = 0
    print("")
    print("— فحص المراسي في الريبو —")
    for rel, needle, label in ANCHORS:
        path = os.path.join(root, rel)
        if not os.path.exists(path):
            missing.append((rel, needle, label, "الملف نفسه مش موجود"))
            continue
        with open(path, encoding="utf-8", errors="replace") as handle:
            for number, line in enumerate(handle, 1):
                if needle in line:
                    checked += 1
                    print("  ✓ %-22s %s:%d  %s" % (label, rel, number, line.strip()[:110]))
                    break
            else:
                missing.append((rel, needle, label, "النص مش موجود في الملف"))
    if missing:
        print("")
        print("✗ مراسي ناقصة — الريبو مش على الحالة اللي التست مبني عليها:")
        for rel, needle, label, why in missing:
            print("    - %s (%s): %s" % (label, rel, why))
            print("      المطلوب: %s" % needle)
        sys.exit(2)
    ok("%d مرساة اتطابقت" % checked)


def string_names(path):
    with open(path, encoding="utf-8") as handle:
        return set(re.findall(r'<string name="([^"]+)"', handle.read()))


def check_string_resources(root):
    used = set()
    for content in FILES.values():
        used |= set(re.findall(r"R\.string\.(\w+)", content))
    arabic = string_names(os.path.join(root, "app/src/main/res/values-ar/strings.xml"))
    english = string_names(os.path.join(root, "app/src/main/res/values/strings.xml"))
    print("")
    print("— فحص مفاتيح النصوص اللي التست بيطابقها —")
    missing_ar = sorted(used - arabic)
    missing_en = sorted(used - english)
    if missing_ar or missing_en:
        print("✗ مفاتيح R.string مستخدمة في التست ومش موجودة في الريبو:")
        for name in missing_ar:
            print("    - R.string.%s ناقص في values-ar/strings.xml" % name)
        for name in missing_en:
            print("    - R.string.%s ناقص في values/strings.xml" % name)
        sys.exit(2)
    ok("%d مفتاح R.string موجود في اللغتين" % len(used))


def write_files(root):
    created = []
    updated = []
    skipped = []
    target_dir = os.path.join(root, TESTS_REL)
    os.makedirs(target_dir, exist_ok=True)
    print("")
    print("— كتابة ملفات التست —")
    for name in sorted(FILES):
        path = os.path.join(target_dir, name)
        content = FILES[name]
        if os.path.exists(path):
            with open(path, encoding="utf-8") as handle:
                current = handle.read()
            if current == content:
                skipped.append(name)
                print("  = %-24s مطابق للموجود، اتخطى" % name)
                continue
            backup = path + BACKUP_SUFFIX
            shutil.copy2(path, backup)
            updated.append((name, backup))
            print("  ~ %-24s اتحدّث (باك أب: %s)" % (name, os.path.basename(backup)))
        else:
            created.append(name)
            print("  + %-24s اتكتب" % name)
        with open(path, "w", encoding="utf-8", newline="\n") as handle:
            handle.write(content)
    return created, updated, skipped


def main():
    print("=" * 72)
    print("apply_screen_tests — حزمة اختبارات مسح الشاشات (Compose UI / androidTest)")
    print("=" * 72)
    root = resolve_root()
    check_root(root)
    check_anchors(root)
    check_string_resources(root)
    created, updated, skipped = write_files(root)
    print("")
    print("— الخلاصة —")
    print("  جديد: %d   محدّث: %d   متخطى: %d" % (len(created), len(updated), len(skipped)))
    print("  المكان: " + os.path.join(root, TESTS_REL))
    print("")
    print("الخطوة الجاية:")
    print("  bash run_screen_tests.txt %s" % root)
    print("")
    print("ملاحظة: السكربت ده مبيعملش build ولا بيشغّل تستات — بيجهّز الملفات بس.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
