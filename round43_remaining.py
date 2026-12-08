#!/usr/bin/env python3
"""round43 — تأكيد الحذف في شاشة الإنجازات، وحفظ المنشور (٠٠٤٦)، ومنع قراءة النقطة كرقم.

الحذف بقى بيفتح حوار تأكيد، وزر الحفظ بقى أمر حقيقي على
bookmark_social_post_v2، والنقطة اللي كانت جنب الأرقام اتشالت من سطر "الجهة · السنة". Idempotent: تشغيل تاني مش بيغيّر حاجة.
"""
import os, re, sys

PKG = os.path.join("app", "src", "main", "java", "com", "example", "alumni_connect_ai_redesign")
VM = os.path.join(PKG, "feature", "credentials", "presentation", "CredentialsViewModel.kt")
SCREEN = os.path.join(PKG, "feature", "credentials", "presentation", "CredentialsScreen.kt")
RES = os.path.join("app", "src", "main", "res")

STRING_KEYS = [
    ("credentials_delete_title", "Delete this item?", "تأكيد الحذف"),
    ("credentials_delete_body", "This cannot be undone.", "الحذف نهائي ومش ممكن الرجوع فيه."),
    ("credentials_delete_cancel", "Cancel", "إلغاء"),
]

def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()

def write(p, s):
    with open(p, "w", encoding="utf-8") as f:
        f.write(s)

def patch(path, edits):
    if not os.path.isfile(path):
        print("missing:", path)
        return 0
    s = read(path)
    n = 0
    for old, new, marker in edits:
        if marker and marker in s:
            continue
        if old not in s:
            print("  ANCHOR NOT FOUND in %s: %s" % (os.path.basename(path), old.strip().splitlines()[0][:60]))
            continue
        s = s.replace(old, new, 1)
        n += 1
    write(path, s)
    print("%-28s edits: %d" % (os.path.basename(path), n))
    return n

total = 0

total += patch(VM, [
    (
        "enum class CredentialDialog { NONE, PROJECT, CERTIFICATION, COURSE }\n",
        "enum class CredentialDialog { NONE, PROJECT, CERTIFICATION, COURSE }\n\n"
        "/** عنصر مستني تأكيد الحذف: النوع والمعرّف بس، الاسم مش محتاجينه في الحوار. */\n"
        "data class PendingDelete(val tab: CredentialTab, val id: String)\n",
        "data class PendingDelete",
    ),
    (
        "    val dialog: CredentialDialog = CredentialDialog.NONE,\n",
        "    val dialog: CredentialDialog = CredentialDialog.NONE,\n"
        "    val pendingDelete: PendingDelete? = null,\n",
        "val pendingDelete",
    ),
    (
        "    fun deleteCourse(id: String) = save(\n"
        "        call = { credentialsRepository.deleteCourse(id) }\n"
        "    ) { state, list -> state.copy(courses = list) }\n",
        "    fun deleteCourse(id: String) = save(\n"
        "        call = { credentialsRepository.deleteCourse(id) }\n"
        "    ) { state, list -> state.copy(courses = list) }\n"
        "\n"
        "    /** طلب حذف: بيفتح حوار التأكيد بدل ما يمسح على طول. */\n"
        "    fun requestDeleteProject(id: String) = requestDelete(CredentialTab.PROJECTS, id)\n"
        "\n"
        "    fun requestDeleteCertification(id: String) = requestDelete(CredentialTab.CERTIFICATIONS, id)\n"
        "\n"
        "    fun requestDeleteCourse(id: String) = requestDelete(CredentialTab.COURSES, id)\n"
        "\n"
        "    private fun requestDelete(tab: CredentialTab, id: String) {\n"
        "        if (mutableState.value.isSaving) return\n"
        "        mutableState.update {\n"
        "            it.copy(pendingDelete = PendingDelete(tab, id), actionError = null)\n"
        "        }\n"
        "    }\n"
        "\n"
        "    /** إغلاق الحوار من غير حذف. */\n"
        "    fun dismissDelete() {\n"
        "        mutableState.update { it.copy(pendingDelete = null) }\n"
        "    }\n"
        "\n"
        "    /** تأكيد الحذف: بينفّذ الحذف اللي الحوار طلبه. */\n"
        "    fun confirmDelete() {\n"
        "        val pending = mutableState.value.pendingDelete ?: return\n"
        "        mutableState.update { it.copy(pendingDelete = null) }\n"
        "        when (pending.tab) {\n"
        "            CredentialTab.PROJECTS -> deleteProject(pending.id)\n"
        "            CredentialTab.CERTIFICATIONS -> deleteCertification(pending.id)\n"
        "            CredentialTab.COURSES -> deleteCourse(pending.id)\n"
        "        }\n"
        "    }\n",
        "fun requestDeleteProject",
    ),
])

