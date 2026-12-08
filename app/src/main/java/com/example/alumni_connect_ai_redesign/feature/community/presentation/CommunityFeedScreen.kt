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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTab
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.dashedRoundedBorder
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.domain.model.AchievementHighlight
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.MemberSuggestion
import com.example.alumni_connect_ai_redesign.domain.model.PostAction
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor

/**
 * تغذية المجتمع (الإطار ٢٣) + لوحة خيارات المنشور (٢٤).
 *
 * الشاشة بتستقبل الحالة والأحداث بس؛ كل النداءات على [CommunityFeedViewModel].
 */
@Composable
fun CommunityFeedScreenRoute(
    viewModel: CommunityFeedViewModel,
    onOpenCreatePost: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    // الأحداث (نسخ رابط، رسالة، فشل) بتيجي من القناة مرة واحدة.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is CommunityFeedEvent.Share -> {
                    clipboard.setText(AnnotatedString(event.link))
                    viewModel.onShareHandled()
                }

                is CommunityFeedEvent.Notice -> {
                    val messageRes = when (event.notice) {
                        CommunityNotice.REPORT_SENT -> R.string.cm_notice_report_sent
                        CommunityNotice.LINK_COPIED -> R.string.cm_notice_link_copied
                        CommunityNotice.NOT_BUILT_YET -> R.string.cm_notice_soon
                        CommunityNotice.SAVED -> R.string.cm_notice_saved
                    }
                    Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
                }

                is CommunityFeedEvent.Failure -> Toast.makeText(
                    context,
                    plainString(context, event.error.messageRes()),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    CommunityFeedScreen(
        state = state,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadMore,
        onToggleLike = viewModel::onToggleLike,
        onCongratulate = viewModel::onCongratulate,
        onOpenActions = viewModel::onOpenActions,
        onDismissActions = viewModel::onDismissActions,
        onShare = viewModel::onShare,
        onReport = viewModel::onReport,
        onToggleSave = viewModel::onToggleSave,
        onDiscoverMembers = viewModel::onDiscoverMembers,
        onSearch = viewModel::onSearchUnavailable,
        onOpenCreatePost = onOpenCreatePost,
        onOpenThread = onOpenThread,
        onOpenOpportunity = onOpenOpportunity,
        onActAs = viewModel::onActAs,
        onSelectTab = onSelectTab
    )
}

@Composable
fun CommunityFeedScreen(
    state: CommunityFeedUiState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onToggleLike: (String) -> Unit,
    onCongratulate: () -> Unit,
    onOpenActions: (String) -> Unit,
    onDismissActions: () -> Unit,
    onShare: (String) -> Unit,
    onReport: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onDiscoverMembers: () -> Unit,
    onSearch: () -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenOpportunity: (String) -> Unit,
    onActAs: (String?) -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val highlight = state.highlight
    val suggestion = state.suggestion
    val actionsPost = state.actionsPost

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        CommunityHeader(onSearch = onSearch, onNewPost = onOpenCreatePost)

        Box(modifier = Modifier
            .weight(1f)
            .fillMaxWidth()) {
            when {
                state.isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppLoadingIndicator()
                }

                error != null -> AppErrorView(
                    error = error,
                    modifier = Modifier.fillMaxSize(),
                    onRetry = onRetry
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 2.dp,
                        bottom = 16.dp
                    )
                ) {
                    item(key = "head") {
                        Column {
                            LiveRow()

                            Spacer(modifier = Modifier.height(10.dp))
                            ComposerRow(
                                initial = appString(R.string.cm_my_initial),
                                hint = appString(R.string.cm_composer_hint),
                                onClick = onOpenCreatePost
                            )

                            if (state.showActingAs) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ActingAsBar(
                                    actors = state.actors,
                                    selectedId = state.actingAsId,
                                    onSelect = onActAs
                                )
                            }

                            val opportunity = state.opportunity
                            if (opportunity != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FeedOpportunityCardView(
                                    card = opportunity,
                                    onOpen = { onOpenOpportunity(opportunity.opportunityId) }
                                )
                            }

                            if (highlight != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HighlightCard(
                                    highlight = highlight,
                                    isBusy = state.isCongratulating,
                                    onCongratulate = onCongratulate
                                )
                            }
                        }
                    }

                    items(items = state.posts, key = { it.id }) { post ->
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            CommunityPostCard(
                                post = post,
                                isBusy = state.busyPostId == post.id,
                                onLike = { onToggleLike(post.id) },
                                // "تعليق" بيفتح خيط المنشور (الإطار ٢٦).
                                onComment = { onOpenThread(post.id) },
                                onMore = { onOpenActions(post.id) }
                            )
                        }
                    }

                    item(key = "tail") {
                        Column {
                            if (suggestion != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                SuggestionCard(
                                    suggestion = suggestion,
                                    onClick = onDiscoverMembers
                                )
                            }

                            if (state.hasMore) {
                                Spacer(modifier = Modifier.height(12.dp))
                                LoadMoreRow(
                                    isLoading = state.isLoadingMore,
                                    onLoadMore = onLoadMore
                                )
                            }

                            if (state.isEmpty) {
                                Spacer(modifier = Modifier.height(24.dp))
                                AppEmptyState(
                                    icon = R.drawable.ic_bubble,
                                    title = appString(R.string.cm_empty_title),
                                    body = appString(R.string.cm_empty_body)
                                )
                            }
                        }
                    }
                }
            }

            if (actionsPost != null) {
                // مفيش تعتيم في التصميم: طبقة شفافة بتقفل اللوحة عند اللمس برّه.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(role = Role.Button, onClick = onDismissActions)
                )
                PostActionsPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    onSave = { onToggleSave(actionsPost.id) },
                    onShare = { onShare(actionsPost.id) },
                    onReport = { onReport(actionsPost.id) }
                )
            }
        }

        AppTabBar(active = AppTab.COMMUNITY, onTabSelected = onSelectTab)
    }
}

