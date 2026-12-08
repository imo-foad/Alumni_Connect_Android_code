package com.example.alumni_connect_ai_redesign.feature.cv.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvFileStatus
import com.example.alumni_connect_ai_redesign.domain.model.CvParseState
import com.example.alumni_connect_ai_redesign.domain.repository.CvRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** وضع منتقي الملفات: رفع ملف جديد، أو استبدال الملف الحالي. */
enum class CvPickerMode { UPLOAD, REPLACE }

/** تنبيه قصير بعد أمر ناجح على الملفات. */
enum class CvNotice { FILE_REPLACED, FILE_DELETED }

/** أحداث لمرة واحدة: فتح المنتقي، رسالة، والانتقال لاقتراحات السيرة. */
sealed interface CvFilesEvent {
    data class PickRequested(val mode: CvPickerMode) : CvFilesEvent
    data class Notice(val notice: CvNotice) : CvFilesEvent
    data class Analyzed(val cvId: String) : CvFilesEvent

    /** Signed link of the CV: the screen opens it with ACTION_VIEW. */
    data class OpenUrl(val url: String) : CvFilesEvent
}

/** حالة شاشة سيري الذاتية (٢١). */
data class CvFilesUiState(
    val isLoading: Boolean = true,
    val files: List<CvFile> = emptyList(),
    val error: AppError? = null,
    val isUploading: Boolean = false,
    val isAnalyzing: Boolean = false,
    val actionError: AppError? = null,
    /** قائمة خيارات زر ⋯ مفتوحة. */
    val menuOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isOpening: Boolean = false
) {
    /**
     * الملف اللي "تحليل السيرة" بيشتغل عليه: أول ملف لسه ما اتحلّلش (ده اللي
     * المستخدم لسه رافعه)، وإلا النشط، وإلا أول ملف.
     */
    val targetCvId: String?
        get() = files.firstOrNull { it.status == CvFileStatus.UNPARSED }?.id
            ?: files.firstOrNull { it.status == CvFileStatus.ACTIVE }?.id
            ?: files.firstOrNull()?.id

    val isEmpty: Boolean get() = !isLoading && error == null && files.isEmpty()
}

/**
 * ViewModel سيري الذاتية.
 *
 * الرفع والتحليل أوامر بترجّع الحالة الجديدة من المستودع: بعد الرفع بنستبدل
 * القائمة بالرد، وبعد التحليل بناخد معرّف الملف اللي الشاشة هتفتح اقتراحاته.
 */
