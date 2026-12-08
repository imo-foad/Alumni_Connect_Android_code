#!/usr/bin/env python3
"""round42 — tab for projects (frame 33) inside the achievements screen.

Applies on top of 39c and 41. Tabs become: projects, certificates, courses.
Projects get list + add + delete, with their own interface, real repository
and fake. There is no achievements tab to build: frame 33's three tabs are
projects, certificates and courses, and the backend has no achievements
table. Idempotent: a second run changes nothing.
"""
import os
import re
import sys

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"
RES = "app/src/main/res"


def find_root():
    for start in (os.getcwd(), os.path.dirname(os.path.abspath(__file__))):
        node = os.path.abspath(start)
        while True:
            if os.path.isdir(os.path.join(node, "app")):
                return node
            parent = os.path.dirname(node)
            if parent == node:
                break
            node = parent
    return None


ROOT = find_root()

NEW_FILES = {}

NEW_FILES[MAIN + "/domain/model/Project.kt"] = '''package com.example.alumni_connect_ai_redesign.domain.model

/** مشروع في تبويب "المشاريع" (الإطار ٣٣). */
data class Project(
    val id: String,
    val title: String,
    val description: String,
    val referenceUrl: String
)
'''

NEW_FILES[MAIN + "/domain/repository/ProjectsRepository.kt"] = '''package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Project

/**
 * عقد المشاريع (تبويب المشاريع من الإطار ٣٣).
 *
 * زي الشهادات: كل أمر كتابة بيرجّع القائمة كاملة بعد التغيير.
 */
interface ProjectsRepository {

    suspend fun loadProjects(): AppResult<List<Project>>

    suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>>

    suspend fun deleteProject(id: String): AppResult<List<Project>>
}
'''

NEW_FILES[MAIN + "/data/mapper/ProjectRowMapper.kt"] = '''package com.example.alumni_connect_ai_redesign.data.mapper

import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.domain.model.Project

/**
 * صفوف `projects`: العنوان إلزامي في الجدول، والوصف والرابط ممكن يكونوا
 * فاضيين. الصف اللي مالوش عنوان بيتخطى لأنه مش صالح للعرض.
 */
object ProjectRowMapper {

    const val PROJECT_SELECT = "id,title,description,reference_url"

    fun project(row: Map<String, Any?>): Project? {
        val id = AppRows.text(row, "id") ?: return null
        val title = AppRows.text(row, "title") ?: return null
        return Project(
            id = id,
            title = title,
            description = AppRows.text(row, "description") ?: "",
            referenceUrl = AppRows.text(row, "reference_url") ?: ""
        )
    }
}
'''

NEW_FILES[MAIN + "/data/repository/RealProjectsRepository.kt"] = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProjectRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/**
 * المشاريع من Supabase المحلي.
 *
 * - `projects`: الجدول فيه `title` و`description` و`reference_url`، وسياسة
 *   `projects_all` بتسمح بالإدراج والتعديل والحذف لصفوف المستخدم.
 * - الجدول مالوش سنة ولا نوع، فالشاشة بتعرض الوصف أو الرابط تحت العنوان.
 */
class RealProjectsRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : ProjectsRepository {

    override suspend fun loadProjects(): AppResult<List<Project>> = projects()

    override suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        if (title.isBlank()) return AppResult.Failure(AppError.Validation(TITLE_REQUIRED_CODE))
        gateway.insert(
            "rest/v1/projects",
            linkedMapOf(
                "graduate_id" to uid,
                "title" to title.trim(),
                "description" to description.trim().takeIf { it.isNotEmpty() },
                "reference_url" to referenceUrl.trim().takeIf { it.isNotEmpty() }
            )
        ).getOrReturn { return it }
        return projects()
    }

    override suspend fun deleteProject(id: String): AppResult<List<Project>> {
        gateway.remove("rest/v1/projects", mapOf("id" to "eq.$id"))
            .getOrReturn { return it }
        return projects()
    }

    private suspend fun projects(): AppResult<List<Project>> {
        val rows = gateway.rows(
            "rest/v1/projects",
            mapOf("select" to ProjectRowMapper.PROJECT_SELECT, "order" to "created_at.desc")
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { ProjectRowMapper.project(it) })
    }

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private companion object {
        const val TITLE_REQUIRED_CODE = "PROJECT_TITLE_REQUIRED"
    }
}
'''

NEW_FILES[MAIN + "/data/repository/FakeProjectsRepository.kt"] = '''package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure
import com.example.alumni_connect_ai_redesign.data.remote.apiCall
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository
import kotlinx.coroutines.delay

