package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تبويبات الشاشة (٣٣). */
enum class CredentialTab { PROJECTS, CERTIFICATIONS, COURSES }

/** الحوار المفتوح فوق الشاشة. */
enum class CredentialDialog { NONE, PROJECT, CERTIFICATION, COURSE }

/** عنصر مستني تأكيد الحذف: النوع والمعرّف بس، الاسم مش محتاجينه في الحوار. */
data class PendingDelete(val tab: CredentialTab, val id: String)

/**
 * حالة شاشة الشهادات والدورات.
 *
 * [isSaving] بتمنع ضغطتين ورا بعض، و[actionError] خطأ أمر كتابة بيتعرض فوق
 * القائمة من غير ما يمسح اللي متحمّل خلاص.
 */
data class CredentialsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val tab: CredentialTab = CredentialTab.PROJECTS,
    val projects: List<Project> = emptyList(),
    val certifications: List<Certification> = emptyList(),
    val courses: List<Course> = emptyList(),
    val dialog: CredentialDialog = CredentialDialog.NONE,
    val pendingDelete: PendingDelete? = null,
    val isSaving: Boolean = false,
    val actionError: AppError? = null
) {
    val onProjects: Boolean get() = tab == CredentialTab.PROJECTS

    val onCertifications: Boolean get() = tab == CredentialTab.CERTIFICATIONS

    val onCourses: Boolean get() = tab == CredentialTab.COURSES

    val isEmpty: Boolean
        get() = when (tab) {
            CredentialTab.PROJECTS -> projects.isEmpty()
            CredentialTab.CERTIFICATIONS -> certifications.isEmpty()
            CredentialTab.COURSES -> courses.isEmpty()
        }
}

/** ViewModel الشهادات والدورات — قراءة، إضافة، وحذف. */
class CredentialsViewModel(
    private val credentialsRepository: CredentialsRepository,
    private val projectsRepository: ProjectsRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(CredentialsUiState())
    val state: StateFlow<CredentialsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            val certifications = when (val result = credentialsRepository.loadCertifications()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, error = result.error) }
                    return@launch
                }
            }
            val courses = when (val result = credentialsRepository.loadCourses()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, error = result.error) }
                    return@launch
                }
            }
            val projects = when (val result = projectsRepository.loadProjects()) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoading = false, error = result.error) }
                    return@launch
                }
            }
            mutableState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    projects = projects,
                    certifications = certifications,
                    courses = courses
                )
            }
        }
    }

    fun retry() = load()

    fun selectTab(tab: CredentialTab) {
        mutableState.update { it.copy(tab = tab) }
    }

    fun openDialog(dialog: CredentialDialog) {
        mutableState.update { it.copy(dialog = dialog, actionError = null) }
    }

    fun dismissDialog() {
        mutableState.update { it.copy(dialog = CredentialDialog.NONE) }
    }

    /** [values] = العنوان، الجهة، السنة (اختياري). */
    fun confirmCertification(values: List<String>) {
        if (values.size < 3 || mutableState.value.isSaving) return
        val title = values[0].trim()
        if (title.isEmpty()) {
            mutableState.update {
                it.copy(dialog = CredentialDialog.NONE, actionError = AppError.Validation(TITLE_REQUIRED))
            }
            return
        }
        save(
            call = {
                credentialsRepository.addCertification(
                    title = title,
                    issuer = values[1],
                    year = yearOf(values[2])
                )
            }
        ) { state, list -> state.copy(certifications = list) }
    }

    /** [values] = العنوان، الجهة المقدّمة، السنة (اختياري). */
    fun confirmCourse(values: List<String>) {
        if (values.size < 3 || mutableState.value.isSaving) return
        val title = values[0].trim()
        if (title.isEmpty()) {
            mutableState.update {
                it.copy(dialog = CredentialDialog.NONE, actionError = AppError.Validation(TITLE_REQUIRED))
            }
            return
        }
        save(
            call = {
                credentialsRepository.addCourse(
                    title = title,
                    provider = values[1],
                    year = yearOf(values[2])
                )
            }
        ) { state, list -> state.copy(courses = list) }
    }

    /** [values] = الاسم، الوصف، الرابط (اختياري). */
    fun confirmProject(values: List<String>) {
        if (values.size < 3 || mutableState.value.isSaving) return
        val title = values[0].trim()
        if (title.isEmpty()) {
            mutableState.update {
                it.copy(dialog = CredentialDialog.NONE, actionError = AppError.Validation(PROJECT_TITLE_REQUIRED))
            }
            return
        }
        save(
            call = {
                projectsRepository.addProject(
                    title = title,
                    description = values[1],
                    referenceUrl = values[2]
                )
            }
        ) { state, list -> state.copy(projects = list) }
    }

    fun deleteProject(id: String) = save(
        call = { projectsRepository.deleteProject(id) }
    ) { state, list -> state.copy(projects = list) }

    fun deleteCertification(id: String) = save(
        call = { credentialsRepository.deleteCertification(id) }
    ) { state, list -> state.copy(certifications = list) }

    fun deleteCourse(id: String) = save(
        call = { credentialsRepository.deleteCourse(id) }
    ) { state, list -> state.copy(courses = list) }

    /** طلب حذف: بيفتح حوار التأكيد بدل ما يمسح على طول. */
    fun requestDeleteProject(id: String) = requestDelete(CredentialTab.PROJECTS, id)

    fun requestDeleteCertification(id: String) = requestDelete(CredentialTab.CERTIFICATIONS, id)

    fun requestDeleteCourse(id: String) = requestDelete(CredentialTab.COURSES, id)

    private fun requestDelete(tab: CredentialTab, id: String) {
        if (mutableState.value.isSaving) return
        mutableState.update {
            it.copy(pendingDelete = PendingDelete(tab, id), actionError = null)
        }
    }

    /** إغلاق الحوار من غير حذف. */
    fun dismissDelete() {
        mutableState.update { it.copy(pendingDelete = null) }
    }

    /** تأكيد الحذف: بينفّذ الحذف اللي الحوار طلبه. */
    fun confirmDelete() {
        val pending = mutableState.value.pendingDelete ?: return
        mutableState.update { it.copy(pendingDelete = null) }
        when (pending.tab) {
            CredentialTab.PROJECTS -> deleteProject(pending.id)
            CredentialTab.CERTIFICATIONS -> deleteCertification(pending.id)
            CredentialTab.COURSES -> deleteCourse(pending.id)
        }
    }

    private fun <T> save(
        call: suspend () -> AppResult<List<T>>,
        update: (CredentialsUiState, List<T>) -> CredentialsUiState
    ) {
        if (mutableState.value.isSaving) return
        mutableState.update { it.copy(isSaving = true, dialog = CredentialDialog.NONE, actionError = null) }

        viewModelScope.launch {
            when (val result = call()) {
                is AppResult.Success -> mutableState.update {
                    update(it, result.value).copy(isSaving = false, actionError = null)
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(isSaving = false, actionError = result.error)
                }
            }
        }
    }

    /** السنة اختيارية: خانة فاضية = مفيش تاريخ، مش صفر. */
    private fun yearOf(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()

    private companion object {
        const val TITLE_REQUIRED = "CREDENTIAL_TITLE_REQUIRED"
        const val PROJECT_TITLE_REQUIRED = "PROJECT_TITLE_REQUIRED"
    }
}
