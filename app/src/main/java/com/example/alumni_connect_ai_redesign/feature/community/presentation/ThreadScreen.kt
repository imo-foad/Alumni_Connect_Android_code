package com.example.alumni_connect_ai_redesign.feature.community.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.ThreadComment
import com.example.alumni_connect_ai_redesign.domain.model.ThreadReply

/**
 * خيط المنشور (الإطار ٢٦) + الردود المتفرعة بمستوى واحد (٢٧).
 *
 * الشاشة بتستقبل الحالة والأحداث بس؛ كل النداءات على [ThreadViewModel].
 * المسار: `community/{postId}/thread`، والرجوع بيرجّع للتغذية.
 */
@Composable
fun ThreadScreenRoute(
    viewModel: ThreadViewModel,
    onBack: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val draftErrorText: String? = state.draftError?.let { commentDraftErrorText(it) }

    // كل حدث لمرة واحدة بييجي من القناة مرة واحدة بالظبط: نسخ الرابط،
    // رسالة نجاح، أو رسالة فشل. مفيش حدث متخزن في الحالة فمفيش تكرار بعد
    // تدوير الشاشة ولا رسالة بتضيع.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is ThreadEvent.Share -> {
                    clipboard.setText(AnnotatedString(event.link))
                    viewModel.onShareHandled()
                }

                is ThreadEvent.Notice -> {
                    val messageRes = when (event.notice) {
                        ThreadNotice.REPORT_SENT -> R.string.cm_notice_report_sent
                        ThreadNotice.COMMENT_DELETED -> R.string.th_notice_deleted
                        ThreadNotice.LINK_COPIED -> R.string.cm_notice_link_copied
                        ThreadNotice.NOT_BUILT_YET -> R.string.cm_notice_soon
                    }
                    Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
                }

                is ThreadEvent.Failure -> Toast.makeText(
                    context,
                    plainString(context, event.error.messageRes()),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(draftErrorText) {
        if (draftErrorText == null) return@LaunchedEffect
        Toast.makeText(context, draftErrorText, Toast.LENGTH_SHORT).show()
        viewModel.onDraftErrorShown()
    }

    ThreadScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onDraftChange = viewModel::onDraftChange,
        onSend = viewModel::onSend,
        onActAs = viewModel::onActAs,
        onStartReply = viewModel::onStartReply,
        onCancelReply = viewModel::onCancelReply,
        onToggleCommentLike = viewModel::onToggleCommentLike,
        onLoadReplies = viewModel::onLoadReplies,
        onReportComment = viewModel::onReportComment,
        onDeleteComment = viewModel::onDeleteComment,
        onTogglePostLike = viewModel::onTogglePostLike,
        onOpenPostActions = viewModel::onOpenPostActions,
        onDismissPostActions = viewModel::onDismissPostActions,
        onSharePost = viewModel::onSharePost,
        onReportPost = viewModel::onReportPost,
        onSaveUnavailable = viewModel::onSaveUnavailable,
        onSearch = viewModel::onSearchUnavailable,
        onSelectTab = onSelectTab
    )
}

