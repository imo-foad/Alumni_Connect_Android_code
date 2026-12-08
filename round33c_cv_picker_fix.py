#!/usr/bin/env python3
"""
Round 33c: CV picker and file reader hardening (run from the project root, after round 33).
    python3 round33c_cv_picker_fix.py
Idempotent. Static edit only: NOT compiled, NOT tested. No new dependency, no manifest change.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
if not os.path.exists(MAIN + "/core/platform/ContentResolverCvReader.kt"):
    sys.exit("round 33 is not applied here: run round33_real_cv.py first")
changed = []

READER = MAIN + "/core/platform/ContentResolverCvReader.kt"
text = open(READER, encoding="utf-8").read()
if "openFileDescriptor" in text:
    print("already  " + READER)
else:
    open(READER, "w", encoding="utf-8").write('''package com.example.alumni_connect_ai_redesign.core.platform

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
''')
    changed.append(READER)
    print("wrote    " + READER)

SCREEN = MAIN + "/feature/cv/presentation/CvFilesScreen.kt"
text = open(SCREEN, encoding="utf-8").read()
if "withCvExtension" in text:
    print("already  " + SCREEN)
else:
    old_mime = '''private val CV_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
)'''
    new_mime = '''// "*/*" on purpose: files dragged onto an emulator or copied by adb often have a generic mime
// (application/octet-stream) and the picker greys them out when the filter is pdf/docx only.
// The repository still accepts only .pdf and .docx (cv_file_type) after the name is resolved.
private val CV_MIME_TYPES = arrayOf("*/*")'''
    if old_mime not in text:
        sys.exit("PATCH FAILED: CV_MIME_TYPES not found")
    text = text.replace(old_mime, new_mime, 1)

    start = text.find("private fun readFileMeta(")
    end_marker = "    return name to sizeKb\n}"
    end = text.find(end_marker, start)
    if start < 0 or end < 0:
        sys.exit("PATCH FAILED: readFileMeta not found")
    end += len(end_marker)
    new_meta = '''private fun readFileMeta(context: Context, uri: Uri): Pair<String, Int> {
    var name: String? = null
    var sizeKb = 0
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    name = cursor.getString(nameIndex)
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeKb = (cursor.getLong(sizeIndex) / 1024L).toInt()
                }
            }
        }
    } catch (error: Exception) {
        android.util.Log.w("CvPicker", "metadata query failed: " + error.javaClass.simpleName)
    }
    val mime = try {
        context.contentResolver.getType(uri)
    } catch (error: Exception) {
        null
    }
    val resolved = withCvExtension(name ?: uri.lastPathSegment, mime)
    android.util.Log.i("CvPicker", "picked uri=" + uri + " name=" + resolved + " mime=" + mime + " sizeKb=" + sizeKb)
    return resolved to sizeKb
}

/** Name with a .pdf or .docx extension: from the name, else from the mime type the provider reports. */
private fun withCvExtension(raw: String?, mime: String?): String {
    val base = raw?.takeIf { it.isNotBlank() }?.substringAfterLast('/') ?: "CV"
    val extension = base.substringAfterLast('.', "").lowercase()
    if (extension == "pdf" || extension == "docx") return base
    return when (mime) {
        "application/pdf" -> "$base.pdf"
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "$base.docx"
        else -> base
    }
}'''
    text = text[:start] + new_meta + text[end:]
    anchor = "                        val index = viewModel.state.value.files.size + 1\n"
    if anchor not in text:
        sys.exit("PATCH FAILED: fallback anchor not found")
    text = text.replace(
        anchor,
        '                        android.util.Log.w("CvPicker", "no ActivityResultRegistryOwner: using the simulated pick")\n' + anchor,
        1,
    )
    open(SCREEN, "w", encoding="utf-8").write(text)
    changed.append(SCREEN)
    print("patched  " + SCREEN)

print("")
print("Done. %d file(s) written or patched. Static edit only: NOT compiled, NOT tested." % len(changed))
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:installDebug --no-configuration-cache 2>&1 | grep -E '^e:|BUILD|FAILED' | head")
print("Then pick a file and run:  adb logcat -d -s CvPicker CvReader | tail -20")
