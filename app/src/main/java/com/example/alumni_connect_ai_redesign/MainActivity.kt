package com.example.alumni_connect_ai_redesign

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * النشاط الوحيد في التطبيق.
 *
 * الثيم والتعريب والتنقّل كلهم في [AlumniConnectApp]، عشان يكون مصدراً واحداً
 * للحقيقة ويسهل اختبارهم كـ Composable مستقل.
 *
 * [enableEdgeToEdge] بتخلي تدرّج شاشة البداية يمتد ورا شريط الحالة زي إطار التصميم.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlumniConnectApp()
        }
    }
}