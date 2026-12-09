package com.example.alumni_connect_ai_redesign.feature.community.presentation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ActingAsRules
import com.example.alumni_connect_ai_redesign.domain.model.PostDraftError
import com.example.alumni_connect_ai_redesign.domain.model.SocialActor
import com.example.alumni_connect_ai_redesign.domain.repository.CommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** أقصى طول لنص المنشور — من التصميم نفسه (٥٠٠٠ حرف). */
const val MAX_POST_BODY = 5000

/** أقصى عدد مرفقات للمنشور — من التصميم نفسه (١٠). */
const val MAX_POST_ATTACHMENTS = 10

/**
 * مرفق في شاشة إنشاء منشور.
 *
 * [thumbnail] هي الصورة اللي فكّتها الشاشة من الـ Uri اللي رجع من منتقي النظام
 * (مصغّرة ٥١٢px). بتفضل `null` للملفات اللي مش صور وللمسار المحاكى، وساعتها
 * الشاشة بترسم مكانها سطح بتدرّج زي التصميم.
 */
data class PostAttachment(
    val id: String,
    val thumbnail: ImageBitmap? = null,
    /** URI المرفق زي ما رجع من منتقي النظام — ده اللي بيترفع فعلاً. */
    val uri: String? = null
)

/** حالة شاشة إنشاء منشور (الإطار ٢٥). */
data class CreatePostUiState(
    val isLoadingActors: Boolean = true,
    val actors: List<SocialActor> = emptyList(),
    val selectedActorId: String? = null,
    val body: String = "",
    /** المرفقات المختارة — العدّاد تحت الصف بيتحسب من طولها. */
    val attachments: List<PostAttachment> = emptyList(),
    val attachmentCount: Int = 0,
    val isPublishing: Boolean = false,
    val error: AppError? = null,
    val draftError: PostDraftError? = null,
    /** معرّف المنشور بعد النشر — الشاشة بترجع للتغذية. */
    val publishedPostId: String? = null
) {
    val bodyLength: Int get() = body.length

    /** الهوية المختارة، أو أول هوية ليها صلاحية نشر. */
    val selectedActor: SocialActor?
        get() = actors.firstOrNull { it.id == selectedActorId } ?: actors.firstOrNull()

    val canPublish: Boolean
        get() = !isPublishing && !isLoadingActors && actors.isNotEmpty() && body.isNotBlank()
}

/**
 * ViewModel إنشاء منشور.
 *
 * التحقق كله هنا: لازم هوية، ونص غير فاضي، وأقل من ٥٠٠٠ حرف، و١٠ مرفقات
 * كحد أقصى. النشر أمر بيرجّع المنشور من المستودع، وبعدها الشاشة ترجع.
 */
class CreatePostViewModel(
    private val communityRepository: CommunityRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    /** عدّاد محلي لمعرّفات المرفقات — المعرّف الحقيقي بيجي من السيرفر عند الرفع. */
    private var attachmentSeq = 0

    // نص المنشور محفوظ في [SavedStateHandle]: المستخدم ممكن يقفل الشاشة
    // والنظام يقتل العملية، فالنص اللي كتبه ما يضيعش.
    private val mutableState = MutableStateFlow(
        CreatePostUiState(body = savedState.get<String>(KEY_BODY).orEmpty())
    )
    val state: StateFlow<CreatePostUiState> = mutableState.asStateFlow()

    init {
        loadActors()
    }

    fun loadActors() {
        mutableState.update { it.copy(isLoadingActors = true, error = null) }

        viewModelScope.launch {
            when (val result = communityRepository.loadActors()) {
                is AppResult.Success -> mutableState.update { state ->
                    state.copy(
                        isLoadingActors = false,
                        actors = result.value.filter { ActingAsRules.canActAs(it) },
                        selectedActorId = state.selectedActorId
                            ?: result.value.firstOrNull { ActingAsRules.canActAs(it) }?.id,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoadingActors = false, actors = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = loadActors()

    fun onActorSelected(actorId: String) {
        mutableState.update {
            it.copy(selectedActorId = actorId, draftError = null)
        }
    }

    fun onBodyChange(text: String) {
        // بنقصّ عند الحد بدل ما نرفض الكتابة، والنص الطويل مش بيوصل للمستودع.
        val clipped = if (text.length > MAX_POST_BODY) text.take(MAX_POST_BODY) else text
        savedState[KEY_BODY] = clipped
        mutableState.update { it.copy(body = clipped, draftError = null) }
    }

    /**
     * مرفق جديد من مشغّل النظام: الشاشة بتفك الصورة لمصغّرة وتبعتها هنا،
     * والحد الأقصى ١٠ مرفقات زي التصميم.
     */
    fun onImagePicked(thumbnail: ImageBitmap?, uri: String? = null) {
        mutableState.update { state ->
            if (state.attachments.size >= MAX_POST_ATTACHMENTS) {
                state.copy(draftError = PostDraftError.TOO_MANY_ATTACHMENTS)
            } else {
                attachmentSeq += 1
                val updated = state.attachments + PostAttachment(
                    id = "att-" + attachmentSeq,
                    thumbnail = thumbnail,
                    uri = uri
                )
                state.copy(
                    attachments = updated,
                    attachmentCount = updated.size,
                    draftError = null
                )
            }
        }
    }

    /** نفس المسار بس من غير صورة — بيتنادى لما المنتقي مش متاح. */
    fun onAddAttachment() = onImagePicked(thumbnail = null)

    /** شيل مرفق واحد بالمعرّف (الضغط على المصغّرة). */
    fun onRemoveAttachment(attachmentId: String) {
        mutableState.update { state ->
            val updated = state.attachments.filterNot { it.id == attachmentId }
            state.copy(
                attachments = updated,
                attachmentCount = updated.size,
                draftError = null
            )
        }
    }

    fun onPublish() {
        val current = mutableState.value
        if (current.isPublishing) return

        val actorId = current.selectedActor?.id
        if (actorId == null) {
            mutableState.update { it.copy(draftError = PostDraftError.NO_ACTOR) }
            return
        }
        if (current.body.isBlank()) {
            mutableState.update { it.copy(draftError = PostDraftError.EMPTY_BODY) }
            return
        }

        mutableState.update { it.copy(isPublishing = true, draftError = null, error = null) }

        viewModelScope.launch {
            when (
                val result = communityRepository.createPostWithMedia(
                    actorId = actorId,
                    body = current.body.trim(),
                    mediaUris = current.attachments.mapNotNull { it.uri }
                )
            ) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isPublishing = false, publishedPostId = result.value.id)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isPublishing = false, error = result.error)
                }
            }
        }
    }

    /** الشاشة رجعت للتغذية بعد النشر. */
    fun onPublishedHandled() {
        mutableState.update { it.copy(publishedPostId = null) }
    }

    fun onDraftErrorShown() {
        mutableState.update { it.copy(draftError = null) }
    }

    private companion object {
        /** مفتاح نص المنشور في [SavedStateHandle]. */
        const val KEY_BODY = "createPostBody"
    }
}