/**
 * حالات المستودع:
 * - [DEFAULT]: مشروعين زي ما التصميم بيعرضهم.
 * - [EMPTY]: مفيش مشاريع، عشان تتجرب الحالة الفاضية.
 * - [ERROR]: فشل شبكة.
 */
enum class ProjectScenario { DEFAULT, EMPTY, ERROR }

/** تنفيذ مؤقت للمشاريع — نفس عقد السيرفر، والقايمة في الذاكرة. */
class FakeProjectsRepository(
    private val dispatchers: AppDispatchers,
    private val latencyMillis: Long = 350L,
    private val scenario: ProjectScenario = ProjectScenario.DEFAULT
) : ProjectsRepository {

    private var projects: List<Project> = when (scenario) {
        ProjectScenario.EMPTY -> emptyList()
        else -> listOf(
            Project(
                id = "project-1",
                title = "لوحة مبيعات Power BI",
                description = "مشروع تخرج",
                referenceUrl = ""
            ),
            Project(
                id = "project-2",
                title = "تحليل بيانات التسويق",
                description = "مشروع شخصي",
                referenceUrl = ""
            )
        )
    }

    private var counter = 0

    override suspend fun loadProjects(): AppResult<List<Project>> = read { projects }

    override suspend fun addProject(
        title: String,
        description: String,
        referenceUrl: String
    ): AppResult<List<Project>> = write {
        if (title.isBlank()) throw TransportFailure(TransportError.Validation("blank_title"))
        counter += 1
        projects = listOf(
            Project(
                id = "project-new-" + counter,
                title = title.trim(),
                description = description.trim(),
                referenceUrl = referenceUrl.trim()
            )
        ) + projects
        projects
    }

    override suspend fun deleteProject(id: String): AppResult<List<Project>> = write {
        projects = projects.filterNot { it.id == id }
        projects
    }

    private suspend fun <T> read(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario == ProjectScenario.ERROR) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }

    private suspend fun <T> write(block: () -> T): AppResult<T> = apiCall(dispatchers) {
        delay(latencyMillis)
        if (scenario != ProjectScenario.DEFAULT) {
            throw TransportFailure(TransportError.NoConnection)
        }
        block()
    }
}
'''

NEW_FILES[TEST + "/repository/FakeProjectsRepositoryTest.kt"] = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProjectScenario
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المشاريع المؤقتة: قراءة، إضافة، وحذف. */
class FakeProjectsRepositoryTest {

    private val feature = "FakeProjects"

    private fun repo(scenario: ProjectScenario = ProjectScenario.DEFAULT) =
        FakeProjectsRepository(TestDispatchers, latencyMillis = 0L, scenario = scenario)

    @Test
    fun theSeedLoadsAndAddsAtTheTop() = runBlocking<Unit> {
        val repository = repo()
        val loaded = TerminalReport.expectSuccess(feature, repository.loadProjects())
        TerminalReport.expectEquals(feature, 2, loaded.size)

        val added = TerminalReport.expectSuccess(
            feature,
            repository.addProject("تطبيق مواعيد", "مشروع جانبي", "")
        )
        TerminalReport.expectEquals(feature, 3, added.size)
        TerminalReport.expectEquals(feature, "تطبيق مواعيد", added[0].title)
        TerminalReport.step(feature, "project added")
    }

    @Test
    fun deleteRemovesOnlyThatRow() = runBlocking<Unit> {
        val repository = repo()
        val before = TerminalReport.expectSuccess(feature, repository.loadProjects())
        val id = before.first().id

        val after = TerminalReport.expectSuccess(feature, repository.deleteProject(id))
        TerminalReport.expectTrue(feature, after.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "project deleted")
    }

    @Test
    fun aBlankTitleFails() = runBlocking<Unit> {
        TerminalReport.expectTrue(
            feature,
            repo().addProject("  ", "", "") is AppResult.Failure,
            "a blank title must fail"
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun theEmptyScenarioHasNothing() = runBlocking<Unit> {
        val repository = repo(ProjectScenario.EMPTY)
        TerminalReport.expectTrue(
            feature,
            TerminalReport.expectSuccess(feature, repository.loadProjects()).isEmpty(),
            "empty scenario has no projects"
        )
        TerminalReport.step(feature, "empty")
    }

    @Test
    fun theErrorScenarioFailsReadsAndWrites() = runBlocking<Unit> {
        val repository = repo(ProjectScenario.ERROR)
        TerminalReport.expectTrue(feature, repository.loadProjects() is AppResult.Failure, "reads must fail")
        TerminalReport.expectTrue(feature, repository.addProject("X", "Y", "") is AppResult.Failure, "writes must fail")
        TerminalReport.step(feature, "error")
    }
}
'''

