package com.example.alumni_connect_ai_redesign.core.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** أقصى ضلع للمصغّرة — كفاية لمربع ٤٨dp على أي كثافة شاشة. */
const val THUMBNAIL_MAX_PX = 512

/**
 * بيقرأ صورة من [uri] (اللي رجع من منتقي النظام) ويحوّلها لمصغّرة [ImageBitmap].
 *
 * التصغير بيحصل في فك الترميز نفسه عن طريق `inSampleSize` (قوة ٢) مش بتحجيم
 * البتماب بعد فكّه، عشان صورة ١٢ ميجا ما تاخدش ذاكرة كاملة على جهاز بسيط.
 * مفيش مكتبة صور في المشروع، وده كل اللي محتاجينه لمصغّرة ٤٨dp.
 *
 * ترجّع `null` لو الملف مش صورة أو القراءة فشلت — الشاشة ساعتها بترسم مكان
 * المصغّرة سطح محايد بدل ما تقع.
 */
fun Context.decodeImageThumbnail(
    uri: Uri,
    maxSizePx: Int = THUMBNAIL_MAX_PX
): ImageBitmap? = runCatching {
    val resolver = contentResolver

    // المرحلة ١: المقاس بس من غير تحميل البكسلات.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    // المرحلة ٢: الفك بالتصغير المناسب.
    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSizePx)
    }
    val bitmap: Bitmap? = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
    bitmap?.asImageBitmap()
}.getOrNull()

/** أقرب قوة ٢ للتصغير بحيث الضلع الأكبر ما يعديش [maxSizePx]. */
internal fun calculateInSampleSize(width: Int, height: Int, maxSizePx: Int): Int {
    var sample = 1
    var longest = maxOf(width, height)
    while (longest / 2 >= maxSizePx) {
        longest /= 2
        sample *= 2
    }
    return sample
}
