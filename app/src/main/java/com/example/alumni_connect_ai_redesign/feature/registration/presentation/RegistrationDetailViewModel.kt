package com.example.alumni_connect_ai_redesign.feature.registration.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.ProgramRegistration
import com.example.alumni_connect_ai_redesign.domain.repository.ProgramRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** حالة شاشة تسجيلي (١٧ و١٨). */
data class RegistrationDetailUiState(
    val isLoading: Boolean = true,
    val registration: ProgramRegistration? = null,
    val error: AppError? = null,
    val isCancelling: Boolean = false,
    val isCancelDialogVisible: Boolean = false,
    val actionError: AppError? = null
)

/**
 * ViewModel تسجيلي.
 *
 * الإلغاء أمر (command) بيرجّع التسجيل بحالته الجديدة من المستودع، والواجهة
 * بتتحدّث من الرد نفسه — مش بتغيّر الحالة محلياً وتستنى تأكيد.
 *
 * كل الأحداث هنا دالة واحدة في اتجاه واحد: الشاشة بتنادي، والحالة بتنزل.
 */
class RegistrationDetailViewModel(
    private val programRepository: ProgramRepository,
    private val registrationId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(RegistrationDetailUiState())
    val state: StateFlow<RegistrationDetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = programRepository.loadRegistration(registrationId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, registration = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, registration = null, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    /** المستخدم دوس "إلغاء التسجيل" — بنعرض التأكيد الأول. */
    fun onCancelRequested() {
        mutableState.update { it.copy(isCancelDialogVisible = true, actionError = null) }
    }

    /** المستخدم رجع في التأكيد. */
    fun onCancelDismissed() {
        mutableState.update { it.copy(isCancelDialogVisible = false) }
    }

    /** المستخدم أكّد الإلغاء — بننادي أمر الإلغاء ونستبدل التسجيل برد المستودع. */
    fun onCancelConfirmed() {
        val current = mutableState.value.registration ?: return
        if (mutableState.value.isCancelling) return

        mutableState.update {
            it.copy(
                isCancelDialogVisible = false,
                isCancelling = true,
                actionError = null
            )
        }

        viewModelScope.launch {
            when (val result = programRepository.cancelRegistration(current.id)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isCancelling = false,
                        registration = result.value,
                        actionError = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isCancelling = false, actionError = result.error)
                }
            }
        }
    }
}
