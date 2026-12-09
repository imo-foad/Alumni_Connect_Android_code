package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileMapper
import com.example.alumni_connect_ai_redesign.data.mapper.ProfileRowMapper
import com.example.alumni_connect_ai_redesign.data.remote.AppRows
import com.example.alumni_connect_ai_redesign.data.remote.BackendGateway
import com.example.alumni_connect_ai_redesign.core.json.MiniJson
import com.example.alumni_connect_ai_redesign.data.remote.OffsetPaging
import com.example.alumni_connect_ai_redesign.data.remote.getOrReturn
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode
import com.example.alumni_connect_ai_redesign.domain.repository.ProfileRepository

/**
 * الملف الشخصي والمهارات والمسار الوظيفي من Supabase المحلي.
 *
 * - الملف: `profiles` + `graduate_profiles` (صف واحد للخريج). لو الحساب مفيهوش صف
 *   خريج (طالب أو هيئة تدريس) القراءة بترجع قيم فاضية بدل ما تفشل، وأول حفظ
 *   بينشئ الصف بـ insert بدل ما يفشل.
 * - المهارات: `graduate_skills` (المستوى ١-٥، السنوات رقم). الإضافة بالاسم لازم تطابق
 *   `skills.canonical_name` (الكتالوج للقراءة بس)، وإلا Validation("skill_not_found").
 *   التعديل بيغيّر المستوى والسنوات بس؛ الاسم مش بيتغيّر (مفيش صلاحية على الجدول).
 * - المسار: `career_history` للقراءة، والوظيفة الحالية بـ `rpc/set_current_job`
 *   (بتقفل الحالية وتفتح الجديدة وتخلّي الحالة EMPLOYED). تاريخ البداية = ١ يناير من السنة.
 */