/** شريط العنوان (`.bar` بارتفاع ٦٢): العنوان والجهة على اليمين، بحث وزر نشر جديد. */
@Composable
private fun CommunityHeader(
    onSearch: () -> Unit,
    onNewPost: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appString(R.string.cm_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 28.sp,
                    letterSpacing = (-0.01).sp
                ),
                color = palette.ink,
                maxLines = 1
            )
            Text(
                text = appString(R.string.cm_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                ),
                color = palette.inkTertiary,
                maxLines = 1
            )
        }

        IconAction(
            icon = R.drawable.ic_search,
            description = appString(R.string.cm_search),
            onClick = onSearch
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(palette.primary)
                .clickable(role = Role.Button, onClick = onNewPost),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_plus),
                contentDescription = appString(R.string.cm_new_post),
                tint = palette.card,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/** زر أيقونة (`.ibtn`): ٣٦dp ودايرة شفافة. */

/** سطر "تغذية المجتمع" (`.live`) + مجموعة الصور الرمزية. */
@Composable
private fun LiveRow() {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(AppTokens.Sage.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AppTokens.Sage)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = appString(R.string.cm_live),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = AppFontFamily.sans,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp
                ),
                color = AppTokens.Sage,
                maxLines = 1
            )
        }

        AvatarCluster(initials = listOf("أ", "م", "ه"))
    }
}

/** مجموعة صور رمزية متراكبة ٢٢dp بحد ١.٥dp — التصميم بيعرضها LTR. */
@Composable
private fun AvatarCluster(
    initials: List<String>,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val tints = listOf(palette.primary, AppTokens.AvatarSoft, AppTokens.AvatarSoftAlt)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy((-7).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            initials.forEachIndexed { index, initial ->
                AppAvatar(
                    initial = initial,
                    size = 22.dp,
                    background = tints[index % tints.size],
                    contentColor = if (index == 0) palette.card else palette.inkSecondary,
                    modifier = Modifier
                        .zIndex(index.toFloat())
                        .border(width = 1.5.dp, color = palette.card, shape = CircleShape)
                )
            }
        }
    }
}

/** سطر "شارك إنجازًا…" (`.card` بحشو ٩×١١) — بيفتح شاشة إنشاء منشور. */
@Composable
private fun ComposerRow(
    initial: String,
    hint: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        AppAvatar(initial = initial, size = 30.dp, background = palette.primary, contentColor = palette.card)
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
            color = palette.inkQuaternary,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_image),
            contentDescription = appString(R.string.cm_composer_image),
            tint = palette.inkQuaternary,
            modifier = Modifier.size(16.dp)
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_cal),
            contentDescription = appString(R.string.cm_composer_event),
            tint = palette.inkQuaternary,
            modifier = Modifier.size(16.dp)
        )
    }
}

