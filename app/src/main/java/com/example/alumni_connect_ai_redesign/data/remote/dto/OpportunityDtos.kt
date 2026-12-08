package com.example.alumni_connect_ai_redesign.data.remote.dto

import com.example.alumni_connect_ai_redesign.core.json.MiniJson

/** صف من `rest/v1/opportunities` مع job_details و opportunity_skills المضمّنين. */
data class OpportunityRowDto(
    val id: String,
    val type: String?,
    val title: String,
    val company_name: String?,
    val organizer_name: String?,
    val company_verification_status: String?,
    val description: String?,
    val status: String?,
    val location: String?,
    val attendance_mode: String?,
    val deadline: String?,
    val start_at: String?,
    val end_at: String?,
    val created_at: String?,
    /** null = العمود مش موجود في الرد. */
    val requires_cv: Boolean?,
    val employment_type: String?,
    val skills: List<OpportunitySkillRowDto>
)

data class OpportunitySkillRowDto(
    val skill_id: String,
    val is_required: Boolean,
    val name: String?
)

object OpportunityDtoParser {

    /** null لو الرد مش قايمة صفوف سليمة (id و title لازم يكونوا موجودين). */
    fun rows(json: Any?): List<OpportunityRowDto>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { item ->
            val obj = MiniJson.asObject(item) ?: return null
            row(obj) ?: return null
        }
    }

    /** عمود نصي من كل صف (مثلاً `opportunity_id` أو `skill_id`). */
    fun column(json: Any?, name: String): List<String>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { item ->
            (MiniJson.asObject(item)?.get(name) as? String) ?: return null
        }
    }

    fun strings(json: Any?): List<String>? {
        val list = MiniJson.asList(json) ?: return null
        return list.map { (it as? String) ?: return null }
    }

    private fun row(obj: Map<String, Any?>): OpportunityRowDto? {
        val id = (obj["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val title = obj["title"] as? String ?: return null
        val details = obj["job_details"]
        val jobDetails = MiniJson.asObject(details)
            ?: MiniJson.asList(details)?.firstOrNull()?.let { MiniJson.asObject(it) }
        val skills = MiniJson.asList(obj["opportunity_skills"]).orEmpty().mapNotNull { entry ->
            val skill = MiniJson.asObject(entry) ?: return@mapNotNull null
            val skillId = skill["skill_id"] as? String ?: return@mapNotNull null
            OpportunitySkillRowDto(
                skill_id = skillId,
                is_required = skill["is_required"] as? Boolean ?: false,
                name = MiniJson.asObject(skill["skills"])?.get("canonical_name") as? String
            )
        }
        return OpportunityRowDto(
            id = id,
            type = obj["type"] as? String,
            title = title,
            company_name = obj["company_name"] as? String,
            organizer_name = obj["organizer_name"] as? String,
            company_verification_status = obj["company_verification_status"] as? String,
            description = obj["description"] as? String,
            status = obj["status"] as? String,
            location = obj["location"] as? String,
            attendance_mode = obj["attendance_mode"] as? String,
            deadline = obj["deadline"] as? String,
            start_at = obj["start_at"] as? String,
            end_at = obj["end_at"] as? String,
            created_at = obj["created_at"] as? String,
            requires_cv = obj["requires_cv"] as? Boolean,
            employment_type = jobDetails?.get("employment_type") as? String,
            skills = skills
        )
    }
}