@Composable
fun ThreadScreen(
    state: ThreadUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onActAs: (String?) -> Unit,
    onStartReply: (String) -> Unit,
    onCancelReply: () -> Unit,
    onToggleCommentLike: (String) -> Unit,
    onLoadReplies: (String) -> Unit,
    onReportComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onTogglePostLike: () -> Unit,
    onOpenPostActions: () -> Unit,
    onDismissPostActions: () -> Unit,
    onSharePost: () -> Unit,
    onReportPost: () -> Unit,
    onSaveUnavailable: () -> Unit,
    onSearch: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val post = state.post
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.cm_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back),
            trailing = {
                IconAction(
                    icon = R.drawable.ic_search,
                    description = appString(R.string.cm_search),
                    onClick = onSearch
                )
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppLoadingIndicator()
                }

                error != null && post == null -> AppErrorView(
                    error = error,
                    modifier = Modifier.fillMaxSize(),
                    onRetry = onRetry
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 14.dp
                    )
                ) {
                    if (post != null) {
                        item(key = "post") {
                            CommunityPostCard(
                                post = post,
                                isBusy = state.isPostBusy,
                                onLike = onTogglePostLike,
                                // جوه الخيط "تعليق" بيرجّع المؤشر لمربع الكتابة.
                                onComment = { focusRequester.requestFocus() },
                                onMore = onOpenPostActions
                            )
                        }
                    }

                    item(key = "composer") {
                        if (state.showActingAs) {
                            ActingAsBar(
                                actors = state.actors,
                                selectedId = state.actingAsId,
                                onSelect = onActAs,
                                modifier = Modifier.padding(top = 9.dp)
                            )
                        }
                        CommentComposer(
                            draft = state.draft,
                            replyingToName = state.replyingTo?.author?.displayName,
                            canSend = state.canSend,
                            isSending = state.isSending,
                            focusRequester = focusRequester,
                            onDraftChange = onDraftChange,
                            onSend = onSend,
                            onCancelReply = onCancelReply
                        )
                    }

                    items(items = state.comments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            isBusy = comment.id in state.busyCommentIds,
                            isLoadingReplies = comment.id in state.loadingRepliesFor,
                            canLike = state.canLikeComments,
                            onLike = { onToggleCommentLike(comment.id) },
                            onReply = { onStartReply(comment.id) },
                            onReport = { onReportComment(comment.id) },
                            onDelete = { onDeleteComment(comment.id) },
                            onLoadReplies = { onLoadReplies(comment.id) }
                        )
                    }

                    item(key = "tail") {
                        Column {
                            if (state.hasMore) {
                                MoreLink(
                                    label = moreCommentsLabel(state.remainingCount),
                                    isLoading = state.isLoadingMore,
                                    onClick = onLoadMore
                                )
                            }

                            if (state.isEmpty) {
                                Spacer(modifier = Modifier.height(24.dp))
                                AppEmptyState(
                                    icon = R.drawable.ic_bubble,
                                    title = appString(R.string.th_empty_title),
                                    body = appString(R.string.th_empty_body)
                                )
                            }
                        }
                    }
                }
            }

            if (state.postActionsVisible && post != null) {
                // نفس سلوك التغذية: طبقة شفافة بتقفل اللوحة عند اللمس برّه.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(role = Role.Button, onClick = onDismissPostActions)
                )
                PostActionsPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    onSave = onSaveUnavailable,
                    onShare = onSharePost,
                    onReport = onReportPost
                )
            }
        }

        AppTabBar(active = AppTab.COMMUNITY, onTabSelected = onSelectTab)
    }
}

/**
 * مربع التعليق (`.cbox`): صورة المستخدم ٣٠dp، حقل ٣٨dp بحد ١dp، وزر إرسال
 * بلون `--blue`. لو فيه تعليق مختار للرد، بتظهر فوقه لافتة "بترد على …" مع إلغاء.
 */