/** بطاقة الإنجاز الداكنة (`.feat`) بتدرّج ١٣٥ درجة ودائرة زخرفية. */
@Composable
private fun HighlightCard(
    highlight: AchievementHighlight,
    isBusy: Boolean,
    onCongratulate: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f to AppTokens.FeatStart,
                        0.55f to AppTokens.FeatMiddle,
                        1f to AppTokens.FeatEnd
                    )
                )
            )
    ) {
        // الدائرة الزخرفية `::after` — ١٣٠dp على الحافة العلوية النهائية.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 34.dp, y = (-46).dp)
                .size(130.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.07f))
        )

        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = highlight.eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        lineHeight = 12.sp,
                        letterSpacing = 0.18.sp
                    ),
                    color = AppTokens.OnFeat.copy(alpha = 0.62f),
                    maxLines = 1
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_spark),
                    contentDescription = null,
                    tint = AppTokens.BrassLight,
                    modifier = Modifier.size(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                AppAvatar(
                    initial = highlight.initial,
                    size = 30.dp,
                    background = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = highlight.personName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = highlight.message,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp
                        ),
                        color = AppTokens.OnFeat.copy(alpha = 0.78f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.30f),
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable(enabled = !isBusy, role = Role.Button, onClick = onCongratulate)
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_heart),
                        contentDescription = null,
                        tint = AppTokens.BrassLight,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = congratsLabel(highlight.congratsCount),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        ),
                        color = Color.White
                    )
                }

                Text(
                    text = highlight.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 14.sp
                    ),
                    color = AppTokens.OnFeat.copy(alpha = 0.60f),
                    maxLines = 1
                )
            }
        }
    }
}

/** منشور واحد (`.post`). */

/** صورة رمزية للمنشور: الجهة مربع بأيقونة مبنى، والشخص دايرة بحرفه. */

/**
 * موضع صورة المنشور (١٠٤dp بحواف ٩dp).
 *
 * المشروع مفيش فيه مكتبة تحميل صور (Coil)، فالمكان بيترسم كسطح محايد بأيقونة
 * صورة. الرابط نفسه موجود في [CommunityPost.mediaUrl] وجاهز لما نضيف المكتبة.
 */

/** عنصر تفاعل في `.rxn`: أيقونة ١٤dp ونص ١٠.٥dp. */

/** اقتراح تواصل (كارت رمادي بحد متقطّع). */
@Composable
private fun SuggestionCard(
    suggestion: MemberSuggestion,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.paper)
            .dashedRoundedBorder(color = palette.line, radius = 14.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        AvatarCluster(initials = suggestion.initials)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.title,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp
                ),
                color = palette.ink,
                maxLines = 1
            )
            Text(
                text = suggestion.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 14.sp
                ),
                color = palette.inkTertiary,
                maxLines = 1
            )
        }

        Text(
            text = appString(R.string.cm_discover_cta),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp
            ),
            color = palette.primary,
            maxLines = 1
        )
    }
}

/**
 * لوحة خيارات المنشور (الإطار ٢٤): كارت مثبّت فوق شريط التبويبات، بدون تعتيم.
 *
 * «حفظ المنشور» مرسوم في التصميم كـ «قريبًا» وبيوصف نفسه بأنه حقّ محفوظ ينتظر
 * دعم الخادم، فبيتعرض مقفول بشارة ولا بيبعت أي أمر للمستودع.
 */

/** صف في لوحة الخيارات (`.lrow`): أيقونة ١٦dp، عنوان ١٢dp وسطر توضيحي. */

/** "تحميل المزيد" — زر نصي بسيط تحت التغذية. */
@Composable
private fun LoadMoreRow(
    isLoading: Boolean,
    onLoadMore: () -> Unit
) {
    val palette = LocalAppPalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            AppLoadingIndicator(size = 18.dp)
        } else {
            Text(
                text = appString(R.string.cm_load_more),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onLoadMore)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