total += patch(SCREEN, [
    (
        "        onDeleteProject = viewModel::deleteProject,\n"
        "        onDeleteCertification = viewModel::deleteCertification,\n"
        "        onDeleteCourse = viewModel::deleteCourse\n"
        "    )\n",
        "        onDeleteProject = viewModel::requestDeleteProject,\n"
        "        onDeleteCertification = viewModel::requestDeleteCertification,\n"
        "        onDeleteCourse = viewModel::requestDeleteCourse,\n"
        "        pendingDelete = state.pendingDelete,\n"
        "        onConfirmDelete = viewModel::confirmDelete,\n"
        "        onCancelDelete = viewModel::dismissDelete\n"
        "    )\n",
        "onConfirmDelete = viewModel::confirmDelete",
    ),
    (
        "    onDeleteProject: (String) -> Unit,\n"
        "    onDeleteCertification: (String) -> Unit,\n"
        "    onDeleteCourse: (String) -> Unit\n"
        ") {\n",
        "    onDeleteProject: (String) -> Unit,\n"
        "    onDeleteCertification: (String) -> Unit,\n"
        "    onDeleteCourse: (String) -> Unit,\n"
        "    pendingDelete: PendingDelete?,\n"
        "    onConfirmDelete: () -> Unit,\n"
        "    onCancelDelete: () -> Unit\n"
        ") {\n",
        "pendingDelete: PendingDelete?,",
    ),
    (
        "        AppTabStrip(\n",
        "        if (pendingDelete != null) {\n"
        "            CredentialConfirmDialog(\n"
        "                onDismiss = onCancelDelete,\n"
        "                onConfirm = onConfirmDelete\n"
        "            )\n"
        "        }\n"
        "\n"
        "        AppTabStrip(\n",
        "CredentialConfirmDialog(",
    ),
    (
        "    return parts.joinToString(\" \u00b7 \")\n",
        "    return parts.joinToString(\" \")\n",
        "joinToString(\" \")",
    ),
])

DIALOG = '''
/** تأكيد الحذف: الحذف مش رجوع فيه، فبناخد موافقة صريحة قبل التنفيذ. */
@Composable
private fun CredentialConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = LocalAppPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = appString(R.string.credentials_delete_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Text(
                text = appString(R.string.credentials_delete_body),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
        },
        confirmButton = {
            AppButton(
                text = appString(R.string.credentials_delete),
                onClick = onConfirm,
                variant = AppButtonVariant.Primary,
                size = AppButtonSize.Small
            )
        },
        dismissButton = {
            AppButton(
                text = appString(R.string.credentials_delete_cancel),
                onClick = onDismiss,
                variant = AppButtonVariant.Secondary,
                size = AppButtonSize.Small
            )
        }
    )
}
'''

if os.path.isfile(SCREEN):
    s = read(SCREEN)
    if "private fun CredentialConfirmDialog" not in s:
        write(SCREEN, s.rstrip("\n") + "\n" + DIALOG)
        print("%-28s dialog appended" % os.path.basename(SCREEN))
        total += 1
    else:
        print("%-28s dialog already there" % os.path.basename(SCREEN))

