#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 39 — شاشة الشهادات والدورات (النصف التاني من شغل الجولة)

الإطار ٣٣ في التصميم هو شاشة "مشاريع وشهادات" بأربع تبويبات. الجولة دي بتعمل
التبويبين اللي طلبهم المستخدم (الشهادات والدورات) بإضافة وحذف يدوي، وباقي
التبويبين (المشاريع والإنجازات) لسه.

من العقد:
- `certifications`: الإدراج والتعديل والحذف مسموحين لصفوف المستخدم نفسه.
  الأعمدة: title (إلزامي)، issuer، issue_date، reference_url.
- `courses`: الإدراج مسموح، والسيرفر بيختم الصف `SELF_REPORTED`، والتعديل
  والحذف مسموحين لصفوف المستخدم.

الصف الجديد في شاشة الملف (٢٨) مش موجود في التصميم — مضاف بنفس عناصر الصفوف
التانية، وده متسجّل في الكود وفي الـ README.

السكربت idempotent، والـ README بيتخطى لو مش موجود.
"""

import os
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

MODELS = '''package com.example.alumni_connect_ai_redesign.domain.model

/** شهادة في تبويب "الشهادات" (الإطار ٣٣). */
data class Certification(
    val id: String,
    val title: String,
    val issuer: String,
    val year: Int?
)

/** دورة في تبويب "الدورات" (الإطار ٣٣). */
data class Course(
    val id: String,
    val title: String,
    val provider: String,
    val year: Int?,
    val duration: String
)
'''

REPO = '''package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course

/**
 * عقد الشهادات والدورات (الإطار ٣٣).
 *
 * كل أمر كتابة بيرجّع القائمة كاملة بعد التغيير، زي باقي المستودعات، فالـ
 * ViewModel بيستبدل الحالة بالرد بدل ما يعدّلها محليًا.
 */
interface CredentialsRepository {

    suspend fun loadCertifications(): AppResult<List<Certification>>

    suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>>

    suspend fun deleteCertification(id: String): AppResult<List<Certification>>

    suspend fun loadCourses(): AppResult<List<Course>>

    suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>>

    suspend fun deleteCourse(id: String): AppResult<List<Course>>
}
'''

ROW_MAPPER = '''package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course

/**
 * صفوف `certifications` و`courses` (الإطار ٣٣).
 *
 * التاريخ في الجدولين `date`، والشاشة بتعرض السنة بس، فبناخد أول أربع حروف.
 * الصف اللي مالوش عنوان بيتخطى لأنه مش صالح للعرض.
 */
object CredentialRowMapper {

    const val CERT_SELECT = "id,title,issuer,issue_date"
    const val COURSE_SELECT = "id,title,provider,completion_date,duration"

    fun certification(row: Map<String, Any?>): Certification? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Certification(
            id = id,
            title = title,
            issuer = AppRows.text(row, "issuer") ?: "",
            year = year(AppRows.text(row, "issue_date"))
        )
    }

    fun course(row: Map<String, Any?>): Course? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Course(
            id = id,
            title = title,
            provider = AppRows.text(row, "provider") ?: "",
            year = year(AppRows.text(row, "completion_date")),
            duration = AppRows.text(row, "duration") ?: ""
        )
    }

    /** "2024-05-01" → 2024، وأي شكل تاني → null. */
    private fun year(date: String?): Int? =
        date?.take(4)?.takeIf { it.length == 4 }?.toIntOrNull()
}
'''

REAL_REPO = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.CredentialRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/**
 * الشهادات والدورات من Supabase المحلي.
 *
 * - `certifications`: إدراج/تعديل/حذف لصفوف المستخدم (RLS).
 * - `courses`: الإدراج بياخد `graduate_id` والعنوان، والسيرفر بيختم الصف
 *   `SELF_REPORTED`، والتعديل والحذف مسموحين.
 * - التاريخ بيتكتب أول يناير من السنة المختارة، زي باقي تواريخ الملف، والشاشة
 *   بتعرض السنة بس.
 */
class RealCredentialsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : CredentialsRepository {

    override suspend fun loadCertifications(): AppResult<List<Certification>> = certifications()

    override suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/certifications",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "issuer" to issuer.trim().takeIf { it.isNotEmpty() },
                "issue_date" to year?.let { firstOfJanuary(it) }
            )
        ).getOrReturn { return it }
        return certifications()
    }

    override suspend fun deleteCertification(id: String): AppResult<List<Certification>> {
        gateway.remove("rest/v1/certifications", mapOf("id" to "eq.$id"))
            .getOrReturn { return it }
        return certifications()
    }

    override suspend fun loadCourses(): AppResult<List<Course>> = courses()

    override suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/courses",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "provider" to provider.trim().takeIf { it.isNotEmpty() },
                "completion_date" to year?.let { firstOfJanuary(it) }
            )
        ).getOrReturn { return it }
        return courses()
    }

    override suspend fun deleteCourse(id: String): AppResult<List<Course>> {
        gateway.remove("rest/v1/courses", mapOf("id" to "eq.$id")).getOrReturn { return it }
        return courses()
    }

    private suspend fun certifications(): AppResult<List<Certification>> {
        val rows = gateway.rows(
            "rest/v1/certifications",
            mapOf("select" to CredentialRowMapper.CERT_SELECT, "order" to "issue_date.desc.nullslast")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { CredentialRowMapper.certification(it) })
    }

    private suspend fun courses(): AppResult<List<Course>> {
        val rows = gateway.rows(
            "rest/v1/courses",
            mapOf("select" to CredentialRowMapper.COURSE_SELECT, "order" to "completion_date.desc.nullslast")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { CredentialRowMapper.course(it) })
    }

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun firstOfJanuary(year: Int): String = year.toString() + "-01-01"

    private companion object {
        const val TITLE_REQUIRED_CODE = "CREDENTIAL_TITLE_REQUIRED"
    }
}
'''

FAKE_REPO = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: شهادة ودورة زي ما التصميم بيعرضهم.
 * - [EMPTY]: مفيش أي حاجة، عشان تتجرب الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class CredentialsScenario { DEFAULT, EMPTY, ERROR }

/**
 * تنفيذ مؤقت للشهادات والدورات — نفس عقد السيرفر، والقوايم في الذاكرة.
 */
class FakeCredentialsRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 350L,
    private val scenario: CredentialsScenario = CredentialsScenario.DEFAULT
) : CredentialsRepository {

    private var certifications: List<Certification> = when (scenario) {
        CredentialsScenario.EMPTY -> emptyList()
        else -> listOf(
            Certification(
                id = "cert-1",
                title = "Google Data Analytics",
                issuer = "Google",
                year = 2025
            )
        )
    }

    private var courses: List<Course> = when (scenario) {
        CredentialsScenario.EMPTY -> emptyList()
        else -> listOf(
            Course(
                id = "course-1",
                title = "Python لتحليل البيانات",
                provider = "Coursera",
                year = 2024,
                duration = "6 أسابيع"
            )
        )
    }

    private var counter = 0

    override suspend fun loadCertifications(): AppResult<List<Certification>> =
        read { certifications }

    override suspend fun addCertification(
        title: String,
        issuer: String,
        year: Int?
    ): AppResult<List<Certification>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        certifications = listOf(
            Certification(
                id = "cert-new-" + counter,
                title = title.trim(),
                issuer = issuer.trim(),
                year = year
            )
        ) + certifications
        certifications
    }

    override suspend fun deleteCertification(id: String): AppResult<List<Certification>> = write {
        certifications = certifications.filterNot { it.id == id }
        certifications
    }

    override suspend fun loadCourses(): AppResult<List<Course>> = read { courses }

    override suspend fun addCourse(
        title: String,
        provider: String,
        year: Int?
    ): AppResult<List<Course>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        courses = listOf(
            Course(
                id = "course-new-" + counter,
                title = title.trim(),
                provider = provider.trim(),
                year = year,
                duration = ""
            )
        ) + courses
        courses
    }

    override suspend fun deleteCourse(id: String): AppResult<List<Course>> = write {
        courses = courses.filterNot { it.id == id }
        courses
    }

    private suspend fun <T> read(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == CredentialsScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }

    private suspend fun <T> write(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario != CredentialsScenario.DEFAULT) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }
}
'''

VIEW_MODEL = '''package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** تبويبات الشاشة (٣٣). */
enum class CredentialTab { CERTIFICATIONS, COURSES }

/** الحوار المفتوح فوق الشاشة. */
enum class CredentialDialog { NONE, CERTIFICATION, COURSE }

/**
 * حالة شاشة الشهادات والدورات.
 *
 * [isSaving] بتمنع ضغطتين ورا بعض، و[actionError] خطأ أمر كتابة بيتعرض فوق
 * القائمة من غير ما يمسح اللي متحمّل خلاص.
 */
data class CredentialsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val tab: CredentialTab = CredentialTab.CERTIFICATIONS,
    val certifications: List<Certification> = emptyList(),
    val courses: List<Course> = emptyList(),
    val dialog: CredentialDialog = CredentialDialog.NONE,
    val isSaving: Boolean = false,
    val actionError: AppError? = null
) {
    val onCertifications: Boolean get() = tab == CredentialTab.CERTIFICATIONS

    val isEmpty: Boolean
        get() = if (onCertifications) certifications.isEmpty() else courses.isEmpty()
}

/** ViewModel الشهادات والدورات — قراءة، إضافة، وحذف. */
class CredentialsViewModel(
    private val credentialsRepository: CredentialsRepository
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
            mutableState.update {
                it.copy(
                    isLoading = false,
                    error = null,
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

    fun deleteCertification(id: String) = save(
        call = { credentialsRepository.deleteCertification(id) }
    ) { state, list -> state.copy(certifications = list) }

    fun deleteCourse(id: String) = save(
        call = { credentialsRepository.deleteCourse(id) }
    ) { state, list -> state.copy(courses = list) }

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
    }
}
'''

VIEW_MODEL_FACTORY = '''package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/** مصنع شاشة الشهادات والدورات (٣٣). */
class CredentialsViewModelFactory(
    private val credentialsRepository: CredentialsRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return CredentialsViewModel(credentialsRepository = credentialsRepository) as T
    }
}
'''

SCREEN = '''package com.example.alumni_connect_ai_redesign.feature.credentials.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.common.error.messageRes
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButton
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonSize
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppButtonVariant
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppEmptyState
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppErrorView
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppLoadingIndicator
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStrip
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTabStripItem
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTextField
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppTopBar
import com.example.alumni_connect_ai_redesign.core.designsystem.token.AppSpacing
import com.example.alumni_connect_ai_redesign.core.designsystem.token.LocalAppPalette
import com.example.alumni_connect_ai_redesign.core.designsystem.token.screenTopInset
import com.example.alumni_connect_ai_redesign.core.localization.appString
import com.example.alumni_connect_ai_redesign.domain.model.Certification
import com.example.alumni_connect_ai_redesign.domain.model.Course

/**
 * شاشة الشهادات والدورات (تبويبين من الإطار ٣٣).
 *
 * التصميم بيرسم أربع تبويبات؛ اللي اتنفّذ هنا الشهادات والدورات لأنهم اللي
 * ليهم إدخال يدوي مطلوب. المشاريع والإنجازات لسه.
 */
@Composable
fun CredentialsScreenRoute(
    viewModel: CredentialsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CredentialsScreen(
        state = state,
        onBack = onBack,
        onRetry = viewModel::retry,
        onSelectTab = viewModel::selectTab,
        onAdd = { tab ->
            viewModel.openDialog(
                if (tab == CredentialTab.CERTIFICATIONS) {
                    CredentialDialog.CERTIFICATION
                } else {
                    CredentialDialog.COURSE
                }
            )
        },
        onDeleteCertification = viewModel::deleteCertification,
        onDeleteCourse = viewModel::deleteCourse
    )

    when (state.dialog) {
        CredentialDialog.NONE -> Unit

        CredentialDialog.CERTIFICATION -> CredentialFormDialog(
            title = appString(R.string.credentials_add_cert),
            firstLabel = appString(R.string.credentials_cert_title),
            secondLabel = appString(R.string.credentials_issuer),
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCertification
        )

        CredentialDialog.COURSE -> CredentialFormDialog(
            title = appString(R.string.credentials_add_course),
            firstLabel = appString(R.string.credentials_course_title),
            secondLabel = appString(R.string.credentials_provider),
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCourse
        )
    }
}

@Composable
fun CredentialsScreen(
    state: CredentialsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectTab: (CredentialTab) -> Unit,
    onAdd: (CredentialTab) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
            .screenTopInset()
    ) {
        AppTopBar(
            title = appString(R.string.credentials_title),
            onBack = onBack,
            backDescription = appString(R.string.action_back)
        )

        AppTabStrip(
            items = listOf(
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_certs),
                    selected = state.onCertifications,
                    onClick = { onSelectTab(CredentialTab.CERTIFICATIONS) }
                ),
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_courses),
                    selected = !state.onCertifications,
                    onClick = { onSelectTab(CredentialTab.COURSES) }
                )
            ),
            modifier = Modifier.padding(
                start = AppSpacing.screenGutter,
                end = AppSpacing.screenGutter,
                top = 4.dp,
                bottom = 10.dp
            )
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.isLoading -> AppLoadingIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )

                state.error != null -> AppErrorView(
                    error = state.error,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center)
                )

                state.isEmpty -> AppEmptyState(
                    icon = if (state.onCertifications) R.drawable.ic_badge else R.drawable.ic_book,
                    title = if (state.onCertifications) {
                        appString(R.string.credentials_empty_certs)
                    } else {
                        appString(R.string.credentials_empty_courses)
                    },
                    body = appString(R.string.credentials_empty_body)
                )

                else -> CredentialList(
                    state = state,
                    onAdd = onAdd,
                    onDeleteCertification = onDeleteCertification,
                    onDeleteCourse = onDeleteCourse
                )
            }
        }
    }
}

@Composable
private fun CredentialList(
    state: CredentialsUiState,
    onAdd: (CredentialTab) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.screenGutter)
    ) {
        state.actionError?.let { error ->
            Text(
                text = appString(error.messageRes()),
                style = MaterialTheme.typography.bodySmall,
                color = palette.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.card, shape = shape)
                .border(width = 1.dp, color = palette.line, shape = shape)
                .padding(horizontal = 13.dp, vertical = 4.dp)
        ) {
            if (state.onCertifications) {
                state.certifications.forEach { certification ->
                    CredentialRow(
                        title = certification.title,
                        subtitle = subtitleOf(certification.issuer, certification.year),
                        onDelete = { onDeleteCertification(certification.id) }
                    )
                }
            } else {
                state.courses.forEach { course ->
                    CredentialRow(
                        title = course.title,
                        subtitle = subtitleOf(course.provider, course.year),
                        onDelete = { onDeleteCourse(course.id) }
                    )
                }
            }
        }

        AppButton(
            text = if (state.onCertifications) {
                appString(R.string.credentials_add_cert)
            } else {
                appString(R.string.credentials_add_course)
            },
            onClick = { onAdd(state.tab) },
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.Small,
            enabled = !state.isSaving,
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
        )
    }
}

/** سطر واحد: العنوان، وتحته الجهة والسنة لو موجودين، وحذف على الشمال. */
@Composable
private fun CredentialRow(
    title: String,
    subtitle: String,
    onDelete: () -> Unit
) {
    val palette = LocalAppPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = palette.ink
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkTertiary
                )
            }
        }

        AppButton(
            text = appString(R.string.credentials_delete),
            onClick = onDelete,
            variant = AppButtonVariant.Secondary,
            size = AppButtonSize.Small
        )
    }
}

/** "Google · 2025" أو واحد منهم بس، أو فاضي لو مفيش حاجة. */
private fun subtitleOf(name: String, year: Int?): String {
    val parts = listOfNotNull(name.takeIf { it.isNotBlank() }, year?.toString())
    return parts.joinToString(" · ")
}

/**
 * حوار الإضافة: عنوان (إلزامي)، جهة، وسنة اختيارية.
 *
 * التحقق الرقمي للسنة هنا، والتحقق من العنوان في الـ ViewModel عشان يبقى
 * نفس القاعدة في الاتنين.
 */
@Composable
private fun CredentialFormDialog(
    title: String,
    firstLabel: String,
    secondLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val palette = LocalAppPalette.current
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(14.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.ink
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AppTextField(
                    value = first,
                    onValueChange = {
                        first = it
                        showError = false
                    },
                    label = firstLabel,
                    isError = showError
                )
                AppTextField(
                    value = second,
                    onValueChange = { second = it },
                    label = secondLabel
                )
                AppTextField(
                    value = year,
                    onValueChange = { year = it.filter { char -> char.isDigit() }.take(4) },
                    label = appString(R.string.credentials_year)
                )
            }
        },
        confirmButton = {
            AppButton(
                text = appString(R.string.pf_dialog_save),
                onClick = {
                    if (first.isBlank()) {
                        showError = true
                    } else {
                        onConfirm(listOf(first, second, year))
                    }
                }
            )
        },
        dismissButton = {
            AppButton(
                text = appString(R.string.pf_dialog_cancel),
                onClick = onDismiss,
                variant = AppButtonVariant.Secondary
            )
        }
    )
}
'''

DEPS = '''package com.example.alumni_connect_ai_redesign.feature.credentials.di

import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/** اعتماديات حزمة الشهادات والدورات (تبويبان من الإطار ٣٣). */
data class CredentialsFeatureDependencies(
    val credentialsRepository: CredentialsRepository
)
'''

NAV = '''package com.example.alumni_connect_ai_redesign.feature.credentials.navigation

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.alumni_connect_ai_redesign.core.navigation.AppRoutes
import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsScreenRoute
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModel
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModelFactory

/** مسار الشهادات والدورات — بيتفتح من صف في الملف الشخصي. */
fun NavGraphBuilder.credentialsDestination(
    navController: NavController,
    dependencies: CredentialsFeatureDependencies
) {
    composable(AppRoutes.PROFILE_CREDENTIALS) {
        val factory = remember(dependencies) {
            CredentialsViewModelFactory(credentialsRepository = dependencies.credentialsRepository)
        }
        val viewModel: CredentialsViewModel = viewModel(factory = factory)

        CredentialsScreenRoute(
            viewModel = viewModel,
            onBack = { navController.navigateUp() }
        )
    }
}
'''

TEST_FAKE = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.repository.CredentialsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الشهادات والدورات المؤقتة: قراءة، إضافة، وحذف. */
class FakeCredentialsRepositoryTest {

    private val feature = "FakeCredentials"

    private fun repo(scenario: CredentialsScenario = CredentialsScenario.DEFAULT) =
        FakeCredentialsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun theSeedLoadsAndAddsAtTheTop() = runBlocking<Unit> {
        val repository = repo()
        val loaded = TerminalReport.expectSuccess(feature, repository.loadCertifications())
        TerminalReport.expectEquals(feature, 1, loaded.size)

        val added = TerminalReport.expectSuccess(
            feature,
            repository.addCertification("Power BI", "Microsoft", 2026)
        )
        TerminalReport.expectEquals(feature, 2, added.size)
        TerminalReport.expectEquals(feature, "Power BI", added[0].title)
        TerminalReport.expectEquals(feature, 2026, added[0].year)
        TerminalReport.step(feature, "certification added")
    }

    @Test
    fun deleteRemovesOnlyThatRow() = runBlocking<Unit> {
        val repository = repo()
        val before = TerminalReport.expectSuccess(feature, repository.loadCourses())
        val id = before.first().id

        val after = TerminalReport.expectSuccess(feature, repository.deleteCourse(id))
        TerminalReport.expectTrue(feature, after.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "course deleted")
    }

    @Test
    fun theEmptyScenarioHasNothing() = runBlocking<Unit> {
        val repository = repo(CredentialsScenario.EMPTY)
        TerminalReport.expectTrue(
            feature,
            TerminalReport.expectSuccess(feature, repository.loadCertifications()).isEmpty(),
            "empty scenario has no certifications"
        )
        TerminalReport.step(feature, "empty")
    }

    @Test
    fun theErrorScenarioFailsReadsAndWrites() = runBlocking<Unit> {
        val repository = repo(CredentialsScenario.ERROR)
        TerminalReport.expectTrue(
            feature,
            repository.loadCourses() is AppResult.Failure,
            "reads must fail"
        )
        TerminalReport.expectTrue(
            feature,
            repository.addCourse("X", "Y", null) is AppResult.Failure,
            "writes must fail"
        )
        TerminalReport.step(feature, "error")
    }
}
'''

TEST_REAL = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** الشهادات والدورات الحقيقية: القراءة، الإدراج، والحذف. */
class RealCredentialsRepositoryTest {

    private val feature = "RealCredentials"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val certId = "aaaaaaaa-1111-2222-3333-444444444444"

    private fun repo(transport: ScriptedTransport) = RealCredentialsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    private val certRows = """[{"id":"$certId","title":"Google Data Analytics",
        "issuer":"Google","issue_date":"2025-04-01"}]"""

    @Test
    fun certificationsComeBackWithTheirYear() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, certRows)
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadCertifications())

        TerminalReport.expectEquals(feature, 1, list.size)
        TerminalReport.expectEquals(feature, "Google Data Analytics", list[0].title)
        TerminalReport.expectEquals(feature, "Google", list[0].issuer)
        TerminalReport.expectEquals(feature, 2025, list[0].year)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/certifications?"),
            "unexpected URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "certifications read")
    }

    @Test
    fun addingACertificationPostsTheFirstOfJanuary() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(201, "")
            .respond(200, certRows)

        TerminalReport.expectSuccess(
            feature,
            repo(transport).addCertification("Power BI", "Microsoft", 2026)
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/certifications", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\\"graduate_id\\":\\"$uid\\",\\"title\\":\\"Power BI\\",\\"issuer\\":\\"Microsoft\\"," +
                "\\"issue_date\\":\\"2026-01-01\\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "certification inserted")
    }

    @Test
    fun aBlankTitleNeverReachesTheNetwork() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("CREDENTIAL_TITLE_REQUIRED"),
            failureOf(repo(ScriptedTransport()).addCertification("   ", "Google", null))
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun deletingACertificationFiltersByItsId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(204, "")
            .respond(200, "[]")

        val after = TerminalReport.expectSuccess(feature, repo(transport).deleteCertification(certId))
        TerminalReport.expectTrue(feature, after.isEmpty(), "the list must come back empty")
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("rest/v1/certifications?id=eq.$certId"),
            "unexpected delete URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "certification deleted")
    }

    @Test
    fun aCourseKeepsItsProviderAndYear() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, """[{"id":"$certId",
            "title":"Python","provider":"Coursera","completion_date":"2024-02-01",
            "duration":"6 weeks"}]""")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadCourses())

        TerminalReport.expectEquals(feature, "Coursera", list[0].provider)
        TerminalReport.expectEquals(feature, 2024, list[0].year)
        TerminalReport.expectEquals(feature, "6 weeks", list[0].duration)
        TerminalReport.step(feature, "courses read")
    }
}
'''

TEST_VM = '''package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CredentialsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialDialog
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialTab
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModel
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الشهادات والدورات: التحميل، التبويبات، الإضافة، والحذف. */
class CredentialsViewModelTest {

    private val feature = "CredentialsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(scenario: CredentialsScenario = CredentialsScenario.DEFAULT) =
        CredentialsViewModel(
            FakeCredentialsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)
        )

    @Test
    fun initLoadsBothLists() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.expectEquals(feature, 1, vm.state.value.certifications.size)
        TerminalReport.expectEquals(feature, 1, vm.state.value.courses.size)
        TerminalReport.step(feature, "init -> load both")
    }

    @Test
    fun switchingTabsChangesWhatTheListShows() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectTab(CredentialTab.COURSES)
        TerminalReport.expectTrue(feature, !vm.state.value.onCertifications, "the course tab is selected")
        TerminalReport.expectTrue(feature, !vm.state.value.isEmpty, "the course tab has a row")
        TerminalReport.step(feature, "switch tab")
    }

    @Test
    fun addingACertificationPutsItFirst() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.certifications.size

        vm.openDialog(CredentialDialog.CERTIFICATION)
        TerminalReport.expectEquals(feature, CredentialDialog.CERTIFICATION, vm.state.value.dialog)

        vm.confirmCertification(listOf("Power BI", "Microsoft", "2026"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, CredentialDialog.NONE, vm.state.value.dialog)
        TerminalReport.expectEquals(feature, before + 1, vm.state.value.certifications.size)
        TerminalReport.expectEquals(feature, "Power BI", vm.state.value.certifications[0].title)
        TerminalReport.step(feature, "add certification")
    }

    @Test
    fun aBlankTitleIsRejectedBeforeAnyCall() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.certifications.size

        vm.confirmCertification(listOf("  ", "Microsoft", ""))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before, vm.state.value.certifications.size)
        TerminalReport.expectTrue(feature, vm.state.value.actionError != null, "the blank title must be reported")
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun deletingACourseDropsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val id = vm.state.value.courses.first().id

        vm.deleteCourse(id)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.courses.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "delete course")
    }

    @Test
    fun theErrorScenarioSurfacesTheFailure() = runTest(dispatcher) {
        val vm = viewModel(CredentialsScenario.ERROR)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.error != null, "the load failure must be in state")
        TerminalReport.step(feature, "error")
    }
}
'''

NEW_FILES = [
    (MAIN + "/domain/model/CredentialModels.kt", MODELS),
    (MAIN + "/domain/repository/CredentialsRepository.kt", REPO),
    (MAIN + "/data/mapper/CredentialRowMapper.kt", ROW_MAPPER),
    (MAIN + "/data/repository/RealCredentialsRepository.kt", REAL_REPO),
    (MAIN + "/data/repository/FakeCredentialsRepository.kt", FAKE_REPO),
    (MAIN + "/feature/credentials/presentation/CredentialsViewModel.kt", VIEW_MODEL),
    (MAIN + "/feature/credentials/presentation/CredentialsViewModelFactory.kt", VIEW_MODEL_FACTORY),
    (MAIN + "/feature/credentials/presentation/CredentialsScreen.kt", SCREEN),
    (MAIN + "/feature/credentials/di/CredentialsFeatureDependencies.kt", DEPS),
    (MAIN + "/feature/credentials/navigation/CredentialsNavigation.kt", NAV),
    (TEST + "/repository/FakeCredentialsRepositoryTest.kt", TEST_FAKE),
    (TEST + "/repository/RealCredentialsRepositoryTest.kt", TEST_REAL),
    (TEST + "/viewmodel/CredentialsViewModelTest.kt", TEST_VM),
]

# ------------------------------------------------------------------ patches

ROUTES_OLD = '''    /** المسار الوظيفي (الإطار ٣٢). */
    const val PROFILE_CAREER = "profile/career"'''

ROUTES_NEW = '''    /** المسار الوظيفي (الإطار ٣٢). */
    const val PROFILE_CAREER = "profile/career"

    /**
     * الشهادات والدورات — تبويبان من الإطار ٣٣.
     * الصف اللي بيفتح المسار ده مش في التصميم (٢٨) واتضاف بنفس عناصر الصفوف.
     */
    const val PROFILE_CREDENTIALS = "profile/credentials"'''

ROUTES_LIST_OLD = '''        PROFILE_CAREER,
        PROFILE_ACADEMIC,'''

ROUTES_LIST_NEW = '''        PROFILE_CAREER,
        PROFILE_CREDENTIALS,
        PROFILE_ACADEMIC,'''

NAVHOST_IMPORT_OLD = '''import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileDestination'''

NAVHOST_IMPORT_NEW = '''import com.example.alumni_connect_ai_redesign.feature.credentials.navigation.credentialsDestination
import com.example.alumni_connect_ai_redesign.feature.profile.navigation.profileDestination'''

NAVHOST_DEPS_OLD = '''        profileCareerDestination(
            navController = navController,
            dependencies = profileDependencies
        )'''

NAVHOST_DEPS_NEW = '''        profileCareerDestination(
            navController = navController,
            dependencies = profileDependencies
        )

        credentialsDestination(
            navController = navController,
            dependencies = credentialsDependencies
        )'''

PROFILE_NAV_OLD = '''            onOpenAcademic = { navController.navigate(AppRoutes.PROFILE_ACADEMIC) },'''

PROFILE_NAV_NEW = '''            onOpenAcademic = { navController.navigate(AppRoutes.PROFILE_ACADEMIC) },
            onOpenCredentials = { navController.navigate(AppRoutes.PROFILE_CREDENTIALS) },'''

PROFILE_ROUTE_OLD = '''fun ProfileScreenRoute(
    viewModel: ProfileViewModel,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenAcademic: () -> Unit,'''

PROFILE_ROUTE_NEW = '''fun ProfileScreenRoute(
    viewModel: ProfileViewModel,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenCredentials: () -> Unit,'''

PROFILE_ROUTE_CALL_OLD = '''        onOpenCv = onOpenCv,
        onOpenSettings = onOpenSettings,
        onOpenAcademic = onOpenAcademic,'''

PROFILE_ROUTE_CALL_NEW = '''        onOpenCv = onOpenCv,
        onOpenSettings = onOpenSettings,
        onOpenAcademic = onOpenAcademic,
        onOpenCredentials = onOpenCredentials,'''

PROFILE_SIG_OLD = '''fun ProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAcademic: () -> Unit,'''

PROFILE_SIG_NEW = '''fun ProfileScreen(
    state: ProfileUiState,
    onRetry: () -> Unit,
    onOpenProfessional: () -> Unit,
    onOpenSkills: () -> Unit,
    onOpenCareer: () -> Unit,
    onOpenCv: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAcademic: () -> Unit,
    onOpenCredentials: () -> Unit,'''

PROFILE_ROW_OLD = '''            AppListRow(
                title = appString(R.string.profile_row_career),
                subtitle = appString(R.string.profile_row_career_sub),
                leading = { ProfileTile(icon = R.drawable.ic_brief) },
                trailing = { ProfileChevron() },
                onClick = onOpenCareer
            )'''

PROFILE_ROW_NEW = '''            AppListRow(
                title = appString(R.string.profile_row_career),
                subtitle = appString(R.string.profile_row_career_sub),
                leading = { ProfileTile(icon = R.drawable.ic_brief) },
                trailing = { ProfileChevron() },
                onClick = onOpenCareer
            )

            // الإطار ٢٨ مش فيه صف للشهادات والدورات (تبويبان من ٣٣). الصف مضاف
            // بنفس عناصر التصميم (tile + سهم) عشان الشاشة يبقى ليها مدخل.
            AppListRow(
                title = appString(R.string.profile_row_credentials),
                subtitle = appString(R.string.profile_row_credentials_sub),
                leading = { ProfileTile(icon = R.drawable.ic_badge) },
                trailing = { ProfileChevron() },
                onClick = onOpenCredentials
            )'''

CONTAINER_API_OLD = '''    val academicRepository: AcademicRepository'''

CONTAINER_API_NEW = '''    val academicRepository: AcademicRepository

    /** الشهادات والدورات — تبويبان من الإطار ٣٣. */
    val credentialsRepository: CredentialsRepository'''

CONTAINER_IMPL_OLD = '''    /**
     * الإعدادات (٣٦) — مفاتيح الخصوصية الافتراضية زي الإطار.'''

CONTAINER_IMPL_NEW = '''    /**
     * الشهادات والدورات — شهادة ودورة زي التصميم.
     * للحالة الفاضية بدّل `scenario` لـ `CredentialsScenario.EMPTY`،
     * أو `CredentialsScenario.ERROR` لحالة الخطأ.
     */
    override val credentialsRepository: CredentialsRepository by lazy {
        if (supabase == null) {
            FakeCredentialsRepository(dispatchers = dispatchers)
        } else {
            RealCredentialsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * الإعدادات (٣٦) — مفاتيح الخصوصية الافتراضية زي الإطار.'''

STRINGS_EN_OLD = '    <string name="profile_row_career_sub">Current and previous roles</string>'
STRINGS_EN_NEW = ('    <string name="profile_row_career_sub">Current and previous roles</string>\n'
                  '    <string name="profile_row_credentials">Certificates and courses</string>\n'
                  '    <string name="profile_row_credentials_sub">Added by you</string>\n'
                  '    <string name="credentials_title">Certificates and courses</string>\n'
                  '    <string name="credentials_tab_certs">Certificates</string>\n'
                  '    <string name="credentials_tab_courses">Courses</string>\n'
                  '    <string name="credentials_add_cert">Add a certificate</string>\n'
                  '    <string name="credentials_add_course">Add a course</string>\n'
                  '    <string name="credentials_cert_title">Certificate title</string>\n'
                  '    <string name="credentials_issuer">Issuer</string>\n'
                  '    <string name="credentials_course_title">Course title</string>\n'
                  '    <string name="credentials_provider">Provider</string>\n'
                  '    <string name="credentials_year">Year (optional)</string>\n'
                  '    <string name="credentials_delete">Delete</string>\n'
                  '    <string name="credentials_empty_certs">No certificates yet.</string>\n'
                  '    <string name="credentials_empty_courses">No courses yet.</string>\n'
                  '    <string name="credentials_empty_body">Anything you add here is saved to your profile.</string>')

STRINGS_AR_OLD = '    <string name="profile_row_career_sub">الوظائف الحالية والسابقة</string>'
STRINGS_AR_NEW = ('    <string name="profile_row_career_sub">الوظائف الحالية والسابقة</string>\n'
                  '    <string name="profile_row_credentials">الشهادات والدورات</string>\n'
                  '    <string name="profile_row_credentials_sub">اللي ضفته بنفسك</string>\n'
                  '    <string name="credentials_title">الشهادات والدورات</string>\n'
                  '    <string name="credentials_tab_certs">الشهادات</string>\n'
                  '    <string name="credentials_tab_courses">الدورات</string>\n'
                  '    <string name="credentials_add_cert">إضافة شهادة</string>\n'
                  '    <string name="credentials_add_course">إضافة دورة</string>\n'
                  '    <string name="credentials_cert_title">اسم الشهادة</string>\n'
                  '    <string name="credentials_issuer">الجهة المانحة</string>\n'
                  '    <string name="credentials_course_title">اسم الدورة</string>\n'
                  '    <string name="credentials_provider">الجهة المقدّمة</string>\n'
                  '    <string name="credentials_year">السنة (اختياري)</string>\n'
                  '    <string name="credentials_delete">حذف</string>\n'
                  '    <string name="credentials_empty_certs">مفيش شهادات لسه.</string>\n'
                  '    <string name="credentials_empty_courses">مفيش دورات لسه.</string>\n'
                  '    <string name="credentials_empty_body">أي حاجة تضيفها هنا بتتحفظ في ملفك.</string>')

NAVHOST_PARAM_OLD = '''    academicDependencies: AcademicFeatureDependencies,'''

NAVHOST_PARAM_NEW = '''    academicDependencies: AcademicFeatureDependencies,
    credentialsDependencies: CredentialsFeatureDependencies,'''

APP_IMPORT_OLD = '''import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies'''

APP_IMPORT_NEW = '''import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies
import com.example.alumni_connect_ai_redesign.feature.settings.di.SettingsFeatureDependencies'''

APP_DEPS_OLD = '''    val notificationsDependencies = remember(container) {'''

APP_DEPS_NEW = '''    val credentialsDependencies = remember(container) {
        CredentialsFeatureDependencies(credentialsRepository = container.credentialsRepository)
    }

    val notificationsDependencies = remember(container) {'''

APP_CALL_OLD = '''                academicDependencies = academicDependencies,'''

APP_CALL_NEW = '''                academicDependencies = academicDependencies,
                credentialsDependencies = credentialsDependencies,'''

EDITS = [
    (MAIN + "/core/navigation/AppRoutes.kt", ROUTES_OLD, ROUTES_NEW, "PROFILE_CREDENTIALS"),
    (MAIN + "/core/navigation/AppRoutes.kt", ROUTES_LIST_OLD, ROUTES_LIST_NEW, "PROFILE_CREDENTIALS"),
    (MAIN + "/core/navigation/AppNavHost.kt", NAVHOST_IMPORT_OLD, NAVHOST_IMPORT_NEW,
     "credentialsDestination"),
    (MAIN + "/core/navigation/AppNavHost.kt", NAVHOST_PARAM_OLD, NAVHOST_PARAM_NEW,
     "credentialsDependencies"),
    (MAIN + "/AlumniConnectApp.kt", APP_IMPORT_OLD, APP_IMPORT_NEW,
     "CredentialsFeatureDependencies"),
    (MAIN + "/AlumniConnectApp.kt", APP_DEPS_OLD, APP_DEPS_NEW,
     "credentialsDependencies"),
    (MAIN + "/AlumniConnectApp.kt", APP_CALL_OLD, APP_CALL_NEW,
     "credentialsDependencies = credentialsDependencies"),
    (MAIN + "/core/navigation/AppNavHost.kt", NAVHOST_DEPS_OLD, NAVHOST_DEPS_NEW,
     "credentialsDependencies"),
    (MAIN + "/feature/profile/navigation/ProfileNavigation.kt", PROFILE_NAV_OLD, PROFILE_NAV_NEW,
     "onOpenCredentials"),
    (MAIN + "/feature/profile/presentation/ProfileScreen.kt", PROFILE_ROUTE_OLD, PROFILE_ROUTE_NEW,
     "onOpenCredentials"),
    (MAIN + "/feature/profile/presentation/ProfileScreen.kt", PROFILE_ROUTE_CALL_OLD,
     PROFILE_ROUTE_CALL_NEW, "onOpenCredentials = onOpenCredentials"),
    (MAIN + "/feature/profile/presentation/ProfileScreen.kt", PROFILE_SIG_OLD, PROFILE_SIG_NEW,
     "onOpenCredentials"),
    (MAIN + "/feature/profile/presentation/ProfileScreen.kt", PROFILE_ROW_OLD, PROFILE_ROW_NEW,
     "profile_row_credentials"),
    (MAIN + "/core/di/AppContainer.kt", CONTAINER_API_OLD, CONTAINER_API_NEW,
     "credentialsRepository"),
    (MAIN + "/core/di/AppContainer.kt", CONTAINER_IMPL_OLD, CONTAINER_IMPL_NEW,
     "override val credentialsRepository"),
    ("app/src/main/res/values/strings.xml", STRINGS_EN_OLD, STRINGS_EN_NEW, "credentials_title"),
    ("app/src/main/res/values-ar/strings.xml", STRINGS_AR_OLD, STRINGS_AR_NEW, "credentials_title"),
]

IMPORTS = [
    (MAIN + "/core/navigation/AppNavHost.kt",
     "import com.example.alumni_connect_ai_redesign.feature.credentials.di.CredentialsFeatureDependencies"),
    (MAIN + "/core/di/AppContainer.kt",
     "import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository"),
    (MAIN + "/core/di/AppContainer.kt",
     "import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository"),
    (MAIN + "/core/di/AppContainer.kt",
     "import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository"),
]

README_NEW = '''
الجولة ٣٩ — الشهادات والدورات
==============================
- صف جديد في شاشة الملف "الشهادات والدورات" بيفتح شاشة بتبويبين (تبويبان من
  الإطار ٣٣). الصف مش في تصميم ٢٨ ومضاف بنفس عناصر الصفوف التانية.
- الشهادات: `certifications` — إضافة (عنوان، جهة، سنة اختيارية) وحذف.
- الدورات: `courses` — إضافة وحذف، والسيرفر بيختم الصف `SELF_REPORTED`.
- التاريخ بيتحفظ أول يناير من السنة، والشاشة بتعرض السنة بس.
- المشاريع والإنجازات (باقي تبويبات ٣٣) لسه.
'''


def ensure_import(text, line):
    if line in text:
        return text
    lines = text.split("\n")
    last = -1
    for i, current in enumerate(lines):
        if current.strip().startswith("import "):
            last = i
    if last < 0:
        return text
    lines.insert(last + 1, line)
    return "\n".join(lines)


def main():
    root = os.getcwd()
    if not os.path.exists(os.path.join(root, "app", "src", "main", "AndroidManifest.xml")):
        print("! شكلك مش في جذر المشروع. شغّل السكربت من نفس مكان gradlew.")
        return 1

    changed = False
    for path, content in NEW_FILES:
        full = os.path.join(root, path)
        if os.path.exists(full):
            with open(full, encoding="utf-8") as fh:
                if fh.read() == content:
                    print("= " + path + ": موجود بنفس المحتوى")
                    continue
            print("= " + path + ": موجود بمحتوى مختلف — سيبه زي ما هو")
            continue
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(content)
        changed = True
        print("+ " + path)

    texts = {}
    failed = False
    for path, old, new, marker in EDITS:
        full = os.path.join(root, path)
        if not os.path.exists(full):
            print("!! مش لاقي " + path)
            failed = True
            continue
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        text = texts[full]
        if new in text:
            print("= " + path + ": متطبّق خلاص")
            continue
        if old not in text:
            print("!! " + path + ": مش لاقي البلوك المتوقع (" + marker + ")")
            failed = True
            continue
        texts[full] = text.replace(old, new, 1)
        changed = True
        print("+ " + path)

    if failed:
        print("!! التعديلات فيها مشكلة — الملفات الجديدة اتكتبت، والتعديلات لا.")
        return 1

    for path, line in IMPORTS:
        full = os.path.join(root, path)
        if full not in texts:
            with open(full, encoding="utf-8") as fh:
                texts[full] = fh.read()
        before = texts[full]
        texts[full] = ensure_import(before, line)
        if texts[full] != before:
            changed = True
            print("+ " + path + ": استيراد " + line.rsplit(".", 1)[-1])

    for full, text in texts.items():
        with open(full, "w", encoding="utf-8") as fh:
            fh.write(text)

    readme = os.path.join(root, "README.txt")
    if not os.path.exists(readme):
        print("= مفيش README.txt — قسم الـ README اتخطى")
    else:
        with open(readme, encoding="utf-8") as fh:
            text = fh.read()
        if "الجولة ٣٩" in text:
            print("= README: متطبّق خلاص")
        else:
            with open(readme, "w", encoding="utf-8") as fh:
                fh.write(text.rstrip("\n") + "\n" + README_NEW)
            changed = True
            print("+ README")

    if not changed:
        print("= مفيش أي تغيير — كل حاجة متطبّقة خلاص")
    print("تم.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
