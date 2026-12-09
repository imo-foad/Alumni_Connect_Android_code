package com.example.alumni_connect_ai_redesign.data.remote

import android.content.Context
import android.net.Uri
import com.example.alumni_connect_ai_redesign.domain.repository.MediaByteSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** تنفيذ [MediaByteSource] فوق ContentResolver — بيقرا الـURI على IO. */
class ContentUriMediaSource(private val context: Context) : MediaByteSource {

    override suspend fun read(uri: String, maxBytes: Int): ByteArray? = withContext(Dispatchers.IO) {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull() ?: return@withContext null
        runCatching {
            context.contentResolver.openInputStream(parsed)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > maxBytes) null else bytes
            }
        }.getOrNull()
    }
}
