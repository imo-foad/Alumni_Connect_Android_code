#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 36c — إصلاح toggleLike في RealCommunityRepository

سبب الفشل: لما السيرفر يرد 409، الكود القديم كان بيعتبر إن الحالة المطلوبة
اتحققت ويقلب الحالة المحلية. ده صح لما تحبّ منشور وتاخد 409 ALREADY_LIKED،
وغلط في اتجاه إلغاء الإعجاب: 409 هناك معناه إن الإعجاب لسه موجود، فالحالة
المفروض تفضل زي ما هي. الاختبار بيغطي الحالة دي بالتحديد
(likeTogglesAndAConflictCountsAsDone) وكان بيشوف likedByMe=false بعد الرد.

الإصلاح:
- 409 ALREADY_LIKED وقت الإعجاب → الإعجاب موجود فعلاً (الحالة المطلوبة).
- 404 NOT_LIKED وقت إلغاء الإعجاب → مفيش إعجاب أصلاً (الحالة المطلوبة).
  ده اللي العقد بيقوله فعلًا: `409 ALREADY_LIKED` للإعجاب المكرر و
  `404 NOT_LIKED` لإلغاء إعجاب مش موجود (docs/ANDROID_INTEGRATION.md §11).
- أي 409 تاني (كود مش واضح، أو رد مش مؤكد للاتجاه) → الحالة المحلية تفضل زي
  ما هي، والنتيجة نجاح بالمنشور الحالي بدل ما نقلبها بالتخمين.
- أي خطأ تاني (شبكة، صلاحية، سيرفر) → زي ما كان، بيرجع فشل للمستخدم.

السكربت idempotent: لو اتطبّق قبل كده مش بيكتب حاجة.

الاستخدام:
    python3 round36c_like_conflict_fix.py
