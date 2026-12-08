package com.example.alumni_connect_ai_redesign.domain.model

/**
 * بطاقة فرصة منشورة في تغذية المجتمع. [opportunityId] بيفتح تفاصيل الفرصة (ومنها التقديم).
 * الفرص لسه مش مربوطة بالمنشورات في الباك إند، فالبطاقة من Fake ولازم العقد يضيف `opportunity_id`.
 */
data class FeedOpportunityCard(
    val id: String,
    val opportunityId: String,
    val companyName: String,
    val companyInitial: String,
    val title: String,
    val summary: String
)
