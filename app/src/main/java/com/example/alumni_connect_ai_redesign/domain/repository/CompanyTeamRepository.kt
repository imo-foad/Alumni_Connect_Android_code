package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.CompanyTeam
import com.example.alumni_connect_ai_redesign.domain.model.NewMemberDraft

/**
 * فريق الشركة (٤٣ و٤٤). الإضافة بمعرّف مستخدم موجود، مفيش دعوات بالبريد،
 * والرد هو الفريق بعد الإضافة. مفيش تعديل أدوار أو سحب: التصميم بيعرضهم
 * معطّلين للمشاهد وما بيرسمش واجهتهم للمالك.
 */
interface CompanyTeamRepository {
    suspend fun loadTeam(): AppResult<CompanyTeam>
    suspend fun addMember(draft: NewMemberDraft): AppResult<CompanyTeam>
}
