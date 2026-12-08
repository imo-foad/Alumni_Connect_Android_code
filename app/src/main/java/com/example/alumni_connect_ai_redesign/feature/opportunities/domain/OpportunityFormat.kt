package com.example.alumni_connect_ai_redesign.feature.opportunities.domain

import com.example.alumni_connect_ai_redesign.domain.model.Opportunity
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityKind
import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus

/** ترتيب القائمة: الأحدث نشراً أو الأقرب موعداً. */
enum class OpportunitySort { NEWEST, DEADLINE }

/** صياغة "متبقٍ N يومًا" — المثنّى العربي زي بقية النصوص. */
enum class DaysLeftStyle { EXPIRED, ONE, TWO, MANY }

/**
 * فلترة وترتيب الفرص — منطق نقي بيتختبر على JVM بدون Android.
 *
 * الفلترة هنا (مش في المستودع) لأن القائمة بتتحمّل مرة واحدة؛ لما الباك
 * إند يتوصل، الفلاتر تتنقل لعقد المستودع من غير تغيير في الشاشة.
 */
object OpportunityFormat {

    fun visible(
        all: List<Opportunity>,
        query: String,
        kind: OpportunityKind,
        savedOnly: Boolean,
        openOnly: Boolean,
        cvOnly: Boolean,
        sort: OpportunitySort
    ): List<Opportunity> {
        val trimmed = query.trim()

        val filtered = all.filter { opportunity ->
            val matchesQuery = trimmed.isEmpty() ||
                opportunity.title.contains(trimmed, ignoreCase = true) ||
                opportunity.organizationName.contains(trimmed, ignoreCase = true)

            matchesQuery &&
                opportunity.kind == kind &&
                (!savedOnly || opportunity.isSaved) &&
                (!openOnly || opportunity.status == OpportunityStatus.OPEN) &&
                (!cvOnly || opportunity.requiresCv)
        }

        return when (sort) {
            OpportunitySort.NEWEST -> filtered.sortedByDescending { it.publishedAtEpochMillis }
            OpportunitySort.DEADLINE -> filtered.sortedBy { it.deadlineEpochMillis }
        }
    }

    /** عدد الفرص المفتوحة في القائمة المعروضة — بيتكتب في عنوان القسم. */
    fun openCount(visible: List<Opportunity>): Int =
        visible.count { it.status == OpportunityStatus.OPEN }

    fun daysLeftStyle(days: Int): DaysLeftStyle = when {
        days <= 0 -> DaysLeftStyle.EXPIRED
        days == 1 -> DaysLeftStyle.ONE
        days == 2 -> DaysLeftStyle.TWO
        else -> DaysLeftStyle.MANY
    }
}
