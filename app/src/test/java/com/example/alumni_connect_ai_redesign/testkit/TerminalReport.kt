package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import java.io.File

/**
 * تقرير الاختبارات في الترمينال.
 *
 * كل حالة بتطبع سطر واحد: `PASS  feature  name`، وكل خطوة جوه الحالة بتطبع
 * `ok  feature  step` عشان تعرف بالظبط إيه اللي اتجرب. النتيجة كمان بتتكتب في
 * ملف `build/test-log/unit-cases.txt` عشان مهمة `printUnitSummary` تقراه وتطلع
 * الإجمالي في الآخر.
 *
 * مفيش أي اعتمادية جديدة هنا: `println` و`File` وبس.
 */
object TerminalReport {

    private val lock = Any()
    private val logFile = File("build/test-log/unit-cases.txt")
    private var started = false

    fun case(feature: String, name: String, body: () -> Unit) {
        val startedAt = System.nanoTime()
        try {
            body()
            finish("PASS", feature, name, elapsedMillis(startedAt), null)
        } catch (failure: Throwable) {
            finish("FAIL", feature, name, elapsedMillis(startedAt), failure)
            throw failure
        }
    }

    fun skip(feature: String, name: String, reason: String) {
        finish("SKIP", feature, name, 0L, null, reason)
    }

    /** خطوة ناجحة جوه حالة: بتطبع اسم اللي اتجرب. */
    fun step(feature: String, label: String) {
        write("  ok  $feature  $label")
    }

    fun <T> expectSuccess(step: String, result: AppResult<T>): T = when (result) {
        is AppResult.Success -> result.value
        is AppResult.Failure -> throw AssertionError("$step: expected Success, got Failure(${result.error})")
    }

    fun expectFailure(step: String, result: AppResult<*>) {
        when (result) {
            is AppResult.Success -> throw AssertionError("$step: expected Failure, got Success")
            is AppResult.Failure -> Unit
        }
    }

    fun expectTrue(step: String, condition: Boolean, message: String) {
        if (!condition) throw AssertionError("$step: $message")
    }

    fun expectEquals(step: String, expected: Any?, actual: Any?) {
        if (expected != actual) throw AssertionError("$step: expected <$expected> but was <$actual>")
    }

    private fun elapsedMillis(startedAt: Long): Long = (System.nanoTime() - startedAt) / 1_000_000L

    private fun finish(
        status: String,
        feature: String,
        name: String,
        millis: Long,
        failure: Throwable?,
        reason: String? = null
    ) {
        val tail = when {
            failure != null -> "  ${failure.javaClass.simpleName}: ${failure.message}"
            reason != null -> "  ($reason)"
            else -> "  (${millis}ms)"
        }
        write("$status  $feature  $name$tail")
    }

    private fun write(line: String) {
        synchronized(lock) {
            println(line)
            runCatching {
                if (!started) {
                    started = true
                    logFile.parentFile?.mkdirs()
                    logFile.writeText("")
                }
                logFile.appendText(line + "\n")
            }
        }
    }
}
