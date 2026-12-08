package com.example.alumni_connect_ai_redesign.core.common

/** مصدر الوقت. بنحقنه عشان صلاحية التوكن تتجرب في الاختبارات بوقت ثابت. */
interface AppClock {
    fun nowEpochSeconds(): Long
}

class SystemAppClock : AppClock {
    override fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1_000L
}
