package com.example.alumni_connect_ai_redesign

import android.content.Context
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File

/**
 * تقرير فحص الشاشات على الجهاز.
 *
 * بيكتب سطر واحد لكل مسار: المسار، هل الشاشة اتركّبت، وأول نص ظهر فيها.
 * السطور بتتكتب في ثلاث أماكن عشان تلاقيها مهما كانت طريقة التشغيل:
 *  1. logcat بالوسم [TAG]  ->  adb logcat -d -s ALUMNI_SCREEN_SMOKE
 *  2. stdout (بيبان في تقرير الـinstrumentation)
 *  3. ملف screen-smoke.txt في مجلد التطبيق الداخلي
 */
object ScreenSmokeReport {

    const val TAG = "ALUMNI_SCREEN_SMOKE"
    private const val FILE_NAME = "screen-smoke.txt"
    private val lock = Any()
    private var started = false

    fun line(text: String) {
        synchronized(lock) {
            Log.i(TAG, text)
            println("$TAG  $text")
            runCatching {
                val context = InstrumentationRegistry.getInstrumentation().targetContext
                val file = File(context.filesDir, FILE_NAME)
                if (!started) {
                    started = true
                    file.writeText("")
                }
                file.appendText(text + "\n")
            }
        }
    }

    fun pass(route: String, note: String) = line("PASS  $route  $note")

    fun fail(route: String, note: String) = line("FAIL  $route  $note")

    fun summary(total: Int, passed: Int, failed: Int) {
        line("-----")
        line("الإجمالي: $total مسار — نجح $passed، فشل $failed")
    }

    /** مسار الملف لو احتجت تسحبه من الجهاز. */
    fun fileHint(context: Context): String = File(context.filesDir, FILE_NAME).absolutePath
}