NEW_FILES[TEST + "/repository/RealProjectsRepositoryTest.kt"] = '''package com.example.alumni_connect_ai_redesign.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.network.ApiClient
import com.example.alumni_connect_ai_redesign.core.network.SupabaseConfig
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.data.repository.RealProjectsRepository
import com.example.alumni_connect_ai_redesign.testkit.ScriptedTransport
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** المشاريع الحقيقية: القراءة، الإدراج، والحذف. */
class RealProjectsRepositoryTest {

    private val feature = "RealProjects"
    private val config = SupabaseConfig.fromBuildValues("http://10.0.2.2:54321", "anon-key")!!
    private val base = "http://10.0.2.2:54321/"
    private val uid = "11111111-2222-3333-4444-555555555555"
    private val projectId = "bbbbbbbb-1111-2222-3333-444444444444"

    private val projectRows = """[{"id":"$projectId","title":"لوحة مبيعات Power BI",
        "description":"مشروع تخرج","reference_url":null}]"""

    private fun repo(transport: ScriptedTransport) = RealProjectsRepository(
        gateway = BackendGateway(ApiClient(config, transport) { "tok" }, TestDispatchers),
        currentUserId = { uid }
    )

    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {
        is AppResult.Failure -> result.error
        is AppResult.Success -> throw AssertionError("expected Failure")
    }

    @Test
    fun projectsComeBackWithTheirDescription() = runBlocking<Unit> {
        val transport = ScriptedTransport().respond(200, projectRows)
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadProjects())

        TerminalReport.expectEquals(feature, 1, list.size)
        TerminalReport.expectEquals(feature, "لوحة مبيعات Power BI", list[0].title)
        TerminalReport.expectEquals(feature, "مشروع تخرج", list[0].description)
        TerminalReport.expectEquals(feature, "", list[0].referenceUrl)
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.startsWith(base + "rest/v1/projects?"),
            "unexpected URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "projects read")
    }

    @Test
    fun addingAProjectPostsTitleDescriptionAndLink() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(201, "")
            .respond(200, projectRows)

        TerminalReport.expectSuccess(
            feature,
            repo(transport).addProject("تطبيق مواعيد", "مشروع جانبي", "https://example.com/app")
        )
        TerminalReport.expectEquals(feature, base + "rest/v1/projects", transport.requests[0].url)
        TerminalReport.expectEquals(
            feature,
            "{\\"graduate_id\\":\\"$uid\\",\\"title\\":\\"تطبيق مواعيد\\"," +
                "\\"description\\":\\"مشروع جانبي\\",\\"reference_url\\":\\"https://example.com/app\\"}",
            transport.requests[0].body.orEmpty()
        )
        TerminalReport.step(feature, "project inserted")
    }

    @Test
    fun aBlankTitleNeverReachesTheNetwork() = runBlocking<Unit> {
        TerminalReport.expectEquals(
            feature,
            AppError.Validation("PROJECT_TITLE_REQUIRED"),
            failureOf(repo(ScriptedTransport()).addProject("   ", "x", ""))
        )
        TerminalReport.step(feature, "blank title")
    }

    @Test
    fun deletingAProjectFiltersByItsId() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(204, "")
            .respond(200, "[]")

        val after = TerminalReport.expectSuccess(feature, repo(transport).deleteProject(projectId))
        TerminalReport.expectTrue(feature, after.isEmpty(), "the list must come back empty")
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("rest/v1/projects?id=eq.$projectId"),
            "unexpected delete URL " + transport.requests[0].url
        )
        TerminalReport.step(feature, "project deleted")
    }
}
'''

VM = MAIN + "/feature/credentials/presentation/CredentialsViewModel.kt"
SCREEN = MAIN + "/feature/credentials/presentation/CredentialsScreen.kt"
FACTORY = MAIN + "/feature/credentials/presentation/CredentialsViewModelFactory.kt"
DEPS = MAIN + "/feature/credentials/di/CredentialsFeatureDependencies.kt"
NAV = MAIN + "/feature/credentials/navigation/CredentialsNavigation.kt"
CONTAINER = MAIN + "/core/di/AppContainer.kt"
APP = MAIN + "/AlumniConnectApp.kt"
VM_TEST = TEST + "/viewmodel/CredentialsViewModelTest.kt"

