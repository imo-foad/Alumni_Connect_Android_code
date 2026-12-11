package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppAvatarShape
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.CommunityPost
import com.example.alumni_connect_ai_redesign.domain.model.PostAction
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import androidx.compose.ui.layout.ContentScale

/**
 * كارت المنشور (`.post`) ولوحة خياراته (٢٤) — مشترك بين التغذية (٢٣) والخيط (٢٦).
 *
 * التغذية والخيط بيعرضوا نفس الكارت بنفس المقاسات، والفارق الوحيد إن زر
 * "تعليق" في التغذية بيفتح الخيط، وجوه الخيط بيرجّع المؤشر لمربع الكتابة.
 */

@Composable
internal fun CommunityPostCard(
    post: CommunityPost,
    isBusy: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onMore: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            PostAuthorAvatar(author = post.author)

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.author.displayName,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 16.sp
                        ),
                        color = palette.ink,
                        maxLines = 1
                    )
                    if (post.author.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = appString(R.string.cm_verified),
                            tint = AppTokens.Sage,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Text(
                    text = postSubtitleLabel(channelLabel = post.channelLabel, postedAt = post.postedAt),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 14.sp
                    ),
                    color = palette.inkTertiary,
                    maxLines = 1
                )
            }

            IconAction(
                icon = R.drawable.ic_more,
                description = appString(R.string.cm_post_options),
                onClick = onMore,
                boxSize = 28.dp,
                iconSize = 16.dp,
                tint = palette.inkQuaternary
            )
        }

        Text(
            text = post.body,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 21.6.sp
            ),
            color = palette.inkSecondary,
            modifier = Modifier.padding(top = 7.dp)
        )

        if (post.mediaUrl != null) {
            SubcomposeAsyncImage(
                model = post.mediaUrl,
                contentDescription = appString(R.string.cm_media_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(104.dp)
                    .clip(shape)
                    .border(width = 1.dp, color = palette.line, shape = shape),
                contentScale = ContentScale.Crop
            ) {
                val state = painter.state
                if (state is AsyncImagePainter.State.Loading || state is AsyncImagePainter.State.Error) {
                    PostMediaPlaceholder()
                } else {
                    SubcomposeAsyncImageContent()
                }
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = AppTokens.Line2,
            modifier = Modifier.padding(top = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ReactionItem(
                icon = R.drawable.ic_heart,
                label = likeLabel(post.likeCount),
                active = post.likedByMe,
                enabled = !isBusy,
                onClick = onLike
            )
            ReactionItem(
                icon = R.drawable.ic_bubble,
                label = commentLabel(post.commentCount),
                active = false,
                enabled = true,
                onClick = onComment
            )
            ReactionItem(
                icon = R.drawable.ic_share,
                label = appString(R.string.cm_share),
                active = false,
                enabled = false,
                onClick = {}
            )
        }
    }
}

@Composable
internal fun PostAuthorAvatar(author: SocialActor) {
    val palette = LocalAppPalette.current

    if (author.isOrganization) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(palette.paperSecondary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_building),
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    } else {
        AppAvatar(
            initial = author.initial,
            size = 30.dp,
            shape = AppAvatarShape.CIRCLE,
            background = palette.paperSecondary,
            contentColor = palette.inkSecondary
        )
    }
}

@Composable
internal fun PostMediaPlaceholder() {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(9.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(104.dp)
            .clip(shape)
            .background(palette.paperSecondary)
            .border(width = 1.dp, color = palette.line, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_image),
            contentDescription = appString(R.string.cm_media_placeholder),
            tint = palette.inkQuaternary,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
internal fun ReactionItem(
    icon: Int,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val tint = if (active) palette.primary else palette.inkTertiary

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = AppFontFamily.sans,
                fontSize = 10.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 14.sp,
                letterSpacing = 0.sp
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
internal fun IconAction(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    boxSize: Dp = 36.dp,
    iconSize: Dp = 21.dp,
    tint: Color? = null
) {
    val resolvedTint = tint ?: LocalAppPalette.current.ink

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = description,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
internal fun PostActionsPanel(
    modifier: Modifier = Modifier,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Text(
            text = appString(R.string.cm_actions_title),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp
            ),
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
        )

        ActionRow(
            icon = R.drawable.ic_bookmark,
            iconTint = palette.inkSecondary,
            title = postActionTitle(PostAction.SAVE),
            subtitle = postActionSubtitle(PostAction.SAVE),
            titleColor = palette.ink,
            onClick = onSave,
            trailing = {
                AppStatusPill(
                    text = appString(R.string.cm_action_soon),
                    tone = AppPillTone.INFO
                )
            }
        )

        ActionRow(
            icon = R.drawable.ic_share,
            iconTint = palette.inkSecondary,
            title = postActionTitle(PostAction.SHARE),
            subtitle = postActionSubtitle(PostAction.SHARE),
            titleColor = palette.ink,
            onClick = onShare
        )

        ActionRow(
            icon = R.drawable.ic_alert,
            iconTint = palette.error,
            title = postActionTitle(PostAction.REPORT),
            subtitle = postActionSubtitle(PostAction.REPORT),
            titleColor = palette.error,
            onClick = onReport,
            showDivider = false
        )
    }
}

@Composable
internal fun ActionRow(
    icon: Int,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalAppPalette.current

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 17.sp
                    ),
                    color = titleColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    ),
                    color = palette.inkTertiary,
                    maxLines = 1
                )
            }

            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = palette.inkQuaternary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
        }
    }
}
