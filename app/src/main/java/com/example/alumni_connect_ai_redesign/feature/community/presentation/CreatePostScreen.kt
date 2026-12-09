package com.example.alumni_connect_ai_redesign.feature.community.presentation

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppActionBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppRadioIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.component.dashedRoundedBorder
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppFontFamily
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.platform.decodeImageThumbnail
import com.example.alumni_connect_ai_redesign.core.platform.rememberActivityResultRegistryOwner
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor

/**
 * أنواع المرفقات المقبولة في المنشور: صور وفيديو. الفيديو بيدخل كمرفق من غير
 * مصغّرة لحد ما يتضاف استخراج إطار بـ MediaMetadataRetriever.
 */
private val POST_MEDIA_MIME_TYPES = arrayOf("image/*", "video/*")

/**
 * شاشة إنشاء منشور (الإطار ٢٥).
 *
 * التحقق والنشر في [CreatePostViewModel]؛ الشاشة بتعرض الحالة وتبعت الأحداث.
 * بعد نجاح النشر بترجع للتغذية.
 */
@Composable
fun CreatePostScreenRoute(
    viewModel: CreatePostViewModel,
    onClose: () -> Unit,
    onPublished: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    // منتقي صور النظام: بيتسجّل مباشرة على سجل الأنشطة اللي جوه الـ Activity
    // (`ActivityResultRegistry.register`)، لأن `LocalActivityResultRegistryOwner`
    // بيبقى null جوه وجهات التنقّل هنا، ونسخة دالة المنتقي اللي بتاخد السجل مش
    // موجودة في إصدار androidx.activity اللي في المشروع. مفتاح ثابت للموقع ده،
    // والتسجيل بيتشال في onDispose.
    val registryOwner = rememberActivityResultRegistryOwner()
    val registry = registryOwner?.activityResultRegistry

    val pickImage = remember(registry) {
        registry?.register("post-attach", ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                // الفيديو بيرجع مصغّرة null (BitmapFactory مش بيفكّه)، والشاشة
                // بترسم السطح المحايد مكانها — مقبول لحد ما نضيف إطار حقيقي.
                viewModel.onImagePicked(context.decodeImageThumbnail(uri), uri.toString())
            }
        }
    }

    DisposableEffect(pickImage) {
        onDispose { pickImage?.unregister() }
    }

    LaunchedEffect(state.publishedPostId) {
        if (state.publishedPostId == null) return@LaunchedEffect
        viewModel.onPublishedHandled()
        onPublished()
    }

    CreatePostScreen(
        state = state,
        onClose = onClose,
        onRetry = viewModel::retry,
        onActorSelected = viewModel::onActorSelected,
        onBodyChange = viewModel::onBodyChange,
        // "صورة" و"ملف" والمربع المنقّط بيفتحوا منتقي النظام؛ ولو المنتقي مش
        // متاح بنرجع لمرفق من غير صورة عشان الزرار ما يبقاش ميت.
        onPickAttachment = {
            if (pickImage != null) {
                pickImage.launch(POST_MEDIA_MIME_TYPES)
            } else {
                viewModel.onAddAttachment()
            }
        },
        onRemoveAttachment = viewModel::onRemoveAttachment,
        onPublish = viewModel::onPublish,
        onDraftErrorShown = viewModel::onDraftErrorShown
    )
}