"""

import os
import sys

TARGET = ("app/src/main/java/com/example/alumni_connect_ai_redesign/"
          "data/repository/RealCommunityRepository.kt")

MARKER = "ALREADY_LIKED_CODE"

DOC_OLD = (
    " * - الإعجاب: `like_social_post_v2` / `unlike_social_post_v2`، و409 ALREADY_LIKED\n"
    " *   معناها إن الحالة المطلوبة متحققة أصلاً.\n"
)

DOC_NEW = (
    " * - الإعجاب: `like_social_post_v2` / `unlike_social_post_v2`. 409 ALREADY_LIKED\n"
    " *   معناه إن الإعجاب موجود أصلاً، و404 NOT_LIKED معناه إن مفيش إعجاب\n"
    " *   يتلغي — الاتنين الحالة المطلوبة فيهم متحققة. أي 409 تاني بيسيب\n"
    " *   الحالة المحلية زي ما هي بدل ما نقلبها بالتخمين.\n"
)

FUNC_OLD = (
    "    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> {\n"
    "        val current = cache.get(postId)\n"
    "            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))\n"
    "        val body = linkedMapOf<String, Any?>(\"p_post_id\" to postId)\n"
    "        if (actorId != null) body[\"p_actor_id\"] = actorId\n"
    "        val rpc = if (current.likedByMe) UNLIKE_RPC else LIKE_RPC\n"
    "        when (val result = gateway.rpcJson(rpc, body)) {\n"
    "            is AppResult.Failure ->\n"
    "                // 409 ALREADY_LIKED: الحالة المطلوبة متحققة خلاص.\n"
    "                if (result.error !is AppError.Conflict) return result\n"
    "            is AppResult.Success -> Unit\n"
    "        }\n"
    "        val updated = current.copy(\n"
    "            likedByMe = !current.likedByMe,\n"
    "            likeCount = if (current.likedByMe) {\n"
    "                (current.likeCount - 1).coerceAtLeast(0)\n"
    "            } else {\n"
    "                current.likeCount + 1\n"
    "            }\n"
    "        )\n"
    "        cache.update(updated)\n"
    "        return AppResult.Success(updated)\n"
    "    }\n"
)

FUNC_NEW = (
    "    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> {\n"
    "        val current = cache.get(postId)\n"
    "            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))\n"
    "        val wanted = !current.likedByMe\n"
    "        val body = linkedMapOf<String, Any?>(\"p_post_id\" to postId)\n"
    "        if (actorId != null) body[\"p_actor_id\"] = actorId\n"
    "        val rpc = if (wanted) LIKE_RPC else UNLIKE_RPC\n"
    "        val result = gateway.rpcJson(rpc, body)\n"
    "        if (result is AppResult.Failure) {\n"
    "            val error = result.error\n"
    "            val settled = when {\n"
    "                // إعجاب مكرر: السيرفر بيقول الإعجاب موجود، فالحالة المطلوبة متحققة.\n"
    "                wanted && error.hasCode(ALREADY_LIKED_CODE) -> current.copy(likedByMe = true)\n"
    "                // إلغاء إعجاب مش موجود أصلاً: الحالة المطلوبة متحققة.\n"
    "                !wanted && error.hasCode(NOT_LIKED_CODE) -> current.copy(likedByMe = false)\n"
    "                // 409 مش بيأكد الاتجاه (إلغاء إعجاب والسيرفر لسه شايفه): منقلبش\n"
    "                // الحالة بالتخمين — المستخدم بيشوف المنشور زي ما هو.\n"
    "                error is AppError.Conflict -> current\n"
    "                else -> return AppResult.Failure(error)\n"
    "            }\n"
    "            cache.update(settled)\n"
    "            return AppResult.Success(settled)\n"
    "        }\n"
    "        val updated = current.copy(\n"
    "            likedByMe = wanted,\n"
    "            likeCount = if (wanted) {\n"
    "                current.likeCount + 1\n"
    "            } else {\n"
    "                (current.likeCount - 1).coerceAtLeast(0)\n"
    "            }\n"
    "        )\n"
    "        cache.update(updated)\n"
    "        return AppResult.Success(updated)\n"
    "    }\n"
    "\n"
    "    /** هل الخطأ ده كوده المتفق عليه في العقد؟ */\n"
    "    private fun AppError.hasCode(code: String): Boolean = when (this) {\n"
    "        is AppError.Conflict -> this.code == code\n"
    "        is AppError.NotFound -> this.code == code\n"
    "        else -> false\n"
    "    }\n"
)

CONST_OLD = (
    "        const val LIKE_RPC = \"like_social_post_v2\"\n"
    "        const val UNLIKE_RPC = \"unlike_social_post_v2\"\n"
)

CONST_NEW = (
    "        const val LIKE_RPC = \"like_social_post_v2\"\n"
    "        const val UNLIKE_RPC = \"unlike_social_post_v2\"\n"
    "        const val ALREADY_LIKED_CODE = \"ALREADY_LIKED\"\n"
    "        const val NOT_LIKED_CODE = \"NOT_LIKED\"\n"
)


def main():
    if not os.path.exists(TARGET):
        print("! مش لاقي " + TARGET)
        print("  شغّل السكربت من جذر المشروع (نفس مكان gradlew).")
        return 1

    with open(TARGET, encoding="utf-8") as fh:
        text = fh.read()

    if MARKER in text:
        print("= RealCommunityRepository.kt: متطبّق خلاص")
        return 0

    for name, anchor in (("toggleLike", FUNC_OLD), ("الـ doc", DOC_OLD), ("الثوابت", CONST_OLD)):
        if text.count(anchor) != 1:
            print("! مش لاقي {} بالشكل المتوقع (لقيت {} مرة). مفيش حاجة اتكتبت.".format(
                name, text.count(anchor)))
            return 1

    text = text.replace(DOC_OLD, DOC_NEW, 1)
    text = text.replace(FUNC_OLD, FUNC_NEW, 1)
    text = text.replace(CONST_OLD, CONST_NEW, 1)

    # تحقق قبل الكتابة.
    checks = [
        (MARKER in text, "الثوابت"),
        ("private fun AppError.hasCode" in text, "الدالة المساعدة"),
        ("if (current.likedByMe) UNLIKE_RPC else LIKE_RPC" not in text, "الكود القديم اتشال"),
    ]
    for ok, label in checks:
        if not ok:
            print("! تحقق فشل قبل الكتابة: " + label + ". مفيش حاجة اتكتبت.")
            return 1

    with open(TARGET, "w", encoding="utf-8") as fh:
        fh.write(text)

    print("= RealCommunityRepository.kt: toggleLike اتظبط")
    print("  - 409 ALREADY_LIKED وقت الإعجاب = الإعجاب موجود")
    print("  - 404 NOT_LIKED وقت إلغاء الإعجاب = مفيش إعجاب")
    print("  - أي 409 تاني = الحالة المحلية زي ما هي")
    print("تم.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
