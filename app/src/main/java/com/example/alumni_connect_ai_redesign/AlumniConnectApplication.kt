package com.example.alumni_connect_ai_redesign

import android.app.Application
import com.example.alumni_connect_ai_redesign.core.di.AppContainer
import com.example.alumni_connect_ai_redesign.core.di.DefaultAppContainer

/**
 * نقطة بداية التطبيق، ومالك جذر التركيب الوحيد.
 *
 * مش بنعمل أي تهيئة ثقيلة هنا: لا تخزين مشفّر ولا HTTP ولا قراءة ملفات،
 * عشان زمن الإقلاع يفضل قصير والاعتماديات تتبني عند أول استخدام.
 *
 * لازم تكون مسجّلة في AndroidManifest باسم `android:name=".AlumniConnectApplication"`
 * وإلا التطبيق هيفتح بـ Application الافتراضي و`container` مش هيتعمل.
 */
class AlumniConnectApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
