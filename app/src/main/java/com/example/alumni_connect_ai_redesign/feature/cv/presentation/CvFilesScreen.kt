package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import android.content.Context
import android.widget.Toast
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.common.format.ArabicDates
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBanner
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppBannerTone
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppSectionLabel
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppStatusPill
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppTokens
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenBottomInset
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.core.localization.plainString
import com.example.alumni_connect_ai_redesign.core.platform.rememberActivityResultRegistryOwner
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvParseState

/**
 * شاشة ٢١ — سيري الذاتية.
 *
 * قائمة الملفات بحالتها، زرار "تحليل السيرة" اللي بيفتح الاقتراحات (٢٢)،
 * وكارت الرفع اللي بيفتح مشغّل ملفات النظام (PDF/DOCX) ويبعت الاسم والحجم
 * للمستودع. المنتقي بيتسجّل مباشرة على سجل نتائج الأنشطة اللي بنجيبه من
 * الـ Context (شوف [findActivityResultRegistryOwner])، ولو مش متاح بنرجع
 * للمسار المحاكى.
 */
@Composable
fun CvFilesScreenRoute(
    viewModel: CvFilesViewModel,
    onBack: () -> Unit,
    onOpenSuggestions: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // المنتقي بيتسجّل على سجل الأنشطة اللي جوه الـ Activity مباشرة
    // (`ActivityResultRegistry.register`) — مش على أي API من Compose، لأن
    // `LocalActivityResultRegistryOwner` بيبقى null جوه وجهات التنقّل هنا،
    // ونسخة دالة المنتقي اللي بتاخد السجل مش موجودة في إصدار androidx.activity
    // اللي في المشروع. فبنستخدم `register` على السجل نفسه: مفتاح ثابت لكل
    // موقع نداء، والتسجيل بيتشال في onDispose.
    val registryOwner = rememberActivityResultRegistryOwner()
    val registry = registryOwner?.activityResultRegistry

    val pickCv = remember(registry) {
        registry?.register("cv-pick", ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                val meta = readFileMeta(context, uri)
                viewModel.onPickedFile(meta.first, meta.second, uri.toString())
            }
        }
    }

    val replaceCv = remember(registry) {
        registry?.register("cv-replace", ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                val meta = readFileMeta(context, uri)
                viewModel.onPickedFile(meta.first, meta.second, uri.toString())
            }
        }
    }

    DisposableEffect(pickCv, replaceCv) {
        onDispose {
            pickCv?.unregister()
            replaceCv?.unregister()
        }
    }

    // كل أحداث الشاشة بتيجي من قناة واحدة: فتح المنتقي، رسالة، والانتقال
    // لاقتراحات السيرة. مفيش طلب متخزن في الحالة، فمفيش تكرار بعد تدوير الشاشة.
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { event ->
            when (event) {
                is CvFilesEvent.PickRequested -> {
                    val launcher = if (event.mode == CvPickerMode.REPLACE) replaceCv else pickCv
                    if (launcher != null) {
                        launcher.launch(CV_MIME_TYPES)
                    } else {
                        android.util.Log.w("CvPicker", "no ActivityResultRegistryOwner: using the simulated pick")
                        val index = viewModel.state.value.files.size + 1
                        viewModel.onPickedFile(simulatedFileName(index), simulatedFileSizeKb(index))
                    }
                }

                is CvFilesEvent.Notice -> {
                    val messageRes = when (event.notice) {
                        CvNotice.FILE_REPLACED -> R.string.cv_notice_replaced
                        CvNotice.FILE_DELETED -> R.string.cv_notice_deleted
                    }
                    Toast.makeText(context, plainString(context, messageRes), Toast.LENGTH_SHORT).show()
                }

                is CvFilesEvent.Analyzed -> onOpenSuggestions(event.cvId)

                is CvFilesEvent.OpenUrl -> {
                    val view = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(event.url))
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(view)
                    } catch (missing: android.content.ActivityNotFoundException) {
                        Toast.makeText(context, plainString(context, R.string.cv_open_no_app), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    CvFilesScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onAnalyze = viewModel::onAnalyze,
        // الرفع والاستبدال بيفتحوا منتقي الملفات عن طريق طلب في الحالة
        // (pickRequested) عشان الشاشة تعرف تفتحه مرة واحدة.
        onUpload = viewModel::onUploadRequested,
        onOpenFile = viewModel::onOpenFileRequested,
        onOpenMenu = viewModel::onOpenMenu,
        onDismissMenu = viewModel::onDismissMenu,
        onReanalyze = viewModel::onReanalyzeRequested,
        onReplaceRequested = viewModel::onReplaceRequested,
        onDeleteFile = viewModel::onDeleteFile
    )
}

@Composable
fun CvFilesScreen(
    state: CvFilesUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAnalyze: () -> Unit,
    onUpload: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onReanalyze: () -> Unit,
    onReplaceRequested: () -> Unit,
    onDeleteFile: () -> Unit
) {
    val palette = LocalAppPalette.current
    val error = state.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.card)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.cv_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
        )

        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AppLoadingIndicator()
            }

            error != null -> AppErrorView(
                error = error,
                modifier = Modifier.weight(1f),
                onRetry = onRetry
            )

            else -> CvFilesContent(
                state = state,
                onAnalyze = onAnalyze,
                onUpload = onUpload,
                onOpenFile = onOpenFile,
                onOpenMenu = onOpenMenu,
                onDismissMenu = onDismissMenu,
                onReanalyze = onReanalyze,
                onReplaceRequested = onReplaceRequested,
                onDeleteFile = onDeleteFile
            )
        }
    }
}

