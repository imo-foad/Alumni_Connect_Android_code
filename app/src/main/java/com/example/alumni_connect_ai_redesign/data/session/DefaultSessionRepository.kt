package com.example.alumni_connect_ai_redesign.data.session

import com.example.alumni_connect_ai_redesign.core.common.AppClock
import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.core.security.SecureStorageException
import com.example.alumni_connect_ai_redesign.core.security.TokenStore
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.domain.model.TokenExpiry
import com.example.alumni_connect_ai_redesign.domain.model.tokensOrNull
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * الجلسة الحقيقية: تخزين مشفّر + تجديد تلقائي.
 *
 * - التجديد single-flight: [Mutex] واحد، ولو نداءين طلبوا توكن منتهي مع بعض
 *   بيحصل تجديد واحد والتاني بياخد النتيجة.
 * - نجاح التجديد بيبدّل زوج التوكنات كله.
 * - رفض نهائي (Unauthorized، أو Forbidden `ACCOUNT_UNAVAILABLE`) = مسح الجلسة.
 * - خطأ شبكة أو سيرفر = الزوج المخزّن يفضل، والحالة `RefreshRequired`.
 * - تسجيل الخروج محلي فقط: مفيش نداء سيرفر.
 * - [onCleared] بيتنادى بعد أي مسح (عشان كاش الهويات يتصفّر).
 */
class DefaultSessionRepository(
    private val store: TokenStore,
    private val clock: AppClock,
    private val refresher: TokenRefresher,
    private val dispatchers: AppDispatchers,
    private val onCleared: () -> Unit = {}
) : SessionRepository {

    private val mutableState = MutableStateFlow<SessionState>(SessionState.SignedOut)
    override val state: StateFlow<SessionState> = mutableState.asStateFlow()

    private val lock = Mutex()

    override suspend fun restore() {
        lock.withLock {
            val stored = try {
                withContext(dispatchers.io) { store.read() }
            } catch (failure: Exception) {
                // جلسة غير مقروءة = مفيش جلسة.
                clearLocked()
                return
            }
            if (stored == null) {
                mutableState.value = SessionState.SignedOut
                return
            }
            if (stored.expiryState(clock.nowEpochSeconds()) == TokenExpiry.EXPIRED) {
                refreshLocked(stored)
            } else {
                mutableState.value = SessionState.Authenticated(stored)
            }
        }
    }

    override suspend fun save(tokens: AccountTokens) {
        lock.withLock {
            // لو الكتابة فشلت بيطلع SecureStorageException والحالة ما بتتغيّرش.
            withContext(dispatchers.io) { store.write(tokens) }
            mutableState.value = SessionState.Authenticated(tokens)
        }
    }

    override suspend fun clear() {
        lock.withLock { clearLocked() }
    }

    override suspend fun currentAccessToken(): String? {
        usableToken()?.let { return it }
        return lock.withLock {
            // نداء تاني ممكن يكون جدّد وإحنا مستنيين الـ lock.
            usableToken() ?: mutableState.value.tokensOrNull()?.let { refreshLocked(it)?.accessToken }
        }
    }

    private fun usableToken(): String? {
        val current = mutableState.value as? SessionState.Authenticated ?: return null
        if (current.tokens.expiryState(clock.nowEpochSeconds()) == TokenExpiry.EXPIRED) return null
        return current.tokens.accessToken.takeIf { it.isNotBlank() }
    }

    private suspend fun refreshLocked(stale: AccountTokens): AccountTokens? {
        val refreshToken = stale.refreshToken?.takeIf { it.isNotBlank() }
        if (refreshToken == null) {
            clearLocked()
            return null
        }
        return when (val result = refresher.refresh(refreshToken)) {
            is AppResult.Success -> {
                val fresh = result.value
                try {
                    withContext(dispatchers.io) { store.write(fresh) }
                } catch (failure: SecureStorageException) {
                    // الزوج القديم اتحرق على السيرفر، فبنكمّل بالجديد في الذاكرة بس.
                }
                mutableState.value = SessionState.Authenticated(fresh)
                fresh
            }

            is AppResult.Failure -> {
                if (isFinalRejection(result.error)) {
                    clearLocked()
                } else {
                    mutableState.value = SessionState.RefreshRequired(stale)
                }
                null
            }
        }
    }

    private fun isFinalRejection(error: AppError): Boolean =
        error == AppError.Unauthorized ||
            (error is AppError.Forbidden && error.code == ACCOUNT_UNAVAILABLE)

    private suspend fun clearLocked() {
        try {
            withContext(dispatchers.io) { store.clear() }
        } catch (failure: Exception) {
            // المسح من الذاكرة كفاية؛ الجلسة مش هتتقرا تاني.
        }
        mutableState.value = SessionState.SignedOut
        onCleared()
    }

    private companion object {
        const val ACCOUNT_UNAVAILABLE = "ACCOUNT_UNAVAILABLE"
    }
}