PATCHES = []

PATCHES.append((VM, '''import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository''',
'''import com.example.alumni_connect_ai_redesign.domain.model.Course
import com.example.alumni_connect_ai_redesign.domain.model.Project
import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository'''))

PATCHES.append((VM, 'enum class CredentialTab { CERTIFICATIONS, COURSES }',
                    'enum class CredentialTab { PROJECTS, CERTIFICATIONS, COURSES }'))

PATCHES.append((VM, 'enum class CredentialDialog { NONE, CERTIFICATION, COURSE }',
                    'enum class CredentialDialog { NONE, PROJECT, CERTIFICATION, COURSE }'))

PATCHES.append((VM, '''    val tab: CredentialTab = CredentialTab.CERTIFICATIONS,
    val certifications: List<Certification> = emptyList(),''',
'''    val tab: CredentialTab = CredentialTab.PROJECTS,
    val projects: List<Project> = emptyList(),
    val certifications: List<Certification> = emptyList(),'''))

PATCHES.append((VM, '''    val onCertifications: Boolean get() = tab == CredentialTab.CERTIFICATIONS

    val isEmpty: Boolean
        get() = if (onCertifications) certifications.isEmpty() else courses.isEmpty()''',
'''    val onProjects: Boolean get() = tab == CredentialTab.PROJECTS

    val onCertifications: Boolean get() = tab == CredentialTab.CERTIFICATIONS

    val onCourses: Boolean get() = tab == CredentialTab.COURSES

    val isEmpty: Boolean
        get() = when (tab) {
            CredentialTab.PROJECTS -> projects.isEmpty()
            CredentialTab.CERTIFICATIONS -> certifications.isEmpty()
            CredentialTab.COURSES -> courses.isEmpty()
        }'''))

PATCHES.append((VM, '''class CredentialsViewModel(
    private val credentialsRepository: CredentialsRepository
) : ViewModel() {''',
'''class CredentialsViewModel(
    private val credentialsRepository: CredentialsRepository,
    private val projectsRepository: ProjectsRepository
) : ViewModel() {'''))

PATCHES.append((VM, '''            mutableState.update {
                it.copy(
                    isLoading = false,
                    error = null,
                    certifications = certifications,
                    courses = courses
                )
            }''',
'''            val projects = when (val result = projectsRepository.loadProjects()) {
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
            }'''))

PATCHES.append((VM, '''    fun deleteCertification(id: String) = save(''',
'''    /** [values] = الاسم، الوصف، الرابط (اختياري). */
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

    fun deleteCertification(id: String) = save('''))

PATCHES.append((VM, '        const val TITLE_REQUIRED = "CREDENTIAL_TITLE_REQUIRED"',
'''        const val TITLE_REQUIRED = "CREDENTIAL_TITLE_REQUIRED"
        const val PROJECT_TITLE_REQUIRED = "PROJECT_TITLE_REQUIRED"'''))

PATCHES.append((SCREEN, 'import com.example.alumni_connect_ai_redesign.domain.model.Course',
'import com.example.alumni_connect_ai_redesign.domain.model.Course\nimport com.example.alumni_connect_ai_redesign.domain.model.Project'))

PATCHES.append((SCREEN, '''            items = listOf(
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
            ),''',
'''            items = listOf(
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_projects),
                    selected = state.onProjects,
                    onClick = { onSelectTab(CredentialTab.PROJECTS) }
                ),
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_certs),
                    selected = state.onCertifications,
                    onClick = { onSelectTab(CredentialTab.CERTIFICATIONS) }
                ),
                AppTabStripItem(
                    label = appString(R.string.credentials_tab_courses),
                    selected = state.onCourses,
                    onClick = { onSelectTab(CredentialTab.COURSES) }
                )
            ),'''))

