package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.EmailVerification
import com.example.alumni_connect_ai_redesign.domain.model.RegisterRequest
import com.example.alumni_connect_ai_redesign.domain.model.ResendOutcome

/**
 * عقد المصادقة.
 *
 * الشاشات والـ ViewModels بتتعامل مع العقد ده بس. التنفيذ الحالي
 * [com.example.alumni_connect_ai_redesign.data.repository.FakeAuthRepository]
 * في الذاكرة، والتنفيذ الحقيقي (Supabase Auth) هيكتب فوق نفس العقد.
 *
 * [register] بيرجّع `Unit` مش توكن، لأن الحساب بعد الإنشاء محتاج تأكيد بريد
 * الأول (شاشتا ٠٥ و٠٦)، فمفيش جلسة تتفتح في الخطوة دي.
 */
interface AuthRepository {
    /** تسجيل الدخول ببريد/هاتف وكلمة مرور. */
    suspend fun signIn(identifier: String, password: String): AppResult<AccountTokens>

    /** إنشاء حساب جديد — بينجح يعني "اتبعت بريد التأكيد". */
    suspend fun register(request: RegisterRequest): AppResult<Unit>

    /**
     * إعادة إرسال رسالة تأكيد على تسجيل لسه معلّق.
     *
     * نفس طلب التسجيل بـ`resend_confirmation=true`، فالخادم بيرجّع نفس الحساب
     * المعلّق مش حساب جديد، والمهلة اللي بيحددها بترجع في [ResendOutcome].
     */
    suspend fun resendRegistrationConfirmation(request: RegisterRequest): AppResult<ResendOutcome> =
        resendVerificationEmail(request.email)

    /**
     * فحص حالة تأكيد البريد — شاشة ٠٥ بتناديها لما المستخدم يضغط
     * "رجعت من البريد · تحقّق من الحالة".
     */
    suspend fun checkEmailVerification(email: String): AppResult<EmailVerification>

    /**
     * إعادة إرسال رسالة التأكيد — بترجع المهلة اللي حددها الخادم
     * والمحاولات المتبقية، مش مجرد نجاح/فشل.
     */
    suspend fun resendVerificationEmail(email: String): AppResult<ResendOutcome>
}
