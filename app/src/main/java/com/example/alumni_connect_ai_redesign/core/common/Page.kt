package com.example.alumni_connect_ai_redesign.core.common

/**
 * صفحة واحدة من قائمة جاية من المستودع.
 *
 * الشاشات بتتقري من هنا بدل ما تفترض إن معاها القائمة كلها في الذاكرة:
 * [hasMore] بيقول فيه صفحة تانية، و[nextCursor] هو اللي بيتبعت في الطلب اللي بعده.
 * التنفيذ المؤقت بيرجّع صفحة واحدة فيها كل العناصر و`hasMore = false`، لكن
 * الشكل نفسه هو اللي الباك إند هيستخدمه، فالواجهة مش هتتغيّر.
 */
data class Page<T>(
    val items: List<T>,
    val hasMore: Boolean = false,
    val nextCursor: String? = null
) {
    companion object {
        /** صفحة واحدة مكتملة — للاستخدام في التنفيذ المؤقت بس. */
        fun <T> single(items: List<T>): Page<T> = Page(items = items)
    }
}

/** وسيط الصفحة اللي بيتبعت للمستودع. */
data class PageRequest(
    val cursor: String? = null,
    val limit: Int = DEFAULT_LIMIT
) {
    companion object {
        const val DEFAULT_LIMIT = 20

        /** الصفحة الأولى. */
        val First = PageRequest()
    }
}