@Composable
fun CreatePostScreen(
    state: CreatePostUiState,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onActorSelected: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onPickAttachment: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPublish: () -> Unit,
    onDraftErrorShown: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error
    val draftError = state.draftError
    val actorErrorText: String? = error?.let { appString(it.messageRes()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.cp_title),
            onBack = onClose,
            backIcon = R.drawable.ic_close,
            backDescription = appString(R.string.cp_close),
            trailing = {
                Text(
                    text = appString(R.string.cp_draft),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primary
                )
            }
        )

        when {
            state.isLoadingActors -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null && state.actors.isEmpty() -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp)
            ) {
                PublishAsLabel()

                ActorsCard(
                    actors = state.actors,
                    selectedActorId = state.selectedActor?.id,
                    onActorSelected = onActorSelected
                )

                AnnotatedHint(
                    text = actorsHintText(),
                    modifier = Modifier.padding(top = 8.dp)
                )

                AppBanner(
                    text = appString(R.string.cp_audience_banner),
                    icon = R.drawable.ic_globe,
                    modifier = Modifier.padding(top = 14.dp)
                )

                BodyField(
                    body = state.body,
                    bodyLength = state.bodyLength,
                    onBodyChange = onBodyChange,
                    modifier = Modifier.padding(top = 12.dp)
                )

                AttachmentsRow(
                    attachments = state.attachments,
                    onAdd = onPickAttachment,
                    onRemove = onRemoveAttachment,
                    modifier = Modifier.padding(top = 12.dp)
                )

                AttachmentChips(
                    onPickAttachment = onPickAttachment,
                    modifier = Modifier.padding(top = 12.dp)
                )

                Text(
                    text = appString(R.string.cp_media_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.5.sp,
                        lineHeight = 16.8.sp
                    ),
                    color = palette.inkTertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )

                if (draftError != null) {
                    Text(
                        text = draftErrorText(draftError),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        color = palette.error,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .clickable(role = Role.Button, onClick = onDraftErrorShown)
                    )
                }

                if (actorErrorText != null) {
                    Text(
                        text = actorErrorText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        color = palette.error,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        AppActionBar(modifier = Modifier.screenBottomInset()) {
            AppButton(
                text = appString(R.string.cp_publish),
                onClick = onPublish,
                enabled = state.canPublish,
                fillMaxWidth = true
            )
        }
    }
}

/** عنوان القسم "النشر باسم" + وسم ACTORS + خط رفيع (`.lbl.ar`). */
@Composable
private fun PublishAsLabel() {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = appString(R.string.cp_publish_as),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.inkSecondary
        )
        Text(
            text = appString(R.string.cp_actors_tag),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.16.sp
            ),
            color = palette.inkQuaternary
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.line,
            modifier = Modifier.weight(1f)
        )
    }
}

/** كارت الهويات — راديو لكل هوية ليها صلاحية نشر. */
@Composable
private fun ActorsCard(
    actors: List<SocialActor>,
    selectedActorId: String?,
    onActorSelected: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .padding(horizontal = 12.dp)
    ) {
        actors.forEachIndexed { index, actor ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.RadioButton) { onActorSelected(actor.id) }
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                ActorAvatar(actor = actor)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = actor.displayName,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = palette.ink,
                        maxLines = 1
                    )
                    Text(
                        text = actor.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        ),
                        color = palette.inkTertiary,
                        maxLines = 1
                    )
                }

                AppRadioIndicator(selected = actor.id == selectedActorId)
            }

            if (index < actors.lastIndex) {
                HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
            }
        }
    }
}

/** صورة الهوية الرمزية: مربع للجهة ودايرة للشخص. */
@Composable
private fun ActorAvatar(actor: SocialActor) {
    val palette = LocalAppPalette.current

    if (actor.isOrganization) {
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
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(palette.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actor.initial,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.card
            )
        }
    }
}

/** سطر "المنشور" + العدّاد (`.flabel`). */
@Composable
private fun BodyField(
    body: String,
    bodyLength: Int,
    onBodyChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(10.dp)
    var isFocused by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 5.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = appString(R.string.cp_body_label),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.inkSecondary
            )
            Text(
                text = appString(R.string.cp_counter, bodyLength, MAX_POST_BODY),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.04.sp
                ),
                color = palette.inkQuaternary
            )
        }

        // الحلقة الزرقاء `box-shadow: 0 0 0 3px blue-bg` بتحيط بالحقل عند التركيز.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (isFocused) AppTokens.BlueBg else Color.Transparent)
                .padding(if (isFocused) 3.dp else 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .clip(shape)
                    .background(palette.card)
                    .border(
                        width = 1.dp,
                        color = if (isFocused) palette.primary else palette.line,
                        shape = shape
                    )
                    .padding(12.dp)
            ) {
                if (body.isEmpty()) {
                    Text(
                        text = appString(R.string.cp_body_placeholder),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 22.2.sp
                        ),
                        color = palette.inkQuaternary
                    )
                }

                BasicTextField(
                    value = body,
                    onValueChange = onBodyChange,
                    textStyle = TextStyle(
                        fontFamily = AppFontFamily.sans,
                        fontSize = 12.sp,
                        lineHeight = 22.2.sp,
                        color = palette.ink
                    ),
                    cursorBrush = SolidColor(palette.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
        }
    }
}