class RealProfileRepository(
    private val gateway: BackendGateway,
    private val currentUserId: suspend () -> String?
) : ProfileRepository {

    override suspend fun loadProfile(): AppResult<GraduateProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "id,full_name,avatar_url", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))
        val graduate = graduateRowForProfile(uid).getOrReturn { return it }
        val cvs = gateway.rows("rest/v1/cv_documents", mapOf("select" to "id"))
            .getOrReturn { return it }
        val skills = gateway.rows(
            "rest/v1/graduate_skills",
            mapOf("select" to ProfileRowMapper.SKILL_SELECT, "order" to "skill_id.asc", "limit" to "3")
        ).getOrReturn { return it }
        val names = skills.mapNotNull { ProfileRowMapper.skill(it)?.name }
        return AppResult.Success(
            ProfileMapper.toDomain(ProfileRowMapper.profile(uid, account, graduate, cvs.size, names))
        )
    }

    override suspend fun loadProfessional(): AppResult<ProfessionalProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val graduate = graduateRowOrMissing(uid).getOrReturn { return it }
        // حساب مالوش صف خريج (هيئة تدريس أو طالب): بنرسم الفورم فاضي بدل صفحة خطأ.
        // الأكاديمي هنا للخريج، وأكاديمي الهيئة ليه شاشته، فمفيش داعي نرفض الصفحة كلها.
        val row = graduate ?: emptyMap()
        return AppResult.Success(ProfileMapper.toDomain(ProfileRowMapper.professional(row)))
    }

    /**
     * ملخص الطالب: الاسم من `profiles` والقسم من `student_academic_records`
     * (RLS بيرجّع صف المستخدم بس). قراءة بس، ومفيش RPC. غياب السجل الأكاديمي مش خطأ:
     * القسم بيفضل فاضي.
     */
    override suspend fun loadStudentSummary(): AppResult<com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val account = gateway.rows(
            "rest/v1/profiles",
            mapOf("select" to "id,full_name", "id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
            ?: return AppResult.Failure(AppError.NotFound(PROFILE_NOT_FOUND_CODE))
        val record = gateway.rows(
            "rest/v1/student_academic_records",
            mapOf("select" to "department", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
        val name = AppRows.text(account, "full_name") ?: ""
        return AppResult.Success(
            com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary(
                fullName = name,
                initial = AppRows.initial(name),
                department = AppRows.text(record, "department") ?: ""
            )
        )
    }

    override suspend fun saveProfessional(
        employmentStatus: EmploymentStatus,
        location: String,
        workModes: Set<WorkMode>
    ): AppResult<ProfessionalProfile> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val current = graduateRowOrMissing(uid).getOrReturn { return it }
        val body = mapOf(
            "employment_status" to ProfileRowMapper.employmentToRow(
                employmentStatus,
                AppRows.text(current, "employment_status")
            ),
            "location" to location.trim(),
            "work_preferences" to ProfileRowMapper.workPreferences(
                MiniJson.asObject(current?.get("work_preferences")),
                workModes
            )
        )
        // مفيش صف خريج؟ بننشئه بأول حفظ بدل ما نرفض الحفظ. باقي الأعمدة ليها
        // قيم افتراضية في القاعدة، فالصف بيتكوّن بالمفتاح والحقول دي بس.
        val row = if (current == null) {
            // الإدراج المباشر في `graduate_profiles` مرفوض على الباك إند،
            // فبنطلب الصف من الـRPC المعتمد وبعدها بنحفظ عادي.
            when (val ensured = ensureGraduateRow(uid)) {
                is AppResult.Failure -> return ensured
                is AppResult.Success -> Unit
            }
            when (val updated = gateway.update(
                "rest/v1/graduate_profiles",
                mapOf("profile_id" to "eq.$uid"),
                body
            )) {
                is AppResult.Failure -> return updated
                is AppResult.Success -> updated.value.firstOrNull() ?: return graduateRequired()
            }
        } else {
            when (
                val updated = gateway.update(
                    "rest/v1/graduate_profiles",
                    mapOf("profile_id" to "eq.$uid"),
                    body
                )
            ) {
                is AppResult.Failure -> return updated
                is AppResult.Success -> updated.value.firstOrNull() ?: return graduateRequired()
            }
        }
        return AppResult.Success(ProfileMapper.toDomain(ProfileRowMapper.professional(row)))
    }

    override suspend fun loadSkills(request: PageRequest): AppResult<Page<Skill>> {
        val query = linkedMapOf(
            "select" to ProfileRowMapper.SKILL_SELECT,
            "order" to "skill_id.asc"
        )
        query.putAll(OffsetPaging.query(request))
        val rows = gateway.rows("rest/v1/graduate_skills", query).getOrReturn { return it }
        val skills = rows.mapNotNull { row -> ProfileRowMapper.skill(row)?.let { ProfileMapper.toDomain(it) } }
        return AppResult.Success(OffsetPaging.page(skills, request))
    }

    override suspend fun addSkill(name: String, level: SkillLevel, years: Int): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val found = gateway.rows(
            "rest/v1/skills",
            mapOf("select" to "id,canonical_name", "canonical_name" to "ilike." + escapeLike(name.trim()), "limit" to "1")
        ).getOrReturn { return it }.firstOrNull()
        val skillId = AppRows.text(found, "id")
            ?: return AppResult.Failure(AppError.Validation(SKILL_NOT_FOUND_CODE))
        gateway.insert(
            "rest/v1/graduate_skills",
            linkedMapOf(
                "graduate_id" to uid,
                "skill_id" to skillId,
                "level" to ProfileRowMapper.levelToRow(level),
                "years_experience" to years,
                "source" to "MANUAL"
            )
        ).getOrReturn { return it }
        return allSkills()
    }

    override suspend fun updateSkill(
        skillId: String,
        name: String,
        level: SkillLevel,
        years: Int
    ): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val updated = gateway.update(
            "rest/v1/graduate_skills",
            mapOf("graduate_id" to "eq.$uid", "skill_id" to "eq.$skillId"),
            linkedMapOf("level" to ProfileRowMapper.levelToRow(level), "years_experience" to years)
        ).getOrReturn { return it }
        if (updated.isEmpty()) return AppResult.Failure(AppError.NotFound(SKILL_NOT_FOUND_CODE))
        return allSkills()
    }

    override suspend fun deleteSkill(skillId: String): AppResult<List<Skill>> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        gateway.remove(
            "rest/v1/graduate_skills",
            mapOf("graduate_id" to "eq.$uid", "skill_id" to "eq.$skillId")
        ).getOrReturn { return it }
        return allSkills()
    }

    override suspend fun loadCareer(): AppResult<CareerHistory> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        val rows = gateway.rows(
            "rest/v1/career_history",
            mapOf("select" to ProfileRowMapper.CAREER_SELECT, "order" to "start_date.desc")
        ).getOrReturn { return it }
        // مالوش صف خريج = مفيش سجل وظيفي وحالة افتراضية، مش خطأ.
        val graduate = graduateRowOrMissing(uid).getOrReturn { return it }
        return AppResult.Success(
            ProfileMapper.toDomain(ProfileRowMapper.career(rows, AppRows.text(graduate, "employment_status")))
        )
    }

    override suspend fun setCurrentJob(
        title: String,
        organization: String,
        startYear: Int
    ): AppResult<CareerHistory> {
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        // `set_current_job` بيرفض الحساب اللي مالوش صف خريج، فبنضمن الصف
        // بالـRPC المعتمد قبل النداء بدل ما الحفظ يفشل.
        ensureGraduateRow(uid).getOrReturn { return it }
        gateway.rpcRow(
            "set_current_job",
            linkedMapOf(
                "p_company_name" to organization.trim(),
                "p_job_title" to title.trim(),
                "p_start_date" to startDate(startYear)
            )
        ).getOrReturn { return it }
        return loadCareer()
    }

    override suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory> {
        // تحقق محلي الأول: التاريخ المقلوب بيترفض من السيرفر كمان، بس من غير
        // نداء شبكة عشان الرسالة تبقى واضحة وفورية.
        if (endYear < startYear) {
            return AppResult.Failure(AppError.Validation(INVALID_DATE_RANGE_CODE))
        }
        val uid = userId() ?: return AppResult.Failure(AppError.Unauthorized)
        // سياسة الإدراج بتطلب صف خريج؛ بنضمنه بالـRPC المعتمد الأول عشان
        // الحساب اللي مالوش صف يقدر يضيف دوره بدل ما الحفظ يفشل.
        ensureGraduateRow(uid).getOrReturn { return it }
        gateway.insert(
            "rest/v1/career_history",
            linkedMapOf(
                "graduate_id" to uid,
                "company_name" to organization.trim(),
                "job_title" to title.trim(),
                "start_date" to startDate(startYear),
                "end_date" to startDate(endYear)
            )
        ).getOrReturn { return it }
        return loadCareer()
    }

    private suspend fun allSkills(): AppResult<List<Skill>> {
        val rows = gateway.rows(
            "rest/v1/graduate_skills",
            mapOf("select" to ProfileRowMapper.SKILL_SELECT, "order" to "skill_id.asc", "limit" to ALL_SKILLS_LIMIT.toString())
        ).getOrReturn { return it }
        return AppResult.Success(rows.mapNotNull { row -> ProfileRowMapper.skill(row)?.let { ProfileMapper.toDomain(it) } })
    }

    /**
     * صف الخريج، ولو الحساب مش خريج (هيئة تدريس مثلاً) بنبني صف من
     * `faculty_academic_records` عشان صفحة ملفي تشتغل بدل ما الباك إند يرفض.
     */
    private suspend fun graduateRowForProfile(uid: String): AppResult<Map<String, Any?>> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to ProfileRowMapper.GRADUATE_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        rows.firstOrNull()?.let { return AppResult.Success(it) }

        val faculty = gateway.rows(
            "rest/v1/faculty_academic_records",
            mapOf("select" to "department,specialization,academic_title", "limit" to "1")
        ).getOrReturn { return it }.firstOrNull() ?: return graduateRequired()

        val row: Map<String, Any?> = mapOf(
            "department" to AppRows.text(faculty, "department").orEmpty(),
            "major" to AppRows.text(faculty, "specialization").orEmpty(),
            "degree" to AppRows.text(faculty, "academic_title").orEmpty(),
            "hidden_fields" to emptyList<String>()
        )
        return AppResult.Success(row)
    }

    private suspend fun graduateRow(uid: String): AppResult<Map<String, Any?>> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to ProfileRowMapper.GRADUATE_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        val row = rows.firstOrNull() ?: return graduateRequired()
        return AppResult.Success(row)
    }

    /**
     * زي [graduateRow] بس الصف الغايب مش خطأ: بترجع `null` لما الحساب مالوش صف
     * خريج (هيئة تدريس أو طالب). أخطاء الشبكة والجلسة لسه بترجع فشل زي ما هي.
     */
    private suspend fun graduateRowOrMissing(uid: String): AppResult<Map<String, Any?>?> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to ProfileRowMapper.GRADUATE_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        return AppResult.Success(rows.firstOrNull())
    }

    /**
     * صف الخريج، ولو مش موجود بنطلبه من RPC `ensure_my_graduate_profile` مرة واحدة.
     *
     * الإدراج المباشر في `graduate_profiles` مرفوض على الباك إند (مفيش منح insert)،
     * فالطريق المعتمد هو الـRPC. لو رفض الحساب بيرجع
     * Forbidden("VERIFIED_GRADUATE_IDENTITY_REQUIRED")، والواجهة بتترجمها لرسالة
     * توثيق هوية الخريج.
     */
    private suspend fun ensureGraduateRow(uid: String): AppResult<Map<String, Any?>> {
        val current = when (val read = graduateRowOrNull(uid)) {
            is AppResult.Failure -> return read
            is AppResult.Success -> read.value
        }
        if (current != null) return AppResult.Success(current)
        when (val call = gateway.rpcJson(ENSURE_GRADUATE_RPC, linkedMapOf<String, Any?>())) {
            is AppResult.Failure -> return call
            is AppResult.Success -> Unit
        }
        return when (val after = graduateRowOrNull(uid)) {
            is AppResult.Failure -> after
            is AppResult.Success -> after.value?.let { AppResult.Success(it) } ?: graduateRequired()
        }
    }

    /** صف الخريج، و`null` لو الحساب مالوش صف (حالة عادية مش خطأ). */
    private suspend fun graduateRowOrNull(uid: String): AppResult<Map<String, Any?>?> {
        val rows = gateway.rows(
            "rest/v1/graduate_profiles",
            mapOf("select" to ProfileRowMapper.GRADUATE_SELECT, "profile_id" to "eq.$uid", "limit" to "1")
        ).getOrReturn { return it }
        return AppResult.Success(rows.firstOrNull())
    }

    private fun graduateRequired(): AppResult.Failure =
        AppResult.Failure(AppError.Forbidden(GRADUATE_REQUIRED_CODE))

    private suspend fun userId(): String? = currentUserId()?.takeIf { AppRows.isUuid(it) }

    private fun startDate(year: Int): String = year.toString().padStart(4, '0') + "-01-01"

    private fun escapeLike(value: String): String =
        value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_").replace("*", "\\*")

    companion object {
        const val GRADUATE_REQUIRED_CODE = "GRADUATE_PROFILE_REQUIRED"
        const val ENSURE_GRADUATE_RPC = "ensure_my_graduate_profile"
        const val PROFILE_NOT_FOUND_CODE = "profile_not_found"
        const val SKILL_NOT_FOUND_CODE = "skill_not_found"
        const val INVALID_DATE_RANGE_CODE = "INVALID_DATE_RANGE"
        private const val ALL_SKILLS_LIMIT = 200
    }
}
