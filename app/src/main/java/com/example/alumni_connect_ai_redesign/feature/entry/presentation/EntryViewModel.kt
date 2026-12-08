package com.example.alumni_connect_ai_redesign.feature.entry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.EntryDestination
import com.example.alumni_connect_ai_redesign.domain.model.EntryRules
import com.example.alumni_connect_ai_redesign.domain.repository.AccountEntryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntryUiState(
    val error: AppError? = null
)

/** حدث لمرة واحدة: روح للوجهة دي. */
sealed class EntryEvent {
    data class Go(val destination: EntryDestination) : EntryEvent()
}

/**
 * بعد الدخول (أو عند فتح التطبيق بجلسة): بيجيب هويات الحساب ويقرر الوجهة بـ [EntryRules].
 * الفشل بيظهر بزر إعادة محاولة — مفيش وجهة افتراضية مخفية.
 */
class EntryViewModel(
    private val repository: AccountEntryRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(EntryUiState())
    val state: StateFlow<EntryUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<EntryEvent>(Channel.BUFFERED)
    val events: Flow<EntryEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(error = null) }
        viewModelScope.launch {
            when (val result = repository.loadAccountIdentities()) {
                is AppResult.Success ->
                    eventChannel.send(EntryEvent.Go(EntryRules.resolve(result.value)))

                is AppResult.Failure -> mutableState.update { it.copy(error = result.error) }
            }
        }
    }

    fun retry() = load()
}
