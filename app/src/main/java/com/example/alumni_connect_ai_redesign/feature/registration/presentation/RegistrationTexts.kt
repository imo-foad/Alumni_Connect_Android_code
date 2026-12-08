package com.example.alumni_connect_ai_redesign.feature.registration.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.core.designsystem.component.AppPillTone
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventBody
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationEventTitle
import com.example.alumni_connect_ai_redesign.domain.model.RegistrationStatus

/** نصوص شاشتَي تسجيلي (١٧ و١٨) — الدومين مفيهوش نصوص ولا أيقونات. */

/** شارة الحالة القصيرة اللي جنب اسم البرنامج: مسجّل / انتظار / ملغي. */
@StringRes
fun RegistrationStatus.shortPillRes(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.string.registration_status_registered
    RegistrationStatus.WAITLISTED -> R.string.registration_status_waitlisted
    RegistrationStatus.CANCELLED -> R.string.registration_status_cancelled
}

/** نغمة الشارة القصيرة. */
fun RegistrationStatus.shortPillTone(): AppPillTone = when (this) {
    RegistrationStatus.REGISTERED -> AppPillTone.OK
    RegistrationStatus.WAITLISTED -> AppPillTone.WARN
    RegistrationStatus.CANCELLED -> AppPillTone.NEUTRAL
}

/** لافتة الشاشة. */
@StringRes
fun RegistrationStatus.registrationBannerRes(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.string.registration_banner_registered
    RegistrationStatus.WAITLISTED -> R.string.registration_banner_waitlisted
    RegistrationStatus.CANCELLED -> R.string.registration_banner_cancelled
}

/** أيقونة اللافتة. */
@DrawableRes
fun RegistrationStatus.registrationBannerIcon(): Int = when (this) {
    RegistrationStatus.REGISTERED -> R.drawable.ic_check
    RegistrationStatus.WAITLISTED -> R.drawable.ic_clock
    RegistrationStatus.CANCELLED -> R.drawable.ic_alert
}

/** عنوان حدث في السجل. */
@StringRes
fun RegistrationEventTitle.labelRes(): Int = when (this) {
    RegistrationEventTitle.CONFIRMED -> R.string.registration_event_confirmed
    RegistrationEventTitle.WAITLISTED -> R.string.registration_event_waitlisted
    RegistrationEventTitle.CANCELLED -> R.string.registration_event_cancelled
}

/** سطر شرح الحدث. */
@StringRes
fun RegistrationEventBody.textRes(): Int = when (this) {
    RegistrationEventBody.SEAT_RESERVED -> R.string.registration_body_seat_reserved
    RegistrationEventBody.AWAITING_CONFIRMATION -> R.string.registration_body_awaiting_confirmation
    RegistrationEventBody.CANCELLED_BY_USER -> R.string.registration_body_cancelled_by_user
}
