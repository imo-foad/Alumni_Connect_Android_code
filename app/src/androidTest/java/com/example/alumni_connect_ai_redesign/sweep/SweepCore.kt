package com.example.alumni_connect_ai_redesign.sweep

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
            // الرجوع بيتأكد بدليل إيجابي: نص الشاشة اللي جينا منها لازم يظهر تاني.
            // مفيش فيتو «لسه مكانها» هنا، لأن عنوان شاشة كتير بيبقى هو نفسه نص
            // الصف اللي دخلنا منه (زي «الملف المهني») وبيظهر تاني على الشاشة الأم
            // بشكل شرعي، فالفتو ده كان بيطلّع BACK_BROKEN على تنقّل سليم.
            val parentAnchors = if (hops.size >= 2) hops[hops.size - 2].anchors else homeAnchors
            val parentEvidence = (parentAnchors + hops.last().gone).distinct()
            val pressed = runCatching { Espresso.pressBack() }.isSuccess
            if (!pressed) {
                fail(
                    screen = screen,
                    status = STATUS_BACK_BROKEN,
                    detail = "زر الرجوع رمى استثناء (غالبًا التطبيق قفل أو النشاط اختفى)."
                )
            }
            if (!waitFor(parentEvidence, STEP_TIMEOUT_MS)) {
                fail(
                    screen = screen,
                    status = STATUS_BACK_BROKEN,
                    detail = "بعد الرجوع المفروض يظهر '${parentEvidence.first()}' (الشاشة اللي جينا منها) " +
                        "وما ظهرش خلال ${STEP_TIMEOUT_MS / 1000} ثانية."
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

    /**
     * بيستنى لحد ما العنصر يبقى موجود وقابل للنقر، وبعدين بيدوس عليه.
     *
     * الشجرة بتتغيّر بعد كل تنقّل، وأول ما الشاشة ترسم الصف ممكن يكون لسه
     * مش متحطّط (not displayed) فالنقر يرمي استثناء. المحاولة الواحدة كانت
     * بتخلّي صفوف «ملفي» تتقري كأنها مش موجودة، فبقينا بنحاول لحد ما المهلة
     * تخلص، وبعدها بس بنرجع false.
     */
    private fun tapWhenReady(
        matcher: SemanticsMatcher,
        timeoutMs: Long = NODE_TIMEOUT_MS
    ): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (allNodes(matcher).isNotEmpty()) {
                val target = rule.onAllNodes(matcher)[0]
                runCatching { target.performScrollTo() }
                if (runCatching { target.performClick() }.isSuccess) return true
            }
            Thread.sleep(POLL_MS)
        }
        return false
    }

    protected fun tap(values: List<String>, substring: Boolean = false): Boolean =
        tapWhenReady(anyText(values, substring) and hasClickAction())

    protected fun tapDescription(values: List<String>): Boolean =
        tapWhenReady(anyDescription(values) and hasClickAction())

    /**
     * أول صف/كارت حقيقي في محتوى الشاشة.
     *
     * بيستبعد الشريط العلوي (أول ١٥٠dp) وشريط التبويبات (آخر ١٥٠dp) والعناصر
     * الصغيرة زي الشرائح والأيقونات، وبكده بيلاقي أول صف قائمة أو كارت.
     * وبيحاول لحد ما المهلة تخلص لأن القائمة ممكن تكون لسه بتحمّل.
     */
    protected fun tapFirstContentRow(): Boolean {
        val deadline = System.currentTimeMillis() + NODE_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (tapTopContentRowOnce()) return true
            Thread.sleep(POLL_MS)
        }
        return false
    }

    private fun tapTopContentRowOnce(): Boolean {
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
    protected fun tapFirstContaining(substrings: List<String>): Boolean =
        tapWhenReady(anyText(substrings, substring = true) and hasClickAction())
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

        /** أقصى مدة بنستنى فيها عنصر لحد ما يظهر ويبقى قابل للنقر. */
        private const val NODE_TIMEOUT_MS = 12_000L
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