PATCHES.append((SCREEN, '''                state.isEmpty -> AppEmptyState(
                    icon = if (state.onCertifications) R.drawable.ic_badge else R.drawable.ic_book,
                    title = if (state.onCertifications) {
                        appString(R.string.credentials_empty_certs)
                    } else {
                        appString(R.string.credentials_empty_courses)
                    },
                    body = appString(R.string.credentials_empty_body)
                )''',
'''                state.isEmpty -> AppEmptyState(
                    icon = when (state.tab) {
                        CredentialTab.PROJECTS -> R.drawable.ic_chart
                        CredentialTab.CERTIFICATIONS -> R.drawable.ic_badge
                        CredentialTab.COURSES -> R.drawable.ic_book
                    },
                    title = when (state.tab) {
                        CredentialTab.PROJECTS -> appString(R.string.credentials_empty_projects)
                        CredentialTab.CERTIFICATIONS -> appString(R.string.credentials_empty_certs)
                        CredentialTab.COURSES -> appString(R.string.credentials_empty_courses)
                    },
                    body = appString(R.string.credentials_empty_body)
                )'''))

PATCHES.append((SCREEN, '''                else -> CredentialList(
                    state = state,
                    onAdd = onAdd,
                    onDeleteCertification = onDeleteCertification,
                    onDeleteCourse = onDeleteCourse
                )''',
'''                else -> CredentialList(
                    state = state,
                    onAdd = onAdd,
                    onDeleteProject = onDeleteProject,
                    onDeleteCertification = onDeleteCertification,
                    onDeleteCourse = onDeleteCourse
                )'''))

PATCHES.append((SCREEN, '''private fun CredentialList(
    state: CredentialsUiState,
    onAdd: (CredentialTab) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {''',
'''private fun CredentialList(
    state: CredentialsUiState,
    onAdd: (CredentialTab) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {'''))

PATCHES.append((SCREEN, '''            if (state.onCertifications) {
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
            }''',
'''            when (state.tab) {
                CredentialTab.PROJECTS -> state.projects.forEach { project ->
                    CredentialRow(
                        title = project.title,
                        subtitle = projectSubtitle(project),
                        onDelete = { onDeleteProject(project.id) }
                    )
                }

                CredentialTab.CERTIFICATIONS -> state.certifications.forEach { certification ->
                    CredentialRow(
                        title = certification.title,
                        subtitle = subtitleOf(certification.issuer, certification.year),
                        onDelete = { onDeleteCertification(certification.id) }
                    )
                }

                CredentialTab.COURSES -> state.courses.forEach { course ->
                    CredentialRow(
                        title = course.title,
                        subtitle = subtitleOf(course.provider, course.year),
                        onDelete = { onDeleteCourse(course.id) }
                    )
                }
            }'''))

PATCHES.append((SCREEN, '''            text = if (state.onCertifications) {
                appString(R.string.credentials_add_cert)
            } else {
                appString(R.string.credentials_add_course)
            },''',
'''            text = when (state.tab) {
                CredentialTab.PROJECTS -> appString(R.string.credentials_add_project)
                CredentialTab.CERTIFICATIONS -> appString(R.string.credentials_add_cert)
                CredentialTab.COURSES -> appString(R.string.credentials_add_course)
            },'''))

PATCHES.append((SCREEN, '''private fun subtitleOf(name: String, year: Int?): String {
    val parts = listOfNotNull(name.takeIf { it.isNotBlank() }, year?.toString())
    return parts.joinToString(" · ")
}''',
'''private fun subtitleOf(name: String, year: Int?): String {
    val parts = listOfNotNull(name.takeIf { it.isNotBlank() }, year?.toString())
    return parts.joinToString(" · ")
}

/** وصف المشروع، أو رابطه لو مفيش وصف، أو فاضي لو مفيش الاتنين. */
private fun projectSubtitle(project: Project): String =
    project.description.takeIf { it.isNotBlank() } ?: project.referenceUrl'''))

PATCHES.append((SCREEN, '''        CredentialDialog.CERTIFICATION -> CredentialFormDialog(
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
        )''',
'''        CredentialDialog.PROJECT -> CredentialFormDialog(
            title = appString(R.string.credentials_add_project),
            firstLabel = appString(R.string.credentials_project_title),
            secondLabel = appString(R.string.credentials_project_description),
            thirdLabel = appString(R.string.credentials_project_link),
            thirdDigitsOnly = false,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmProject
        )

        CredentialDialog.CERTIFICATION -> CredentialFormDialog(
            title = appString(R.string.credentials_add_cert),
            firstLabel = appString(R.string.credentials_cert_title),
            secondLabel = appString(R.string.credentials_issuer),
            thirdLabel = appString(R.string.credentials_year),
            thirdDigitsOnly = true,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCertification
        )

        CredentialDialog.COURSE -> CredentialFormDialog(
            title = appString(R.string.credentials_add_course),
            firstLabel = appString(R.string.credentials_course_title),
            secondLabel = appString(R.string.credentials_provider),
            thirdLabel = appString(R.string.credentials_year),
            thirdDigitsOnly = true,
            onDismiss = viewModel::dismissDialog,
            onConfirm = viewModel::confirmCourse
        )'''))

