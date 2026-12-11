package com.example.alumni_connect_ai_redesign.data.session

import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest

/**
 * آخر تسجيل لسه مستني تأكيد البريد — في الذاكرة بس.
 *
 * الغرض: شاشة "افتح بريدك وأكّد حسابك" تدخّل الحساب على طول بعد ما المستخدم
 * يفتح الرابط، من غير ما يكتب الإيميل والباسورد تاني.
 *
 * مفيش أي كتابة على القرص ولا في التخزين المشفّر: الكائن ده بيعيش مع عملية
 * التطبيق، وبينمسح أول ما الدخول ينجح.
 */
class PendingRegistrationStore {

    private var pending: RegisterRequest? = null

    /** يحفظ بيانات التسجيل بعد رد 202 من الخادم. */
    fun remember(request: RegisterRequest) {
        pending = request
    }

    /** بيانات التسجيل المعلّق لنفس البريد، أو `null` لو مفيش. */
    fun pendingFor(email: String): RegisterRequest? {
        val stored = pending ?: return null
        return stored.takeIf { it.email.trim().equals(email.trim(), ignoreCase = true) }
    }

    /** بعد الدخول الناجح — الباسورد ميفضلش في الذاكرة. */
    fun clear() {
        pending = null
    }
}