class CvFilesViewModel(
    private val cvRepository: CvRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val mutableState = MutableStateFlow(CvFilesUiState())
    val state: StateFlow<CvFilesUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<CvFilesEvent>(Channel.BUFFERED)
    val events: Flow<CvFilesEvent> = eventChannel.receiveAsFlow()

    /**
     * نوع الطلب محفوظ في [SavedStateHandle]: لو المستخدم دخل "استبدال السيرة"،
     * وطلع المنتقي، والعملية اتقتلت، بيرجع يلاقي نفسه في نفس الوضع بدل ما
     * الملف يتحوّل لرفع جديد من غير ما يعرف.
     */
    private var pickerMode: CvPickerMode
        get() = savedState.get<String>(KEY_MODE)
            ?.let { mode -> runCatching { CvPickerMode.valueOf(mode) }.getOrNull() }
            ?: CvPickerMode.UPLOAD
        set(value) {
            savedState[KEY_MODE] = value.name
        }

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = cvRepository.loadFiles()) {
                is AppResult.Success -> {
                    mutableState.update {
                        it.copy(isLoading = false, files = result.value, error = null)
                    }
                    pollWhileProcessing()
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, files = emptyList(), error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    /** الملف اترفع من مشغّل الملفات: بنبعت اسمه وحجمه للمستودع. */
    fun onFilePicked(fileName: String, sizeKb: Int, source: String? = null) {
        if (mutableState.value.isUploading) return
        mutableState.update { it.copy(isUploading = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.uploadCv(fileName, sizeKb, source)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isUploading = false, files = result.value, actionError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isUploading = false, actionError = result.error)
                }
            }
        }
    }

    /** زر ⋯ — بيفتح قائمة خيارات الملف. */
    fun onOpenMenu() {
        mutableState.update { it.copy(menuOpen = true) }
    }

    fun onDismissMenu() {
        mutableState.update { it.copy(menuOpen = false) }
    }

    /** "رفع سيرة ذاتية" أو كارت الرفع: بنطلب من الشاشة تفتح منتقي الملفات. */
    fun onUploadRequested() {
        pickerMode = CvPickerMode.UPLOAD
        mutableState.update { it.copy(menuOpen = false) }
        viewModelScope.launch {
            eventChannel.send(CvFilesEvent.PickRequested(CvPickerMode.UPLOAD))
        }
    }

    /** "استبدال الملف" من القائمة: نفس المنتقي بس في وضع الاستبدال. */
    fun onReplaceRequested() {
        pickerMode = CvPickerMode.REPLACE
        mutableState.update { it.copy(menuOpen = false) }
        viewModelScope.launch {
            eventChannel.send(CvFilesEvent.PickRequested(CvPickerMode.REPLACE))
        }
    }

    /**
     * الملف اللي رجع من المنتقي (أو المحاكاة): بيروح رفع جديد أو استبدال
     * حسب الوضع المحفوظ في [SavedStateHandle].
     */
    fun onPickedFile(fileName: String, sizeKb: Int, source: String? = null) {
        val mode = pickerMode
        pickerMode = CvPickerMode.UPLOAD
        if (mode == CvPickerMode.REPLACE) {
            replaceFile(fileName, sizeKb, source)
        } else {
            onFilePicked(fileName, sizeKb, source)
        }
    }

    /** "إعادة تحليل الملف" من القائمة — نفس أمر التحليل على [targetCvId]. */
    fun onReanalyzeRequested() {
        mutableState.update { it.copy(menuOpen = false) }
        onAnalyze()
    }

    /** "حذف الملف" — بيحذف [targetCvId] وبيرجّع القائمة الجديدة. */
    fun onDeleteFile() {
        val cvId = mutableState.value.targetCvId ?: return
        if (mutableState.value.isDeleting) return
        mutableState.update { it.copy(menuOpen = false, isDeleting = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.deleteCv(cvId)) {
                is AppResult.Success -> {
                    mutableState.update {
                        it.copy(isDeleting = false, files = result.value)
                    }
                    eventChannel.send(CvFilesEvent.Notice(CvNotice.FILE_DELETED))
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isDeleting = false, actionError = result.error)
                }
            }
        }
    }

    private fun replaceFile(fileName: String, sizeKb: Int, source: String?) {
        val cvId = mutableState.value.targetCvId ?: return
        if (mutableState.value.isUploading) return
        mutableState.update { it.copy(isUploading = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.replaceCv(cvId, fileName, sizeKb, source)) {
                is AppResult.Success -> {
                    mutableState.update {
                        it.copy(
                            isUploading = false,
                            files = result.value,
                            actionError = null
                        )
                    }
                    eventChannel.send(CvFilesEvent.Notice(CvNotice.FILE_REPLACED))
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isUploading = false, actionError = result.error)
                }
            }
        }
    }

    fun onAnalyze() {
        val cvId = mutableState.value.targetCvId ?: return
        if (mutableState.value.isAnalyzing) return
        mutableState.update { it.copy(isAnalyzing = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.analyzeCv(cvId)) {
                is AppResult.Success -> {
                    mutableState.update { it.copy(isAnalyzing = false) }
                    eventChannel.send(CvFilesEvent.Analyzed(result.value))
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isAnalyzing = false, actionError = result.error) }
                    // Another parse-cv call holds the file: refresh and follow its state.
                    if (result.error == AppError.Conflict("CV_ALREADY_PROCESSING")) load()
                }
            }
        }
    }


    /** Tap on a file: ask for a signed link, then the screen opens it. */
    fun onOpenFileRequested(cvId: String) {
        if (mutableState.value.isOpening) return
        mutableState.update { it.copy(isOpening = true, actionError = null) }

        viewModelScope.launch {
            when (val result = cvRepository.signedFileUrl(cvId)) {
                is AppResult.Success -> {
                    mutableState.update { it.copy(isOpening = false) }
                    eventChannel.send(CvFilesEvent.OpenUrl(result.value))
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isOpening = false, actionError = result.error)
                }
            }
        }
    }

    private var pollJob: Job? = null

    /**
     * While a file is PROCESSING (a parse-cv call from elsewhere, or one that outlived the app's
     * wait) the list is re-read every few seconds, at most [MAX_POLLS] times.
     */
    private fun pollWhileProcessing() {
        pollJob?.cancel()
        if (mutableState.value.files.none { it.parseState == CvParseState.PROCESSING }) return
        pollJob = viewModelScope.launch {
            var attempts = 0
            while (attempts < MAX_POLLS && mutableState.value.files.any { it.parseState == CvParseState.PROCESSING }) {
                delay(POLL_MILLIS)
                attempts++
                when (val result = cvRepository.loadFiles()) {
                    is AppResult.Success -> mutableState.update { it.copy(files = result.value) }
                    is AppResult.Failure -> return@launch
                }
            }
        }
    }

    private companion object {
        /** مفتاح نوع الطلب في [SavedStateHandle]. */
        const val KEY_MODE = "cvPickerMode"
        const val POLL_MILLIS = 3_000L
        const val MAX_POLLS = 20
    }
}