PATCHES.append((SCREEN, '''private fun CredentialFormDialog(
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
    var showError by remember { mutableStateOf(false) }''',
'''private fun CredentialFormDialog(
    title: String,
    firstLabel: String,
    secondLabel: String,
    thirdLabel: String,
    thirdDigitsOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    val palette = LocalAppPalette.current
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var third by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }'''))

PATCHES.append((SCREEN, '''                AppTextField(
                    value = year,
                    onValueChange = { year = it.filter { char -> char.isDigit() }.take(4) },
                    label = appString(R.string.credentials_year)
                )''',
'''                AppTextField(
                    value = third,
                    onValueChange = { typed ->
                        third = if (thirdDigitsOnly) {
                            typed.filter { char -> char.isDigit() }.take(4)
                        } else {
                            typed
                        }
                    },
                    label = thirdLabel
                )'''))

PATCHES.append((SCREEN, 'onConfirm(listOf(first, second, year))', 'onConfirm(listOf(first, second, third))'))

PATCHES.append((FACTORY, '''import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/** مصنع شاشة الشهادات والدورات (٣٣). */
class CredentialsViewModelFactory(
    private val credentialsRepository: CredentialsRepository
) : ViewModelProvider.Factory {''',
'''import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/** مصنع شاشة الإنجازات (٣٣). */
class CredentialsViewModelFactory(
    private val credentialsRepository: CredentialsRepository,
    private val projectsRepository: ProjectsRepository
) : ViewModelProvider.Factory {'''))

PATCHES.append((FACTORY, '''        return CredentialsViewModel(credentialsRepository = credentialsRepository) as T''',
'''        return CredentialsViewModel(
            credentialsRepository = credentialsRepository,
            projectsRepository = projectsRepository
        ) as T'''))

PATCHES.append((DEPS, '''import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository

/** اعتماديات حزمة الشهادات والدورات (تبويبان من الإطار ٣٣). */
data class CredentialsFeatureDependencies(
    val credentialsRepository: CredentialsRepository
)''',
'''import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository

/** اعتماديات حزمة الإنجازات (ثلاثة تبويبات من الإطار ٣٣). */
data class CredentialsFeatureDependencies(
    val credentialsRepository: CredentialsRepository,
    val projectsRepository: ProjectsRepository
)'''))

PATCHES.append((NAV, '''            CredentialsViewModelFactory(credentialsRepository = dependencies.credentialsRepository)''',
'''            CredentialsViewModelFactory(
                credentialsRepository = dependencies.credentialsRepository,
                projectsRepository = dependencies.projectsRepository
            )'''))

PATCHES.append((APP, '        CredentialsFeatureDependencies(credentialsRepository = container.credentialsRepository)',
'''        CredentialsFeatureDependencies(
            credentialsRepository = container.credentialsRepository,
            projectsRepository = container.projectsRepository
        )'''))

PATCHES.append((CONTAINER, '''    /** الشهادات والدورات — تبويبان من الإطار ٣٣. */
    val credentialsRepository: CredentialsRepository''',
'''    /** الإنجازات — الشهادات والدورات (الإطار ٣٣). */
    val credentialsRepository: CredentialsRepository

    /** المشاريع — التبويب الأول من الإطار ٣٣. */
    val projectsRepository: ProjectsRepository'''))

PATCHES.append((CONTAINER, '''    /**
     * الإعدادات (٣٦) — مفاتيح الخصوصية الافتراضية زي الإطار.''',
'''    /**
     * المشاريع (٣٣) — مشروعين زي التصميم.
     * للحالة الفاضية بدّل `scenario` لـ `ProjectScenario.EMPTY`،
     * أو `ProjectScenario.ERROR` لحالة الخطأ.
     */
    override val projectsRepository: ProjectsRepository by lazy {
        if (supabase == null) {
            FakeProjectsRepository(dispatchers = dispatchers)
        } else {
            RealProjectsRepository(
                gateway = backend,
                currentUserId = { sessionRepository.currentAccessToken()?.let { JwtClaims.subject(it) } }
            )
        }
    }

    /**
     * الإعدادات (٣٦) — مفاتيح الخصوصية الافتراضية زي الإطار.'''))