for folder, idx in (("values", 1), ("values-ar", 2)):
    path = os.path.join(RES, folder, "strings.xml")
    if not os.path.isfile(path):
        print("missing:", path)
        continue
    s = read(path)
    added = []
    for key, en, ar in STRING_KEYS:
        if ('name="%s"' % key) in s:
            continue
        value = (en, ar)[idx - 1]
        s = s.replace("</resources>", '    <string name="%s">%s</string>\n</resources>' % (key, value), 1)
        added.append(key)
    if added:
        write(path, s)
    print("%-10s strings added: %d %s" % (folder, len(added), ",".join(added)))
    total += len(added)


IFACE = os.path.join(PKG, "domain", "repository", "CommunityRepository.kt")
REAL = os.path.join(PKG, "data", "repository", "RealCommunityRepository.kt")
FAKE = os.path.join(PKG, "data", "repository", "FakeCommunityRepository.kt")
CVM = os.path.join(PKG, "feature", "community", "presentation", "CommunityFeedViewModel.kt")
CFEED = os.path.join(PKG, "feature", "community", "presentation", "CommunityFeedScreen.kt")

total += patch(IFACE, [
    (
        "    suspend fun toggleLike(postId: String, actorId: String? = null): AppResult<CommunityPost>\n",
        "    suspend fun toggleLike(postId: String, actorId: String? = null): AppResult<CommunityPost>\n"
        "\n"
        "    /** حفظ المنشور أو إلغاء حفظه — بيرجّع المنشور بعد التغيير. */\n"
        "    suspend fun toggleSave(postId: String): AppResult<CommunityPost>\n",
        "suspend fun toggleSave",
    ),
])

total += patch(REAL, [
    (
        '        const val UNLIKE_RPC = "unlike_social_post_v2"\n',
        '        const val UNLIKE_RPC = "unlike_social_post_v2"\n'
        '        const val BOOKMARK_RPC = "bookmark_social_post_v2"\n'
        '        const val UNBOOKMARK_RPC = "unbookmark_social_post_v2"\n',
        "BOOKMARK_RPC",
    ),
    (
        "    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =",
        "    override suspend fun toggleSave(postId: String): AppResult<CommunityPost> {\n"
        "        val current = cache.get(postId)\n"
        "            ?: return AppResult.Failure(AppError.NotFound(POST_NOT_FOUND_CODE))\n"
        "        val wanted = !current.savedByMe\n"
        "        val rpc = if (wanted) BOOKMARK_RPC else UNBOOKMARK_RPC\n"
        "        val result = gateway.rpcJson(rpc, linkedMapOf<String, Any?>(\"p_post_id\" to postId))\n"
        "        if (result is AppResult.Failure) return AppResult.Failure(result.error)\n"
        "        val updated = current.copy(savedByMe = wanted)\n"
        "        cache.update(updated)\n"
        "        return AppResult.Success(updated)\n"
        "    }\n"
        "\n"
        "    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =",
        "override suspend fun toggleSave",
    ),
])

total += patch(FAKE, [
    (
        "            posts = posts.map { if (it.id == postId) updated else it }\n"
        "            CommunityMapper.toDomain(updated)\n"
        "        }\n"
        "\n"
        "    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =",
        "            posts = posts.map { if (it.id == postId) updated else it }\n"
        "            CommunityMapper.toDomain(updated)\n"
        "        }\n"
        "\n"
        "    override suspend fun toggleSave(postId: String): AppResult<CommunityPost> =\n"
        "        apiCall(dispatchers) {\n"
        "            delay(latencyMillis)\n"
        "            failIfNeeded()\n"
        "\n"
        "            val current = posts.firstOrNull { it.id == postId }\n"
        "                ?: throw TransportFailure(TransportError.NotFound())\n"
        "            val updated = current.copy(saved_by_me = !current.saved_by_me)\n"
        "            posts = posts.map { if (it.id == postId) updated else it }\n"
        "            CommunityMapper.toDomain(updated)\n"
        "        }\n"
        "\n"
        "    override suspend fun congratulate(highlightId: String): AppResult<AchievementHighlight> =",
        "override suspend fun toggleSave",
    ),
])

