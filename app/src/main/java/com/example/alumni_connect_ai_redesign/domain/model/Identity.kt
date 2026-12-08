package com.example.alumni_connect_ai_redesign.domain.model

/** نوع الهوية الموثّقة — بيحدّد العنوان اللي بيتعرض والصلاحيات. */
enum class IdentityKind { GRADUATE, STUDENT, FACULTY, COMPANY, ADMIN }

/**
 * صلاحية مرتبطة بالهوية.
 *
 * التصميم بيقول إن الصلاحيات "تحدّدها المنصة حسب توثيق الهوية، ولا تُختار
 * يدويًا"، فالنوع هنا للعرض بس — الشاشة بتقرأها ومش بتعدّلها.
 */
enum class IdentityPermission { VIEW_OPPORTUNITIES, APPLY, RECOMMENDATIONS, TRAINING }

/** ملاحظة على هوية غير مفعّلة (زي "لا حاجة لحساب جديد" في المستند). */
enum class IdentityNote { NO_NEW_ACCOUNT }

/**
 * هوية موثّقة مرتبطة بالحساب.
 *
 * [isActive] هي الهوية اللي الحساب بيعمل بيها دلوقتي — المستند بيرسم هوية
 * واحدة نشطة ("الحالية") والتانية موثّقة بس غير مفعّلة.
 */
data class Identity(
    val id: String,
    val kind: IdentityKind,
    val program: String,
    val verifiedAtEpochMillis: Long,
    val isActive: Boolean,
    val permissions: List<IdentityPermission> = emptyList(),
    val note: IdentityNote? = null,
    val avatarInitial: String = "",
    /** لون خلفية الصورة الرمزية (ARGB) لو التصميم بيدّي لون مخصص. */
    val avatarTint: Long? = null
)
