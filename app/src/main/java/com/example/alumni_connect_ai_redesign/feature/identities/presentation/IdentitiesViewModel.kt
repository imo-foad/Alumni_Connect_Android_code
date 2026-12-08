package com.example.alumni_connect_ai_redesign.feature.identities.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Identity
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.repository.IdentityRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة شاشة الهويات (الإطارين ٠٨ و٠٩).
 *
 * [identities] فاضية + [isLoading] خلصت + مفيش [error] = الحالة الفاضية
 * (الإطار ٠٩). [switchError] للفشل اللي بيحصل وقت تبديل الهوية النشطة.
 */
/** حدث لمرة واحدة: الهوية اتفعّلت وليها لوحة خاصة. */
sealed interface IdentitiesEvent {
    data class OpenDashboard(val kind: IdentityKind) : IdentitiesEvent
}

data class IdentitiesUiState(
    val isLoading: Boolean = true,
    val identities: List<Identity> = emptyList(),
    val error: AppError? = null,
    val isSwitching: Boolean = false,
    val switchError: AppError? = null,
) {
    /** الحالة الفاضية زي الإطار ٠٩ — مفيش هويات ولا خطأ. */
    val isEmpty: Boolean
        get() = !isLoading && error == null && identities.isEmpty()
}

/**
 * ViewModel الهويات.
 *
 * التحميل مرة واحدة مع أول إنشاء، و[activate] بتنقل الهوية النشطة عبر
 * المستودع وبترجّع القائمة المحدّثة. الصلاحيات نفسها مش بتتعدّل من هنا —
 * المستند بينص إن المنصة هي اللي بتحدّدها.
 */
class IdentitiesViewModel(
    private val identityRepository: IdentityRepository
) : ViewModel() {

    private companion object {
        /** الهويات اللي ليها لوحة خاصة: طالب وهيئة وشركة وأدمن. الخريج لوحته الرئيسية. */
        val ROLE_DASHBOARD_KINDS = setOf(
            IdentityKind.STUDENT,
            IdentityKind.FACULTY,
            IdentityKind.COMPANY,
            IdentityKind.ADMIN
        )
    }

    private val mutableState = MutableStateFlow(IdentitiesUiState())
    val state: StateFlow<IdentitiesUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<IdentitiesEvent>(Channel.BUFFERED)
    val events: Flow<IdentitiesEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null, switchError = null) }

        viewModelScope.launch {
            when (val result = identityRepository.loadIdentities()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, identities = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    /** تنشيط هوية تانية — بيتم عبر المستودع عشان يفضل مصدر واحد للحقيقة. */
    fun activate(identityId: String) {
        val current = mutableState.value
        if (current.isSwitching) return
        if (current.identities.firstOrNull { it.id == identityId }?.isActive == true) return

        mutableState.update { it.copy(isSwitching = true, switchError = null) }

        viewModelScope.launch {
            when (val result = identityRepository.activateIdentity(identityId)) {
                is AppResult.Success -> {
                    // الهويات اللي ليها لوحة خاصة بتفتحها بعد التفعيل:
                    // طالب → ٣٧، هيئة تدريس → ٣٨، شركة → ٣٩. الخريج لوحته هي الرئيسية.
                    val activated = result.value.firstOrNull { it.id == identityId }
                    mutableState.update {
                        it.copy(
                            isSwitching = false,
                            identities = result.value,
                            switchError = null
                        )
                    }
                    activated?.kind
                        ?.takeIf { kind -> kind in ROLE_DASHBOARD_KINDS }
                        ?.let { kind -> eventChannel.send(IdentitiesEvent.OpenDashboard(kind)) }
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSwitching = false, switchError = result.error)
                }
            }
        }
    }
}