@Composable
private fun CommentComposer(
    draft: String,
    replyingToName: String?,
    canSend: Boolean,
    isSending: Boolean,
    focusRequester: FocusRequester,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onCancelReply: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)

    Column(modifier = Modifier.padding(top = 9.dp)) {
        if (replyingToName != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = replyingToLabel(replyingToName),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = AppFontFamily.sans,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp
                    ),
                    color = palette.primary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = appString(R.string.th_cancel_reply),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = AppFontFamily.sans,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button, onClick = onCancelReply)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppAvatar(
                initial = appString(R.string.cm_my_initial),
                size = 30.dp,
                shape = AppAvatarShape.CIRCLE,
                background = palette.primary,
                contentColor = palette.card
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(shape)
                    .background(palette.card)
                    .border(width = 1.dp, color = palette.line, shape = shape)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        color = palette.ink
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                if (draft.isEmpty()) {
                    Text(
                        text = appString(
                            if (replyingToName == null) {
                                R.string.th_composer_hint
                            } else {
                                R.string.th_reply_hint
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = palette.inkQuaternary,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSend),
                contentAlignment = Alignment.Center
            ) {
                if (isSending) {
                    AppLoadingIndicator(size = 16.dp)
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_send),
                        contentDescription = appString(R.string.th_send),
                        tint = if (canSend) palette.primary else palette.inkQuaternary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

/** تعليق واحد (`.cmt`) وردوده المتفرعة تحته (`.cmt.reply`). */
@Composable
private fun CommentRow(
    comment: ThreadComment,
    isBusy: Boolean,
    isLoadingReplies: Boolean,
    canLike: Boolean,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onLoadReplies: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PostAuthorAvatar(author = comment.author)

            Column(modifier = Modifier.weight(1f)) {
                CommentWhoRow(
                    name = comment.author.displayName,
                    isVerified = comment.author.isVerified,
                    timeLabel = commentTimeLabel(comment.postedAt)
                )

                Text(
                    text = comment.body,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 18.7.sp
                    ),
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(top = 1.dp)
                )

                Row(
                    modifier = Modifier.padding(top = 2.dp, start = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetaAction(
                        text = appString(R.string.th_reply),
                        color = palette.primary,
                        onClick = onReply
                    )

                    if (comment.isMine) {
                        // التصميم بيرسم "تعديل" رمادي مش إجراء (مفيش عقد تعديل).
                        Text(
                            text = appString(R.string.th_edit),
                            style = metaStyle(),
                            color = palette.inkTertiary
                        )
                        MetaAction(
                            text = appString(R.string.th_delete),
                            color = palette.inkTertiary,
                            onClick = onDelete
                        )
                    } else {
                        if (canLike) {
                            MetaAction(
                                text = commentLikeLabel(comment.likeCount),
                                color = if (comment.likedByMe) palette.primary else palette.inkTertiary,
                                enabled = !isBusy,
                                onClick = onLike
                            )
                        }
                        MetaAction(
                            text = appString(R.string.th_report),
                            color = palette.inkTertiary,
                            onClick = onReport
                        )
                    }
                }
            }
        }

        comment.replies.forEach { reply ->
            ReplyRow(reply = reply)
        }

        if (comment.hasMoreReplies) {
            MoreLink(
                label = moreRepliesLabel(comment.replyCount - comment.replies.size),
                isLoading = isLoadingReplies,
                onClick = onLoadReplies,
                startPadding = REPLY_INDENT
            )
        }
    }
}

/** رد واحد تحت التعليق: مسافة ٢٦dp وخط رأسي على الجنب، ومن غير سطر إجراءات. */
@Composable
private fun ReplyRow(reply: ThreadReply) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = REPLY_INDENT, top = 6.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // الخط الرأسي جنب الرد (`.cmt.reply` border-inline-start) بطول الرد نفسه.
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AppTokens.Line2)
        )

        PostAuthorAvatar(author = reply.author)

        Column(modifier = Modifier.weight(1f)) {
            CommentWhoRow(
                name = reply.author.displayName,
                isVerified = reply.author.isVerified,
                timeLabel = commentTimeLabel(reply.postedAt)
            )

            Text(
                text = reply.body,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 18.7.sp
                ),
                color = palette.inkSecondary,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}

/** سطر الاسم والوقت (`.who`): الاسم على اليمين والوقت على الطرف التاني. */
@Composable
private fun CommentWhoRow(
    name: String,
    isVerified: Boolean,
    timeLabel: String
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 15.sp
                ),
                color = palette.ink,
                maxLines = 1
            )
            if (isVerified) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = appString(R.string.cm_verified),
                    tint = AppTokens.Sage,
                    modifier = Modifier.size(10.dp)
                )
            }
        }

        Text(
            text = timeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = AppFontFamily.mono,
                fontSize = 9.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp
            ),
            color = palette.inkTertiary,
            maxLines = 1
        )
    }
}

/** إجراء نصي في سطر الميتا تحت التعليق (`.meta`). */
@Composable
private fun MetaAction(
    text: String,
    color: Color,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Text(
        text = text,
        style = metaStyle(),
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 1.dp)
    )
}

@Composable
private fun metaStyle() = MaterialTheme.typography.labelSmall.copy(
    fontFamily = AppFontFamily.sans,
    fontSize = 9.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.sp
)

/** لينك "عرض …" الأزرق في نص الشاشة (تحت التعليقات أو تحت الردود). */
@Composable
private fun MoreLink(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    startPadding: Dp = 0.dp
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, top = 2.dp),
        contentAlignment = if (startPadding > 0.dp) Alignment.CenterStart else Alignment.Center
    ) {
        if (isLoading) {
            AppLoadingIndicator(size = 16.dp)
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = AppFontFamily.sans,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = palette.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/** مسافة الرد المتفرّع داخل التعليق (`.cmt.reply` margin-inline-start: 26px). */
private val REPLY_INDENT = 26.dp

