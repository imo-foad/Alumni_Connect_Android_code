package com.example.alumni_connect_ai_redesign.feature.splash.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import com.example.alumni_connect_ai_redesign.feature.splash.domain.SplashDestination
import com.example.alumni_connect_ai_redesign.feature.splash.domain.resolveStartDestination
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** المرحلة الحالية من تجهيز التطبيق — مفيدة للاختبارات وللتشخيص. */
enum class SplashStage {
    /** لسه ما بدأش. */
    IDLE,

    /** بيقرأ الجلسة المحفوظة. */
    RESTORING_SESSION,

    /** خلص القرار ومستني أقل مدة عرض تخلص. */
    PREPARING,

    /** جاهز للانتقال. */
    READY
}

/**
 * حالة شاشة البداية اللي الواجهة بترسمها.
 *
 * [progress] من ٠ لـ ١ وبتغذّي شريط التقدم، و[destination] بتبقى غير `null` لما
 * القرار يخلص — وقتها بس الشاشة بتنقّل. مفيش أي قرار تنقّل مخزّن في الـ Composable.
 */
data class SplashUiState(
    val stage: SplashStage = SplashStage.IDLE,
    val progress: Float = 0f,
    val destination: SplashDestination? = null
)

/**
 * ViewModel شاشة البداية — بتعمل شغلها الحقيقي، مش مجرد عرض:
 *
 * 1. تقرأ الجلسة المحفوظة من [SessionRepository] (عملية IO، مش على الـ main thread).
 * 2. تقرر الوجهة بقاعدة [resolveStartDestination].
 * 3. تضمن إن الشاشة تفضل ظاهرة مدة لا تقل عن [minDisplayMillis] — عشان ما يحصلش
 *    "وميض" لو قراءة الجلسة رجعت في ٢٠ مللي.
 *
 * الخطوتان ٢ و٣ بيشتغلوا بالتوازي، فالزمن الكلي = الأطول بينهم، مش مجموعهما.
 *
 * الأخطاء: أي فشل في قراءة الجلسة (تخزين تالف مثلاً) بيتعامل معاه كـ "مفيش جلسة"
 * والوجهة تبقى تسجيل الدخول — المستخدم ما يتقفلش برّه التطبيق بسبب بيانات قديمة.
 */
class SplashViewModel(
    private val sessionRepository: SessionRepository,
    private val minDisplayMillis: Long = MIN_DISPLAY_MILLIS
) : ViewModel() {

    private val mutableState = MutableStateFlow(SplashUiState())
    val state: StateFlow<SplashUiState> = mutableState.asStateFlow()

    private var started = false

    /**
     * بتتنادى مرة واحدة من الشاشة. التكرار آمن: إعادة إنشاء الـ ViewModel بعد
     * تدوير الشاشة بتبدأ من الأول، لكن نفس النسخة ما بتعيدش الشغل مرتين.
     */
    fun start() {
        if (started) return
        started = true

        viewModelScope.launch {
            mutableState.update {
                it.copy(stage = SplashStage.RESTORING_SESSION, progress = START_PROGRESS)
            }

            val minimumVisible = async { delay(minDisplayMillis) }
            val destination = async { decideDestination() }

            minimumVisible.await()
            val resolved = destination.await()

            mutableState.update {
                it.copy(
                    stage = SplashStage.READY,
                    progress = 1f,
                    destination = resolved
                )
            }
        }
    }

    private suspend fun decideDestination(): SplashDestination = try {
        sessionRepository.restore()
        mutableState.update { it.copy(stage = SplashStage.PREPARING, progress = PREPARING_PROGRESS) }
        resolveStartDestination(sessionRepository.state.value)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (storageFailure: Exception) {
        // جلسة غير مقروءة = مفيش جلسة. التنفيذ الحقيقي هيمسح البيانات التالفة هنا.
        SplashDestination.SIGN_IN
    }

    companion object {
        /** أقل مدة عرض لشاشة البداية — منعاً للوميض عند الإقلاع السريع. */
        const val MIN_DISPLAY_MILLIS: Long = 1_200L

        private const val START_PROGRESS = 0.15f
        private const val PREPARING_PROGRESS = 0.75f
    }
}
