package com.example.alumni_connect_ai_redesign.feature.account.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة إجراءات الحساب.
 *
 * [signedOut] إشارة للتنقّل بعد ما الجلسة تتمسح فعلاً — نفس نمط
 * SettingsViewModel، والتنقّل بيتعمل في طبقة التنقّل مش هنا.
 */
data class AccountActionsUiState(
    val confirmSignOut: Boolean = false,
    val isSubmitting: Boolean = false,
    val signedOut: Boolean = false
)

/**
 * إجراءات الحساب من لوحة الشركة أو الإدارة.
 *
 * الشاشتين دول كانوا مسدودين: مفيش خروج ومفيش تبديل هوية، والرجوع بيقفل
 * التطبيق. الشاشة دي بتدّي الطريقين، والجلسة هي المصدر الوحيد للحقيقة.
 */
class AccountActionsViewModel(
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(AccountActionsUiState())
    val state: StateFlow<AccountActionsUiState> = mutableState.asStateFlow()

    fun openSignOutConfirm() {
        mutableState.update { it.copy(confirmSignOut = true) }
    }

    fun dismissSignOutConfirm() {
        mutableState.update { it.copy(confirmSignOut = false) }
    }

    /** تسجيل الخروج — بيمسح الجلسة، والتنقّل بيتعمل في طبقة التنقّل. */
    fun confirmSignOut() {
        if (mutableState.value.isSubmitting) return
        mutableState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            sessionRepository.clear()
            mutableState.update {
                it.copy(isSubmitting = false, confirmSignOut = false, signedOut = true)
            }
        }
    }
}