/** صف المرفقات: مصغّرات ٤٨dp + مربع إضافة منقّط + العدّاد. */
@Composable
private fun AttachmentsRow(
    attachments: List<PostAttachment>,
    onAdd: () -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        attachments.forEachIndexed { index, attachment ->
            val shape = RoundedCornerShape(9.dp)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(shape)
                    .clickable(role = Role.Button, onClick = { onRemove(attachment.id) })
            ) {
                val thumbnail = attachment.thumbnail
                if (thumbnail != null) {
                    // صورة حقيقية من منتقي النظام، مقصوصة على مربع المصغّرة.
                    Image(
                        bitmap = thumbnail,
                        contentDescription = appString(R.string.cp_attachment_picked),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                    )
                } else {
                    // ملف مش صورة (أو مرفق محاكى): سطح بتدرّج زي التصميم.
                    val gradient = if (index % 2 == 0) {
                        Brush.linearGradient(listOf(Color(0xFFCBD8E6), Color(0xFF8FAFCB)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFD8E2EC), Color(0xFFA9BCCD)))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(gradient)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.card)
                .dashedRoundedBorder(color = palette.line, radius = 9.dp)
                .clickable(role = Role.Button, onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_plus),
                contentDescription = appString(R.string.cp_add_attachment),
                tint = palette.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = appString(
                R.string.cp_attachments_counter,
                attachments.size,
                MAX_POST_ATTACHMENTS
            ),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.04.sp
            ),
            color = palette.inkTertiary
        )
    }
}

/** شريحتا "صورة" و"ملف". */
@Composable
private fun AttachmentChips(
    onPickAttachment: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        ComposerChip(
            label = appString(R.string.cp_chip_image),
            icon = R.drawable.ic_image,
            onClick = onPickAttachment
        )
        ComposerChip(
            label = appString(R.string.cp_chip_file),
            icon = R.drawable.ic_doc,
            onClick = onPickAttachment
        )
    }
}

/** شريحة قابلة للضغط (`.chip`) — نسخة الشاشة دي لأن [AppChip] للعرض بس. */
@Composable
private fun ComposerChip(
    label: String,
    icon: Int,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(palette.card)
            .border(width = 1.dp, color = palette.line, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = palette.inkSecondary,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = AppFontFamily.sans,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp,
                letterSpacing = 0.sp
            ),
            color = palette.inkSecondary
        )
    }
}

/** فقرة تلميح فيها أسماء دوال بصيغة mono زي التصميم. */
@Composable
private fun AnnotatedHint(
    text: androidx.compose.ui.text.AnnotatedString,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 10.5.sp,
            lineHeight = 16.8.sp
        ),
        color = palette.inkTertiary,
        modifier = modifier.fillMaxWidth()
    )
}

/** تلميح الهويات: النص العادي بخط الشاشة، وأسماء الدوال بخط mono. */
@Composable
private fun actorsHintText(): androidx.compose.ui.text.AnnotatedString {
    val mono = SpanStyle(fontFamily = AppFontFamily.mono, fontSize = 9.sp)

    return buildAnnotatedString {
        append(appString(R.string.cp_actors_hint_pre))
        append(" ")
        withStyle(style = mono) { append(ACTORS_FUNCTION) }
        append(" ")
        append(appString(R.string.cp_actors_hint_mid))
        append(" ")
        withStyle(style = mono) { append(PUBLISH_FLAG) }
        append(appString(R.string.cp_actors_hint_post))
    }
}

private const val ACTORS_FUNCTION = "get_my_social_actors"
private const val PUBLISH_FLAG = "can_publish"

