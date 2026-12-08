package com.example.alumni_connect_ai_redesign.data.remote

import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost

/**
 * كاش في الذاكرة لمنشورات التغذية.
 *
 * السيرفر مالوش RPC بيقرأ منشور واحد (وقراءة `social_posts` مباشرة ممنوعة في
 * العقد)، فالتغذية بتحفظ اللي رجع منها هنا، وخيط المنشور بيقرأ منه بدل ما يعمل
 * نداء مخصوص. ده نفس المنشور اللي المستخدم شافه في التغذية بالظبط.
 *
 * الكاش في الذاكرة بس: بعد قتل العملية الخيط بيرجع للتغذية كحل بديل.
 */
class SocialPostCache {

    private val posts = LinkedHashMap<String, CommunityPost>()

    @Synchronized
    fun put(items: List<CommunityPost>) {
        items.forEach { posts[it.id] = it }
    }

    @Synchronized
    fun update(post: CommunityPost) {
        posts[post.id] = post
    }

    @Synchronized
    fun get(id: String): CommunityPost? = posts[id]

    @Synchronized
    fun clear() {
        posts.clear()
    }
}
