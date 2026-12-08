package com.example.alumni_connect_ai_redesign.feature.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** إشعار قصير بعد أمر ناجح على المهارات. */
enum class SkillsNotice { ADDED, UPDATED, DELETED }

/**
 * حوار المهارة المفتوح.
 *
 * [skillId] بـ null معناها إضافة جديدة. [years] نص لأن المستخدم بيكتبه،
 * والتحقق بيحصل في [SkillsViewModel] قبل الأمر.
 */
data class SkillEditorState(
    val skillId: String? = null,
    val name: String = "",
    val level: SkillLevel = SkillLevel.INTERMEDIATE,
    val years: String = "",
    val nameError: Boolean = false,
    val yearsError: Boolean = false
) {
    val isEditing: Boolean get() = skillId != null
}

/** حالة شاشة ٣١. */
data class SkillsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val items: List<Skill> = emptyList(),
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val editor: SkillEditorState? = null,
    val deleteTarget: Skill? = null,
    val isSaving: Boolean = false,
    val actionError: AppError? = null,
    val notice: SkillsNotice? = null
) {
    val isEmpty: Boolean get() = !isLoading && error == null && items.isEmpty()
}

/** ViewModel المهارات — قراءة، إضافة، تعديل، وحذف (بتأكيد). */
class SkillsViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(SkillsUiState())
    val state: StateFlow<SkillsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = profileRepository.loadSkills()) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        items = result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor,
                        error = null
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }

    fun retry() = load()

    fun onAddClick() {
        mutableState.update { it.copy(editor = SkillEditorState()) }
    }

    fun onEditClick(skill: Skill) {
        mutableState.update {
            it.copy(
                editor = SkillEditorState(
                    skillId = skill.id,
                    name = skill.name,
                    level = skill.level,
                    years = skill.years.toString()
                )
            )
        }
    }

    fun onEditorDismiss() {
        mutableState.update { it.copy(editor = null) }
    }

    fun onNameChange(value: String) {
        mutableState.update { current ->
            current.copy(
                editor = current.editor?.copy(name = value, nameError = false)
            )
        }
    }

    fun onLevelChange(level: SkillLevel) {
        mutableState.update { current ->
            current.copy(editor = current.editor?.copy(level = level))
        }
    }

    fun onYearsChange(value: String) {
        mutableState.update { current ->
            current.copy(
                editor = current.editor?.copy(years = value, yearsError = false)
            )
        }
    }

    /** تحقّق محلي ثم أمر واحد للمستودع (اللي بيتحقق تاني على السيرفر). */
    fun onEditorConfirm() {
        val current = mutableState.value
        val editor = current.editor ?: return
        if (current.isSaving) return

        val years = editor.years.trim().toIntOrNull()
        val nameError = editor.name.isBlank()
        val yearsError = years == null || years !in 0..60

        if (nameError || yearsError) {
            mutableState.update {
                it.copy(
                    editor = editor.copy(
                        nameError = nameError,
                        yearsError = yearsError
                    )
                )
            }
            return
        }

        mutableState.update { it.copy(isSaving = true, actionError = null) }

        viewModelScope.launch {
            val result = if (editor.isEditing) {
                profileRepository.updateSkill(
                    skillId = editor.skillId.orEmpty(),
                    name = editor.name,
                    level = editor.level,
                    years = years ?: 0
                )
            } else {
                profileRepository.addSkill(
                    name = editor.name,
                    level = editor.level,
                    years = years ?: 0
                )
            }

            when (result) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isSaving = false,
                        editor = null,
                        items = result.value,
                        notice = if (editor.isEditing) {
                            SkillsNotice.UPDATED
                        } else {
                            SkillsNotice.ADDED
                        }
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }

    fun onDeleteClick(skill: Skill) {
        mutableState.update { it.copy(deleteTarget = skill) }
    }

    fun onDeleteDismiss() {
        mutableState.update { it.copy(deleteTarget = null) }
    }

    fun onDeleteConfirm() {
        val target = mutableState.value.deleteTarget ?: return
        mutableState.update {
            it.copy(deleteTarget = null, isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            when (val result = profileRepository.deleteSkill(target.id)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(
                        isSaving = false,
                        items = result.value,
                        notice = SkillsNotice.DELETED
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }

    fun onNoticeShown() {
        mutableState.update { it.copy(notice = null) }
    }
}
