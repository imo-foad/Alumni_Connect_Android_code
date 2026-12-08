package com.example.alumni_connect_ai_redesign.feature.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot
import com.example.alumni_connect_ai_redesign.domain.repository.HomeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * حالة لوحة الخريج (شاشة ٠٧).
 *
 * [snapshot] فاضلة (`null`) قبل أول تحميل ناجح، و[error] بتتحط لو التحميل فشل
 * — الشاشة بتعرض زر "إعادة المحاولة" وقتها.
 */
data class HomeUiState(
    val isLoading: Boolean = true,
    val snapshot: HomeSnapshot? = null,
    val error: AppError? = null
)

/**
 * ViewModel لوحة الخريج.
 *
 * التحميل بيبدأ مع أول إنشاء للـ ViewModel، و[retry] بيعيده بعد فشل. الشاشة
 * مش عارفة مستودع ولا شبكة — كل التعامل هنا، وكل النصوص بتتحوّل لعرض في
 * الشاشة عشان الـ ViewModel يفضل قابل للاختبار على JVM.
 */
class HomeViewModel(
    private val homeRepository: HomeRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = homeRepository.loadHome()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, snapshot = result.value, error = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    /** إعادة المحاولة بعد فشل التحميل. */
    fun retry() = load()
}
