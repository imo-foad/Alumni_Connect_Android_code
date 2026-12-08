package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest

/**
 * ترقيم بالإزاحة فوق PostgREST: الـ cursor هو رقم الإزاحة كنص.
 *
 * بنطلب `limit + 1` صف من السيرفر؛ لو رجع أكتر من `limit` يبقى فيه صفحة تانية
 * ([Page.hasMore]) والـ cursor الجاي هو `offset + limit`.
 */
object OffsetPaging {
    const val MAX_LIMIT = 100

    fun offset(request: PageRequest): Int = request.cursor?.toIntOrNull()?.takeIf { it >= 0 } ?: 0

    fun limit(request: PageRequest): Int = request.limit.coerceIn(1, MAX_LIMIT)

    /** معاملات `limit` و`offset` بتاعة الطلب (بتطلب صف زيادة). */
    fun query(request: PageRequest): Map<String, String> = linkedMapOf(
        "limit" to (limit(request) + 1).toString(),
        "offset" to offset(request).toString()
    )

    /** [rows] جاية من طلب عمل بـ [query]. */
    fun <T> page(rows: List<T>, request: PageRequest): Page<T> {
        val size = limit(request)
        val hasMore = rows.size > size
        return Page(
            items = rows.take(size),
            hasMore = hasMore,
            nextCursor = if (hasMore) (offset(request) + size).toString() else null
        )
    }

    /** نفس الشكل لقائمة كاملة في الذاكرة. */
    fun <T> slice(all: List<T>, request: PageRequest): Page<T> {
        val start = offset(request).coerceAtMost(all.size)
        return page(all.drop(start).take(limit(request) + 1), request)
    }
}
