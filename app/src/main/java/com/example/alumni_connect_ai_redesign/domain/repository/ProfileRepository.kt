package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.Page
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.domain.model.CareerHistory
import com.example.alumni_connect_ai_redesign.domain.model.EmploymentStatus
import com.example.alumni_connect_ai_redesign.domain.model.GraduateProfile
import com.example.alumni_connect_ai_redesign.domain.model.ProfessionalProfile
import com.example.alumni_connect_ai_redesign.domain.model.Skill
import com.example.alumni_connect_ai_redesign.domain.model.SkillLevel
import com.example.alumni_connect_ai_redesign.domain.model.WorkMode

/**
 * عقد الملف الشخصي (الإطارات ٢٨–٣٣).
 *
 * الشاشات بتكلّم الواجهة دي بس، والتنفيذ المؤقت في `data/repository` بيتغيّر
 * بعدين بتنفيذ شبكة بنفس الشكل. كل أمر كتابة بيرجّع القائمة/الكائن الجديد كامل،
 * فالـ ViewModel بيستبدل الحالة بالرد بدل ما يعدّلها محليًا.
 */
interface ProfileRepository {

    /** رأس الملف (٢٨ و٢٩). */
    suspend fun loadProfile(): AppResult<GraduateProfile>

    /** الملف المهني (٣٠). */
    suspend fun loadProfessional(): AppResult<ProfessionalProfile>

    /** حفظ الحالة الوظيفية والموقع وتفضيلات العمل — بيرجّع الملف بعد الحفظ. */
    suspend fun saveProfessional(
        employmentStatus: EmploymentStatus,
        location: String,
        workModes: Set<WorkMode>
    ): AppResult<ProfessionalProfile>

    /** المهارات (٣١) بصفحة واحدة أو أكتر. */
    suspend fun loadSkills(request: PageRequest = PageRequest.First): AppResult<Page<Skill>>

    suspend fun addSkill(name: String, level: SkillLevel, years: Int): AppResult<List<Skill>>

    suspend fun updateSkill(
        skillId: String,
        name: String,
        level: SkillLevel,
        years: Int
    ): AppResult<List<Skill>>

    suspend fun deleteSkill(skillId: String): AppResult<List<Skill>>

    /** المسار الوظيفي (٣٢). */
    suspend fun loadCareer(): AppResult<CareerHistory>

    /**
     * تحديث الوظيفة الحالية. السيرفر بيحوّل الحالية القديمة لسطر في السجل
     * (زي ما اللافتة في ٣٢ بتقول)، فبيرجّع المسار كامل بعد التحديث.
     */
    suspend fun setCurrentJob(title: String, organization: String, startYear: Int): AppResult<CareerHistory>

    /**
     * إضافة وظيفة سابقة يدويًا — لازم سنة نهاية، لأن الجدول بيربط
     * `is_current` بتاريخ النهاية والعميل مش بيكتبه. الوظيفة الحالية ليها
     * [setCurrentJob] بس.
     */
    suspend fun addPastRole(
        title: String,
        organization: String,
        startYear: Int,
        endYear: Int
    ): AppResult<CareerHistory>

    /**
     * ملخص هوية الطالب لشاشة «ملفي» لما الحساب مالوش صف خريج. التنفيذ الافتراضي
     * بيرجّع Forbidden، فالتنفيذات القديمة (Fake) ما تتأثرش.
     */
    suspend fun loadStudentSummary(): AppResult<com.example.alumni_connect_ai_redesign.domain.model.StudentProfileSummary> =
        AppResult.Failure(
            com.example.alumni_connect_ai_redesign.core.common.error.AppError.Forbidden("GRADUATE_PROFILE_REQUIRED")
        )
}
