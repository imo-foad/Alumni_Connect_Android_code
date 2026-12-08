package com.example.alumni_connect_ai_redesign.core.platform

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.alumni_connect_ai_redesign.data.remote.CvContentReader
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * قراءة ملف السيرة من الـ Uri اللي رجّعه منتقي الملفات (ContentResolver).
 * بيقرا لحد حد الـ bucket + شوية؛ لو الملف أكبر المستودع هو اللي بيرفضه بكود `cv_too_large`.
 *
 * لو `openInputStream` فشل أو رجّع null بنجرّب `openFileDescriptor`، ولو الاتنين فشلوا بنسجّل السبب
 * في logcat تحت الوسم `CvReader` (من غير ما نكشفه للمستخدم) والنتيجة null.
 */
class ContentResolverCvReader(context: Context) : CvContentReader {
    private val resolver = context.applicationContext.contentResolver

    override fun read(source: String): ByteArray? {
        val uri = Uri.parse(source)
        val stream = openStream(uri) ?: return null
        return try {
            stream.use { input -> readCapped(input) }
        } catch (error: Exception) {
            Log.w(TAG, "read failed for " + source + ": " + error.javaClass.simpleName + ": " + error.message)
            null
        }
    }

    private fun openStream(uri: Uri): InputStream? {
        try {
            resolver.openInputStream(uri)?.let { return it }
            Log.w(TAG, "openInputStream returned null for " + uri)
        } catch (error: Exception) {
            Log.w(TAG, "openInputStream failed for " + uri + ": " + error.javaClass.simpleName + ": " + error.message)
        }
        return try {
            resolver.openFileDescriptor(uri, "r")?.let { ParcelFileDescriptor.AutoCloseInputStream(it) }
        } catch (error: Exception) {
            Log.w(TAG, "openFileDescriptor failed for " + uri + ": " + error.javaClass.simpleName + ": " + error.message)
            null
        }
    }

    private fun readCapped(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        while (out.size() <= CvContentReader.MAX_BYTES) {
            val count = input.read(buffer)
            if (count < 0) break
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }

    private companion object {
        const val BUFFER_BYTES = 8 * 1024
        const val TAG = "CvReader"
    }
}
