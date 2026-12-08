#!/usr/bin/env python3
"""round41 — like/unlike sends the actor id the server requires.

0045 defines like_social_post_v2(p_post_id uuid, p_actor_id uuid) with no
default on p_actor_id, and private.require_social_actor rejects a null actor
with SOCIAL_ACTOR_NOT_FOUND (PT404). PostgREST answers 404 PGRST202 when the
call omits a required named argument, so tapping like without a selected
company identity returned NotFound before any like logic ran.

Fix: resolve the personal actor when the screen sends null, and always send
p_actor_id. Idempotent.
"""
import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

REPO = MAIN + "/data/repository/RealCommunityRepository.kt"
REPO_TEST = TEST + "/repository/RealCommunityRepositoryTest.kt"


def find_root():
    for start in (os.getcwd(), os.path.dirname(os.path.abspath(__file__))):
        node = os.path.abspath(start)
        while True:
            if os.path.isdir(os.path.join(node, "app")):
                return node
            parent = os.path.dirname(node)
            if parent == node:
                break
            node = parent
    return None


PATCHES = []

PATCHES.append((REPO, '''    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> {
        val current = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        val wanted = !current.likedByMe
        val body = linkedMapOf<String, Any?>("p_post_id" to postId)
        if (actorId != null) body["p_actor_id"] = actorId
        val rpc = if (wanted) LIKE_RPC else UNLIKE_RPC''',
'''    override suspend fun toggleLike(postId: String, actorId: String?): AppResult<CommunityPost> {
        val current = cache.get(postId)
            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))
        // السيرفر بيطلب معرّف الهوية صريح: `p_actor_id` مالوش default في ٠٠٤٥،
        // و`require_social_actor` بيرفض null بـ SOCIAL_ACTOR_NOT_FOUND. الشاشة
        // بتبعت null للحساب الشخصي، فبنحوّلها لهوية الشخص المحمّلة.
        val resolvedActor = actorId ?: actors.firstOrNull { !it.isOrganization }?.id
            ?: return AppResult.Failure(AppError.NotFound(ACTOR_NOT_FOUND_CODE))
        val wanted = !current.likedByMe
        val body = linkedMapOf<String, Any?>(
            "p_post_id" to postId,
            "p_actor_id" to resolvedActor
        )
        val rpc = if (wanted) LIKE_RPC else UNLIKE_RPC'''))

PATCHES.append((REPO_TEST, '''        val transport = ScriptedTransport()
            .respond(200, "[$feedRow]")
            .respond(200, "true")
            .respond(409, "{\\"message\\":\\"ALREADY_LIKED\\"}")
        val repo = repo(transport)
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        val liked = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, liked.likedByMe)
        TerminalReport.expectEquals(feature, 4, liked.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/like_social_post_v2", transport.requests[1].url)
        TerminalReport.expectEquals(feature, "{\\"p_post_id\\":\\"$post1\\"}", transport.requests[1].body.orEmpty())

        val unchanged = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, unchanged.likedByMe)
        TerminalReport.expectEquals(feature, 4, unchanged.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/unlike_social_post_v2", transport.requests[2].url)
        TerminalReport.step(feature, "like, then unlike conflicts")''',
'''        val transport = ScriptedTransport()
            .respond(200, "[$actorHumanRow,$actorOrgRow]")
            .respond(200, "[$feedRow]")
            .respond(200, "true")
            .respond(409, "{\\"message\\":\\"ALREADY_LIKED\\"}")
        val repo = repo(transport)
        TerminalReport.expectSuccess(feature, repo.loadActors())
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        // الشاشة بتبعت null للحساب الشخصي، والمستودع بيبعته كمعرّف هوية لأن
        // السيرفر بيرفض null.
        val liked = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, liked.likedByMe)
        TerminalReport.expectEquals(feature, 4, liked.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/like_social_post_v2", transport.requests[2].url)
        TerminalReport.expectEquals(
            feature,
            "{\\"p_post_id\\":\\"$post1\\",\\"p_actor_id\\":\\"$actorHuman\\"}",
            transport.requests[2].body.orEmpty()
        )

        val unchanged = TerminalReport.expectSuccess(feature, repo.toggleLike(post.id, null))
        TerminalReport.expectEquals(feature, true, unchanged.likedByMe)
        TerminalReport.expectEquals(feature, 4, unchanged.likeCount)
        TerminalReport.expectEquals(feature, base + "rest/v1/rpc/unlike_social_post_v2", transport.requests[3].url)
        TerminalReport.expectEquals(
            feature,
            "{\\"p_post_id\\":\\"$post1\\",\\"p_actor_id\\":\\"$actorHuman\\"}",
            transport.requests[3].body.orEmpty()
        )
        TerminalReport.step(feature, "like, then unlike conflicts")'''))

PATCHES.append((REPO_TEST, '''        TerminalReport.step(feature, "like, then unlike conflicts")
    }''',
'''        TerminalReport.step(feature, "like, then unlike conflicts")
    }

    @Test
    fun aLikeWithoutALoadedActorFailsBeforeTheNetwork() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, "[$feedRow]")
        val repo = repo(transport)
        val post = TerminalReport.expectSuccess(feature, repo.loadFeed(null, 5)).posts.single()

        val failure = failureOf(repo.toggleLike(post.id, null))
        TerminalReport.expectTrue(feature, failure is AppError.NotFound, "a missing actor is a not-found")
        TerminalReport.expectEquals(feature, 1, transport.requests.size)
        TerminalReport.step(feature, "no actor -> no call")
    }'''))


def patch_file(root, rel, edits):
    path = os.path.join(root, rel)
    if not os.path.isfile(path):
        return "missing: " + rel
    with open(path, encoding="utf-8") as handle:
        text = handle.read()
    original = text
    pending = []
    for old, new in edits:
        if new in text:
            continue
        if old in text:
            pending.append((old, new))
        else:
            return "anchor not found in " + rel + ": " + old.strip().splitlines()[0][:70]
    for old, new in pending:
        text = text.replace(old, new, 1)
    if text != original:
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(text)
        return "patched: " + rel
    return "unchanged: " + rel


def main() -> None:
    root = find_root()
    if root is None:
        print("app/ not found - run from the project root.")
        sys.exit(1)
    by_file = {}
    for rel, old, new in PATCHES:
        by_file.setdefault(rel, []).append((old, new))
    for rel, edits in by_file.items():
        print(patch_file(root, rel, edits))
    print("done.")


if __name__ == "__main__":
    main()