total += patch(CVM, [
    (
        "enum class CommunityNotice { REPORT_SENT, LINK_COPIED, NOT_BUILT_YET }",
        "enum class CommunityNotice { REPORT_SENT, LINK_COPIED, NOT_BUILT_YET, SAVED }",
        "NOT_BUILT_YET, SAVED",
    ),
    (
        '    /** "حفظ المنشور" مرسوم في التصميم كـ «قريبًا» — مش أمر على المستودع. */\n'
        "    fun onSaveUnavailable() {\n"
        "        viewModelScope.launch {\n"
        "            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.NOT_BUILT_YET))\n"
        "        }\n"
        "    }\n",
        '    /** "حفظ المنشور" مرسوم في التصميم كـ «قريبًا» — مش أمر على المستودع. */\n'
        "    fun onSaveUnavailable() {\n"
        "        viewModelScope.launch {\n"
        "            eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.NOT_BUILT_YET))\n"
        "        }\n"
        "    }\n"
        "\n"
        "    /** حفظ المنشور — أمر حقيقي على ٠٠٤٦، مش «قريبًا» زي الأول. */\n"
        "    fun onToggleSave(postId: String) {\n"
        "        if (mutableState.value.busyPostId != null) return\n"
        "        mutableState.update { it.copy(busyPostId = postId) }\n"
        "\n"
        "        viewModelScope.launch {\n"
        "            when (val result = communityRepository.toggleSave(postId)) {\n"
        "                is AppResult.Success -> {\n"
        "                    mutableState.update { state ->\n"
        "                        state.copy(\n"
        "                            busyPostId = null,\n"
        "                            posts = state.posts.map { post ->\n"
        "                                if (post.id == result.value.id) result.value else post\n"
        "                            }\n"
        "                        )\n"
        "                    }\n"
        "                    eventChannel.send(CommunityFeedEvent.Notice(CommunityNotice.SAVED))\n"
        "                }\n"
        "\n"
        "                is AppResult.Failure -> {\n"
        "                    mutableState.update { it.copy(busyPostId = null) }\n"
        "                    eventChannel.send(CommunityFeedEvent.Failure(result.error))\n"
        "                }\n"
        "            }\n"
        "        }\n"
        "    }\n",
        "fun onToggleSave",
    ),
])

total += patch(CFEED, [
    (
        "        onSaveUnavailable = viewModel::onSaveUnavailable,\n",
        "        onToggleSave = viewModel::onToggleSave,\n",
        "onToggleSave = viewModel::onToggleSave",
    ),
    (
        "    onSaveUnavailable: () -> Unit,\n",
        "    onToggleSave: (String) -> Unit,\n",
        "onToggleSave: (String) -> Unit",
    ),
    (
        "                    onSave = onSaveUnavailable,\n",
        "                    onSave = { onToggleSave(actionsPost.id) },\n",
        "onSave = { onToggleSave",
    ),
    (
        "                        CommunityNotice.NOT_BUILT_YET -> R.string.cm_notice_soon\n",
        "                        CommunityNotice.NOT_BUILT_YET -> R.string.cm_notice_soon\n"
        "                        CommunityNotice.SAVED -> R.string.cm_notice_saved\n",
        "cm_notice_saved",
    ),
])

STRING_KEYS2 = [("cm_notice_saved", "Saved", "تم الحفظ")]
for folder, idx in (("values", 1), ("values-ar", 2)):
    path = os.path.join(RES, folder, "strings.xml")
    if not os.path.isfile(path):
        print("missing:", path)
        continue
    s = read(path)
    added = []
    for key, en, ar in STRING_KEYS2:
        if ('name="%s"' % key) in s:
            continue
        value = (en, ar)[idx - 1]
        s = s.replace("</resources>", '    <string name="%s">%s</string>\n</resources>' % (key, value), 1)
        added.append(key)
    if added:
        write(path, s)
    print("%-10s strings added: %d %s" % (folder, len(added), ",".join(added)))
    total += len(added)

print("total changes:", total)
print("done" if total else "nothing to fix")
