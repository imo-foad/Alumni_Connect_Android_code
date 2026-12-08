package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.core.localization.AppLanguage
import com.example.alumni_connect_ai_redesign.core.localization.LanguagePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** تفضيل لغة في الذاكرة — بديل الـ SharedPreferences في اختبارات الوحدة. */
class FakeLanguagePreferences(initial: AppLanguage? = null) : LanguagePreferences {

    private val mutable = MutableStateFlow(initial)
    override val language: StateFlow<AppLanguage?> = mutable.asStateFlow()

    var setCount: Int = 0
        private set

    override fun setLanguage(language: AppLanguage?) {
        setCount += 1
        mutable.value = language
    }
}
