package com.example.alumni_connect_ai_redesign.domain.model

/**
 * لحظة زمنية في الدومين.
 *
 * السبب: الشكل اللي جاي من الشبكة نص ISO-8601، والتنسيق بيتحصل في طبقة العرض
 * بس. الدومين بيمسك القيمة في نوع واحد ([epochMillis]) بدل نص حر، فأي تغيير
 * في صيغة الباك إند بيقف عند الـ mapper.
 */
@JvmInline
value class AppInstant(val epochMillis: Long)