PATCHES.append((CONTAINER, 'import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository',
'''import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository'''))

PATCHES.append((CONTAINER, 'import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository',
'''import com.example.alumni_connect_ai_redesign.data.repository.RealCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.RealProjectsRepository'''))

PATCHES.append((CONTAINER, 'import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository',
'''import com.example.alumni_connect_ai_redesign.domain.repository.CredentialsRepository
import com.example.alumni_connect_ai_redesign.domain.repository.ProjectsRepository'''))

PATCHES.append((SCREEN, '''    onAdd: (CredentialTab) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    val palette = LocalAppPalette.current

    Column(''',
'''    onAdd: (CredentialTab) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteCertification: (String) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    val palette = LocalAppPalette.current

    Column('''))

PATCHES.append((SCREEN, '        onDeleteCertification = viewModel::deleteCertification,',
'''        onDeleteProject = viewModel::deleteProject,
        onDeleteCertification = viewModel::deleteCertification,'''))

PATCHES.append((SCREEN, '''        onAdd = { tab ->
            viewModel.openDialog(
                if (tab == CredentialTab.CERTIFICATIONS) {
                    CredentialDialog.CERTIFICATION
                } else {
                    CredentialDialog.COURSE
                }
            )
        },''',
'''        onAdd = { tab ->
            viewModel.openDialog(
                when (tab) {
                    CredentialTab.PROJECTS -> CredentialDialog.PROJECT
                    CredentialTab.CERTIFICATIONS -> CredentialDialog.CERTIFICATION
                    CredentialTab.COURSES -> CredentialDialog.COURSE
                }
            )
        },'''))

NEW_FILES[VM_TEST] = '''package com.example.alumni_connect_ai_redesign.viewmodel

import com.example.alumni_connect_ai_redesign.data.repository.CredentialsScenario
import com.example.alumni_connect_ai_redesign.data.repository.FakeCredentialsRepository
import com.example.alumni_connect_ai_redesign.data.repository.FakeProjectsRepository
import com.example.alumni_connect_ai_redesign.data.repository.ProjectScenario
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialDialog
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialTab
import com.example.alumni_connect_ai_redesign.feature.credentials.presentation.CredentialsViewModel
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import com.example.alumni_connect_ai_redesign.testkit.TestDispatchers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** الإنجازات: التحميل، التبويبات، الإضافة، والحذف في التلاتة. */
class CredentialsViewModelTest {

    private val feature = "CredentialsViewModel"
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        credentials: CredentialsScenario = CredentialsScenario.DEFAULT,
        projects: ProjectScenario = ProjectScenario.DEFAULT
    ) = CredentialsViewModel(
        credentialsRepository = FakeCredentialsRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = credentials
        ),
        projectsRepository = FakeProjectsRepository(
            TestDispatchers,
            latencyMillis = 0L,
            scenario = projects
        )
    )

    @Test
    fun initLoadsTheThreeListsAndOpensOnProjects() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, !vm.state.value.isLoading, "loading must finish")
        TerminalReport.expectTrue(feature, vm.state.value.error == null, "no error on the happy path")
        TerminalReport.expectEquals(feature, CredentialTab.PROJECTS, vm.state.value.tab)
        TerminalReport.expectEquals(feature, 2, vm.state.value.projects.size)
        TerminalReport.expectEquals(feature, 1, vm.state.value.certifications.size)
        TerminalReport.expectEquals(feature, 1, vm.state.value.courses.size)
        TerminalReport.step(feature, "init -> three lists, projects first")
    }

    @Test
    fun switchingTabsChangesWhatTheListShows() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.selectTab(CredentialTab.CERTIFICATIONS)
        TerminalReport.expectTrue(feature, vm.state.value.onCertifications, "the certificate tab is selected")
        TerminalReport.expectTrue(feature, !vm.state.value.isEmpty, "the certificate tab has a row")

        vm.selectTab(CredentialTab.COURSES)
        TerminalReport.expectTrue(feature, vm.state.value.onCourses, "the course tab is selected")
        TerminalReport.step(feature, "switch tabs")
    }

    @Test
    fun anEmptyProjectTabShowsTheEmptyState() = runTest(dispatcher) {
        val vm = viewModel(projects = ProjectScenario.EMPTY)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.onProjects, "projects tab is open")
        TerminalReport.expectTrue(feature, vm.state.value.isEmpty, "no projects -> empty state")
        TerminalReport.step(feature, "empty projects")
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
    fun addingAProjectPutsItFirst() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val before = vm.state.value.projects.size

        vm.openDialog(CredentialDialog.PROJECT)
        vm.confirmProject(listOf("تطبيق مواعيد", "مشروع جانبي", "https://example.com"))
        advanceUntilIdle()

        TerminalReport.expectEquals(feature, before + 1, vm.state.value.projects.size)
        TerminalReport.expectEquals(feature, "تطبيق مواعيد", vm.state.value.projects[0].title)
        TerminalReport.expectEquals(feature, "https://example.com", vm.state.value.projects[0].referenceUrl)
        TerminalReport.step(feature, "add project")
    }

    @Test
    fun deletingAProjectDropsIt() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val id = vm.state.value.projects.first().id

        vm.deleteProject(id)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.projects.none { it.id == id }, "the row must be gone")
        TerminalReport.step(feature, "delete project")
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
    fun theErrorScenarioSurfacesTheFailure() = runTest(dispatcher) {
        val vm = viewModel(projects = ProjectScenario.ERROR)
        advanceUntilIdle()

        TerminalReport.expectTrue(feature, vm.state.value.error != null, "the load failure must be in state")
        TerminalReport.step(feature, "error")
    }
}
'''