@Composable
private fun ColumnScope.CvFilesContent(
    state: CvFilesUiState,
    onAnalyze: () -> Unit,
    onUpload: () -> Unit,
    onOpenFile: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onReanalyze: () -> Unit,
    onReplaceRequested: () -> Unit,
    onDeleteFile: () -> Unit
) {
    val palette = LocalAppPalette.current
    val actionError = state.actionError
    // الملف اللي زر التحليل وزر ⋯ بيشتغلوا عليه — بنعرض اسمه في رأس القائمة
    // عشان يبقى واضح أي ملف هيتحلّل أو يتستبدل أو يتحذف.
    val targetFileName = state.files.firstOrNull { it.id == state.targetCvId }?.fileName

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .screenBottomInset()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp)
    ) {
        Text(
            text = appString(R.string.cv_lede),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 21.25.sp
            ),
            color = palette.inkTertiary,
            modifier = Modifier.padding(top = 2.dp)
        )

        if (state.isEmpty) {
            Text(
                text = appString(R.string.cv_empty),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 14.dp)
            )
        } else {
            val shape = RoundedCornerShape(12.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(shape)
                    .background(palette.card)
                    .border(1.dp, palette.line, shape)
                    .padding(horizontal = 13.dp)
            ) {
                state.files.forEachIndexed { index, file ->
                    CvFileRow(
                        file = file,
                        showDivider = index != state.files.lastIndex,
                        // الضغط على السطر بيفتح اقتراحات الملف ده (٢٢).
                        onOpen = { onOpenFile(file.id) }
                    )
                }
            }
        }

        // صف الأزرار: المسافة بينهم `Spacer` ثابت مش `Arrangement.spacedBy`،
        // لأن الـ spacing في Arrangement بيتحسب مع الأوزان في بعض إصدارات
        // Compose فالزر الموزون بيمد حدّه على المسافة ويدخل تحت زر ⋯.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppButton(
                text = appString(R.string.cv_analyze),
                onClick = onAnalyze,
                variant = AppButtonVariant.Secondary,
                enabled = state.targetCvId != null && !state.isAnalyzing,
                modifier = Modifier.weight(1f),
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_chart),
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.width(10.dp))

            // زر ⋯ لوحده: ٤٦×٤٦ زي `.btn.ghost` في التصميم، وليه قائمته
            // الخاصة. مستقل تمامًا عن زر التحليل (مسافة ١٠dp بينهم، ومفيش
            // أي تداخل في مساحة اللمس). خلفيته من لون الصفحة عشان يستر أي
            // خط تحت مساحته، والحد بتاعه مش ظاهر زي ghost في التصميم.
            Box {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.paper)
                        .clickable(
                            enabled = state.targetCvId != null && !state.isAnalyzing,
                            role = Role.Button,
                            onClick = onOpenMenu
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_more),
                        contentDescription = appString(R.string.cv_more),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = state.menuOpen,
                    onDismissRequest = onDismissMenu
                ) {
                    if (targetFileName != null) {
                        Text(
                            text = targetFileName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp
                            ),
                            color = palette.inkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = 10.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    DropdownMenuItem(
                        text = { MenuText(appString(R.string.cv_menu_reanalyze)) },
                        enabled = state.targetCvId != null && !state.isAnalyzing,
                        onClick = onReanalyze
                    )
                    DropdownMenuItem(
                        text = { MenuText(appString(R.string.cv_menu_replace)) },
                        enabled = state.targetCvId != null && !state.isUploading,
                        onClick = onReplaceRequested
                    )
                    DropdownMenuItem(
                        text = { MenuText(appString(R.string.cv_menu_delete)) },
                        enabled = state.targetCvId != null && !state.isDeleting,
                        onClick = onDeleteFile
                    )
                }
            }
        }

        // المستند بيدي عنوان القسم هامش ٢٠dp هنا (مش الافتراضي ١٤).
        AppSectionLabel(
            text = appString(R.string.cv_add_label),
            topPadding = 20.dp
        )

        val dashed = RoundedCornerShape(12.dp)
        // الكارت المنقّط كله بيفتح المنتقي، مش زرار "رفع سيرة ذاتية" بس —
        // الـ ripple بيتقص على حدود الكارت، والزرار اللي جوّه بيفضل شغال
        // كإجراء مستقل (الضغط عليه بيمشي له مش للكارت).
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dashed)
                .background(palette.paper)
                .border(
                    width = 1.dp,
                    color = palette.line,
                    shape = dashed
                )
                .clickable(
                    enabled = !state.isUploading,
                    role = Role.Button,
                    onClick = onUpload
                )
                .padding(horizontal = 14.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_upload),
                contentDescription = null,
                tint = palette.inkTertiary,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = appString(R.string.cv_drop_title),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp
                ),
                color = palette.ink,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = appString(R.string.cv_drop_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.5.sp,
                    lineHeight = 16.8.sp
                ),
                color = palette.inkTertiary,
                modifier = Modifier.padding(top = 3.dp)
            )
            AppButton(
                text = appString(R.string.cv_upload),
                onClick = onUpload,
                size = AppButtonSize.Small,
                enabled = !state.isUploading,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        if (actionError != null) {
            AppBanner(
                text = appString(actionError.cvMessageRes()),
                icon = R.drawable.ic_error_circle,
                tone = AppBannerTone.BAD,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** سطر ملف سيرة: مربّع أيقونة ٣٨dp، الاسم والحجم، وشارة الحالة. */
@Composable
private fun CvFileRow(
    file: CvFile,
    showDivider: Boolean,
    onOpen: () -> Unit
) {
    val palette = LocalAppPalette.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // السطر كله هدف لمس (ارتفاعه ~٦٢dp)، والـ ripple بيتقص
                // على حدود الكارت. شارة الحالة جواه ومش إجراء لوحدها.
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.paperSecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_doc),
                    contentDescription = null,
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.9.sp
                    ),
                    color = palette.ink
                )
                Text(
                    text = appString(
                        R.string.cv_uploaded_meta,
                        ArabicDates.latinDate(file.uploadedAt.epochMillis),
                        file.sizeKb
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        lineHeight = 16.5.sp
                    ),
                    color = palette.inkTertiary
                )
                if (file.parseState == CvParseState.FAILED) {
                    Text(
                        text = appString(cvCodeRes(file.errorCode) ?: R.string.cv_failed_generic),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 16.5.sp),
                        color = AppTokens.Clay
                    )
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            AppStatusPill(
                text = appString(file.pillLabelRes()),
                tone = file.pillTone()
            )
        }

        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = AppTokens.Line2)
        }
    }
}

