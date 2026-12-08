package com.example.alumni_connect_ai_redesign.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.localization.AppLanguage
import com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacyPreferences
import com.example.alumni_connect_ai_redesign.domain.model.PrivacySetting
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حوار تأكيد مفتوح فوق الشاشة. */
enum class SettingsDialog { NONE, DELETE_ACCOUNT, SIGN_OUT }

/** تنبيه لمرة واحدة بيتعرض كـ Toast. */
enum class SettingsNotice { SAVED, SAVE_FAILED, DELETE_REQUESTED }

/**
 * حالة شاشة الإعدادات (٣٦).
 *
 * [pending] فيها صفوف الخصوصية اللي التغيير بتاعها لسه في السكة، عشان المفتاح
 * ما يتحركش مرتين قبل رد المستودع. [signedOut] إشارة للتنقّل بعد ما الجلسة
 * تتمسح فعلاً.
 */
data class SettingsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val privacy: PrivacyPreferences? = null,
    val pending: Set<PrivacySetting> = emptySet(),
    val dialog: SettingsDialog = SettingsDialog.NONE,
    val isSubmitting: Boolean = false,
    val notice: SettingsNotice? = null,
    val signedOut: Boolean = false
)

/**
 * ViewModel الإعدادات — خصوصية، طلب حذف الحساب، وتسجيل خروج.
 *
 * اللغة بتتغيّر عن طريق [LanguagePreferences] مباشرة (تفضيل محلي)، فالشجرة
 * كلها بتتحدّث من نفس المصدر اللي [com.example.alumni_connect_ai_redesign.AlumniConnectApp]
 * بيقرا منه.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val languagePreferences: LanguagePreferences,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = settingsRepository.loadPrivacy()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, privacy = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    val failure = result.error
                    // حساب من غير صف خريج (هيئة تدريس): مفيش مفاتيح خصوصية،
                    // فبنخفي قسم الخصوصية بدل ما الشاشة كلها تبقى خطأ.
                    if (failure is AppError.Forbidden && failure.code == GRADUATE_REQUIRED_CODE) {
                        it.copy(isLoading = false, privacy = null, error = null)
                    } else {
                        it.copy(isLoading = false, privacy = null, error = failure)
                    }
                }
            }
        }
    }

    fun retry() = load()

    /** اختيار اللغة — بيحفظ التفضيل فوراً، والشجرة بتعيد الرسم من الـ flow. */
    fun selectLanguage(language: AppLanguage) {
        languagePreferences.setLanguage(language)
    }

    /** قلب مفتاح خصوصية واحد. */
    fun setPrivacy(setting: PrivacySetting, hidden: Boolean) {
        val current = mutableState.value
        if (setting in current.pending) return
        val privacy = current.privacy ?: return
        if (privacy.isHidden(setting) == hidden) return

        mutableState.update { it.copy(pending = it.pending + setting) }

        viewModelScope.launch {
            when (val result = settingsRepository.setPrivacy(setting, hidden)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        privacy = result.value,
                        pending = it.pending - setting,
                        notice = SettingsNotice.SAVED
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(
                        pending = it.pending - setting,
                        notice = SettingsNotice.SAVE_FAILED
                    )
                }
            }
        }
    }

    fun openDialog(dialog: SettingsDialog) {
        mutableState.update { it.copy(dialog = dialog) }
    }

    fun dismissDialog() {
        mutableState.update { it.copy(dialog = SettingsDialog.NONE) }
    }

    /** طلب حذف الحساب — تسجيل للمراجعة، مش حذف فوري. */
    fun confirmDeleteAccount() {
        val current = mutableState.value
        if (current.isSubmitting) return

        mutableState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            when (val result = settingsRepository.requestAccountDeletion()) {
                is AppResult.Success -> {
                    // السيرفر بيحوّل الحساب لـ SUSPENDED في نفس النداء، فالجلسة
                    // بقت مش صالحة لأي طلب بعده — بنسجّل خروج على طول. التنبيه
                    // Toast بيفضل ظاهر بعد التنقّل، فالمستخدم لسه شايف النتيجة.
                    sessionRepository.clear()
                    mutableState.update {
                        it.copy(
                            isSubmitting = false,
                            dialog = SettingsDialog.NONE,
                            notice = SettingsNotice.DELETE_REQUESTED,
                            signedOut = true
                        )
                    }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(
                        isSubmitting = false,
                        dialog = SettingsDialog.NONE,
                        notice = SettingsNotice.SAVE_FAILED
                    )
                }
            }
        }
    }

    /** تسجيل الخروج — بيمسح الجلسة، والتنقّل بيتعمل في طبقة التنقّل. */
    fun confirmSignOut() {
        val current = mutableState.value
        if (current.isSubmitting) return

        mutableState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            sessionRepository.clear()
            mutableState.update {
                it.copy(
                    isSubmitting = false,
                    dialog = SettingsDialog.NONE,
                    signedOut = true
                )
            }
        }
    }

    fun onNoticeShown() {
        mutableState.update { it.copy(notice = null) }
    }

    private companion object {
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
    }
}
