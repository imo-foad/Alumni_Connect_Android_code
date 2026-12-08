package com.example.alumni_connect_ai_redesign.feature.program.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/**
 * ربط أنواع الدومين بنصوص العرض.
 *
 * الدومين مش بيعرف أي نصوص ولا أي أيقونات؛ التحويل كله هنا في طبقة العرض.
 */

/** اسم نوع البرنامج زي ما بيتكتب تحت اسم الجهة. */
@StringRes
fun ProgramKind.labelRes(): Int = when (this) {
    ProgramKind.TRAINING -> R.string.program_kind_training
    ProgramKind.WORKSHOP -> R.string.program_kind_workshop
    ProgramKind.COURSE -> R.string.program_kind_course
}

/** شارة الحالة في رأس الشاشة (١٥: مسجّل · مقعدك محجوز / ١٦: قائمة انتظار · غير مؤكد). */
@StringRes
fun RegistrationStatus.pillRes(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.string.program_status_registered
    RegistrationStatus.WAITLISTED -> R.string.program_status_waitlisted
    RegistrationStatus.CANCELLED -> R.string.program_status_cancelled
}

/** نغمة الشارة: أخضر للمؤكد، نحاسي لقائمة الانتظار، محايد للملغي. */
fun RegistrationStatus.pillTone(): AppPillTone = when (this) {
    RegistrationStatus.REGISTERED -> AppPillTone.OK
    RegistrationStatus.WAITLISTED -> AppPillTone.WARN
    RegistrationStatus.CANCELLED -> AppPillTone.NEUTRAL
}

/** نص اللافتة اللي تحت الشارة. */
@StringRes
fun RegistrationStatus.bannerRes(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.string.program_banner_registered
    RegistrationStatus.WAITLISTED -> R.string.program_banner_waitlisted
    RegistrationStatus.CANCELLED -> R.string.registration_banner_cancelled
}

/** أيقونة اللافتة: صح للمؤكد، ساعة لقائمة الانتظار، تنبيه للملغي. */
@DrawableRes
fun RegistrationStatus.bannerIcon(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.drawable.ic_check
    RegistrationStatus.WAITLISTED -> R.drawable.ic_clock
    RegistrationStatus.CANCELLED -> R.drawable.ic_alert
}

/** نص الزرار السفلي المعطّل. */
@StringRes
fun RegistrationStatus.actionRes(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.string.program_action_registered
    RegistrationStatus.WAITLISTED -> R.string.program_action_waitlisted
    RegistrationStatus.CANCELLED -> R.string.program_action_cancelled
}