/** نص عنصر في قائمة ⋯ — نفس مقاس نص باقي الشاشة. */
@Composable
private fun MenuText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        color = LocalAppPalette.current.ink
    )
}

/** أنواع الملفات المقبولة — التصميم بيقول PDF أو DOCX نصّي رقمي. */
// "*/*" on purpose: files dragged onto an emulator or copied by adb often have a generic mime
// (application/octet-stream) and the picker greys them out when the filter is pdf/docx only.
// The repository still accepts only .pdf and .docx (cv_file_type) after the name is resolved.
private val CV_MIME_TYPES = arrayOf("*/*")

/**
 * اسم الملف وحجمه من مشغّل الملفات — الحجم بالكيلوبايت زي باقي الشاشة.
 *
 * لو الـ ContentResolver مرجّعش حاجة بنستخدم اسم افتراضي وحجم ٠، والمستودع
 * بيتعامل مع الحجم صفر عادي (الشارة بتظهر "لم تُحلَّل" زي أي ملف جديد).
 */
private fun readFileMeta(context: Context, uri: Uri): Pair<String, Int> {
    var name: String? = null
    var sizeKb = 0
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    name = cursor.getString(nameIndex)
                }
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeKb = (cursor.getLong(sizeIndex) / 1024L).toInt()
                }
            }
        }
    } catch (error: Exception) {
        android.util.Log.w("CvPicker", "metadata query failed: " + error.javaClass.simpleName)
    }
    val mime = try {
        context.contentResolver.getType(uri)
    } catch (error: Exception) {
        null
    }
    val resolved = withCvExtension(name ?: uri.lastPathSegment, mime)
    android.util.Log.i("CvPicker", "picked uri=" + uri + " name=" + resolved + " mime=" + mime + " sizeKb=" + sizeKb)
    return resolved to sizeKb
}

/** Name with a .pdf or .docx extension: from the name, else from the mime type the provider reports. */
private fun withCvExtension(raw: String?, mime: String?): String {
    val base = raw?.takeIf { it.isNotBlank() }?.substringAfterLast('/') ?: "CV"
    val extension = base.substringAfterLast('.', "").lowercase()
    if (extension == "pdf" || extension == "docx") return base
    return when (mime) {
        "application/pdf" -> "$base.pdf"
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "$base.docx"
        else -> base
    }
}

/** الاسم الافتراضي لو مشغّل الملفات مرجّعش اسم. */
private const val DEFAULT_CV_NAME = "CV.pdf"

/**
 * اسم ملف محاكى للرفع — التصميم بيبدأ بـ CV_Sara_2026.pdf، وكل رفع جديد
 * بياخد رقمًا عشان الأسماء تتفرّق في القائمة.
 */
private fun simulatedFileName(index: Int): String = "CV_Sara_upload_$index.pdf"

/** حجم محاكى بالكيلوبايت — في نفس مدى ملفات الإطار ٢١ (٢١٤ و٩٦). */
private fun simulatedFileSizeKb(index: Int): Int = 180 + index * 14