STRINGS = {
    "values": {
        "credentials_title": "Achievements",
        "profile_row_credentials": "Achievements",
        "profile_row_credentials_sub": "Projects, certificates and courses",
        "credentials_tab_projects": "Projects",
        "credentials_add_project": "Add a project",
        "credentials_project_title": "Project name",
        "credentials_project_description": "Short description (optional)",
        "credentials_project_link": "Link (optional)",
        "credentials_empty_projects": "No projects yet.",
    },
    "values-ar": {
        "credentials_title": "الإنجازات",
        "profile_row_credentials": "الإنجازات",
        "profile_row_credentials_sub": "مشاريع وشهادات ودورات",
        "credentials_tab_projects": "المشاريع",
        "credentials_add_project": "إضافة مشروع",
        "credentials_project_title": "اسم المشروع",
        "credentials_project_description": "وصف قصير (اختياري)",
        "credentials_project_link": "رابط (اختياري)",
        "credentials_empty_projects": "مفيش مشاريع لسه.",
    },
}


def apply_file(root, rel, text):
    path = os.path.join(root, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(text)


def patch_file(root, rel, edits):
    path = os.path.join(root, rel)
    if not os.path.isfile(path):
        return "missing: " + rel
    with open(path, encoding="utf-8") as handle:
        text = handle.read()
    original = text
    pending = []
    for old, new in edits:
        if new in text:
            continue
        if old in text:
            pending.append((old, new))
        else:
            return "anchor not found in " + rel + ": " + old.strip().splitlines()[0][:70]
    for old, new in pending:
        text = text.replace(old, new, 1)
    if text != original:
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(text)
        return "patched: " + rel
    return "unchanged: " + rel


def update_strings(root, folder, values):
    path = os.path.join(root, RES, folder, "strings.xml")
    if not os.path.isfile(path):
        return "missing: " + folder
    with open(path, encoding="utf-8") as handle:
        text = handle.read()
    added = 0
    for name, value in values.items():
        pattern = re.compile(r'(<string name="' + re.escape(name) + r'">)(.*?)(</string>)')
        match = pattern.search(text)
        if match:
            if match.group(2) != value:
                text = text[: match.start(2)] + value + text[match.end(2) :]
            continue
        block = '    <string name="' + name + '">' + value + "</string>\n"
        text = text.replace("</resources>", block + "</resources>", 1)
        added += 1
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(text)
    return "strings " + folder + ": +" + str(added)


def main() -> None:
    if ROOT is None:
        print("app/ not found - run from the project root.")
        sys.exit(1)

    created = 0
    for rel, text in NEW_FILES.items():
        path = os.path.join(ROOT, rel)
        if os.path.isfile(path):
            with open(path, encoding="utf-8") as handle:
                if handle.read() == text:
                    continue
        apply_file(ROOT, rel, text)
        created += 1
        print("+ " + rel.split("/")[-1])

    by_file = {}
    for rel, old, new in PATCHES:
        by_file.setdefault(rel, []).append((old, new))
    for rel, edits in by_file.items():
        result = patch_file(ROOT, rel, edits)
        print(result)

    for folder, values in STRINGS.items():
        print(update_strings(ROOT, folder, values))

    print("files written: " + str(created))
    print("done.")


if __name__ == "__main__":
    main()
