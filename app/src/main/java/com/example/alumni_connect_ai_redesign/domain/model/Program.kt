package com.example.alumni_connect_ai_redesign.domain.model

/** نوع البرنامج زي ما المستند بيكتبه تحت اسم الجهة ("برنامج تدريبي"). */
enum class ProgramKind { TRAINING, WORKSHOP, COURSE }

/** حالة تسجيل المستخدم في البرنامج (الإطاران ١٥ و١٦). */
enum class RegistrationStatus { REGISTERED, WAITLISTED, CANCELLED }

/** عنوان حدث في سجل التسجيل — نوع مش نص، عشان الدومين يفضل مستقل عن اللغة. */
enum class RegistrationEventTitle { CONFIRMED, WAITLISTED, CANCELLED }

/** سطر شرح حدث في سجل التسجيل. */
enum class RegistrationEventBody { SEAT_RESERVED, AWAITING_CONFIRMATION, CANCELLED_BY_USER }

/** حدث في سجل التسجيل، مع سطر شرح اختياري زي المستند (١٧ و١٨). */
data class RegistrationEvent(
    val titleRes: RegistrationEventTitle,
    val bodyRes: RegistrationEventBody,
    val at: AppInstant
)

/**
 * برنامج تدريبي كامل — بيانات الإطارين ١٥ و١٦.
 *
 * [seatsNote] و[skills] نصوص جاهزة من البيانات (زي ما المستند بيعرضها)،
 * و[date] نوع دومين ([AppInstant]) مش نص ولا مللي ثانية خام.
 */
data class Program(
    val id: String,
    val title: String,
    val organizationName: String,
    val organizationShortName: String,
    val organizationInitial: String,
    val kind: ProgramKind,
    val date: AppInstant,
    val place: String,
    /** الاسم المختصر اللي بيتكتب في كارت تسجيلي (١٧ و١٨): `Online`. */
    val modeShort: String,
    val seatsNote: String,
    val seatsConfirmed: Boolean,
    val skills: List<String>
)

/** تفاصيل البرنامج مع تسجيل المستخدم فيه. */
data class ProgramDetail(
    val program: Program,
    val status: RegistrationStatus,
    val registrationId: String?
)

/** تسجيل واحد بسجله (الإطاران ١٧ و١٨). */
data class ProgramRegistration(
    val id: String,
    val program: Program,
    val status: RegistrationStatus,
    val events: List<RegistrationEvent>,
    val canCancel: Boolean
)
