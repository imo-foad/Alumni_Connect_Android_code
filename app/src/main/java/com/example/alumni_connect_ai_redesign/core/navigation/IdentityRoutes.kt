package com.example.alumni_connect_ai_redesign.core.navigation

import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind

/** الصفحة الرئيسية لكل نوع هوية — المكان الوحيد اللي بيربط الدور بالمسار بعد الدخول. */
fun IdentityKind.homeRoute(): String = when (this) {
    IdentityKind.GRADUATE -> AppRoutes.MAIN
    IdentityKind.STUDENT -> AppRoutes.STUDENT_DASHBOARD
    IdentityKind.FACULTY -> AppRoutes.DASHBOARD_FACULTY
    IdentityKind.COMPANY -> AppRoutes.COMPANY_DASHBOARD
    IdentityKind.ADMIN -> AppRoutes.ADMIN_DASHBOARD
}
