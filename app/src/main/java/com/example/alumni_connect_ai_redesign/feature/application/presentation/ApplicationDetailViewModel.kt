package com.example.alumni_connect_ai_redesign.feature.application.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Application
import com.example.alumni_connect_ai_redesign.domain.repository.ApplicationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة تفاصيل الطلب (١٣).
 *
 * [isWithdrawDialogVisible] في الـ ViewModel مش في الشاشة، عشان القرار
 * يفضل قابل للاختبار ولما الشاشة تتعاد بنائها ميفتحش لوحده.
 */
data class ApplicationDetailUiState(
    val isLoading: Boolean = true,
    val application: Application? = null,
    val loadError: AppError? = null,
    val isWithdrawing: Boolean = false,
    val withdrawError: AppError? = null,
    val isWithdrawDialogVisible: Boolean = false
) {
    val canWithdraw: Boolean
        get() = application != null &&
            !isWithdrawing &&
            application.status != com.example.alumni_connect_ai_redesign.domain.model.ApplicationStatus.WITHDRAWN
}

/**
 * ViewModel تفاصيل الطلب.
 *
 * السحب بيمرّ على المستودع وبيحدّث الطلب بنتيجته، فالسجل بيزيد سطر "مسحوب"
 * من غير ما الشاشة تخترع حالة من عندها.
 */
class ApplicationDetailViewModel(
    private val applicationRepository: ApplicationRepository,
    private val applicationId: String
) : ViewModel() {

    private val mutableState = MutableStateFlow(ApplicationDetailUiState())
    val state: StateFlow<ApplicationDetailUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, loadError = null) }

        viewModelScope.launch {
            when (val result = applicationRepository.loadApplication(applicationId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, application = result.value, loadError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, loadError = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onWithdrawClicked() {
        mutableState.update { it.copy(isWithdrawDialogVisible = true) }
    }

    fun onWithdrawDismissed() {
        mutableState.update { it.copy(isWithdrawDialogVisible = false) }
    }

    fun confirmWithdraw() {
        mutableState.update {
            it.copy(isWithdrawDialogVisible = false, isWithdrawing = true, withdrawError = null)
        }

        viewModelScope.launch {
            when (val result = applicationRepository.withdraw(applicationId)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isWithdrawing = false, application = result.value)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isWithdrawing = false, withdrawError = result.error)
                }
            }
        }
    }
}
