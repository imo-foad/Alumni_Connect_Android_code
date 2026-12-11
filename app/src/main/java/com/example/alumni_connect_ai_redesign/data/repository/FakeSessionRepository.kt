package com.example.alumni_connect_ai_redesign.data.repository

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import com.example.alumni_connect_ai_redesign.domain.model.AccountTokens
import com.example.alumni_connect_ai_redesign.domain.model.SessionState
import com.example.alumni_connect_ai_redesign.domain.model.accessTokenOrNull
import com.example.alumni_connect_ai_redesign.domain.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * تنفيذ مؤقت للجلسة في الذاكرة — بيسمح ببناء الشاشات والتنقّل كاملين قبل وجود
 * الباك إند، وبيتحوّل لتنفيذ حقيقي (تخزين مشفّر) بتغيير سطر واحد في
 * `DefaultAppContainer`.
 *
 * - [startSignedIn] = `false`: التطبيق بيفتح على تسجيل الدخول (الحالة الحقيقية
 *   لأي مستخدم جديد). خلّيها `true` عشان تجرّب مسار "فيه جلسة" والانتقال للمجتمع.
 * - التوكنات هنا وهمية ومش بتتبعت لأي خادم، ومفيش أي كتابة على الجهاز.
 */
class FakeSessionRepository(
    private val dispatchers: AppDispatchers,
    startSignedIn: Boolean = false
) : SessionRepository {

    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<SessionState>(SessionState.SignedOut)
    override val state: StateFlow<SessionState> = mutableState.asStateFlow()

    private var persisted: AccountTokens? = if (startSignedIn) DEMO_TOKENS else null

    override suspend fun restore() {
        withContext(dispatchers.io) {
            mutex.withLock {
                val tokens = persisted
                mutableState.value = if (tokens == null) {
                    SessionState.SignedOut
                } else {
                    SessionState.Authenticated(tokens)
                }
            }
        }
    }

    override suspend fun save(tokens: AccountTokens) {
        withContext(dispatchers.io) {
            mutex.withLock {
                persisted = tokens
                mutableState.value = SessionState.Authenticated(tokens)
            }
        }
    }

    override suspend fun clear() {
        withContext(dispatchers.io) {
            mutex.withLock {
                persisted = null
                mutableState.value = SessionState.SignedOut
            }
        }
    }

    override suspend fun currentAccessToken(): String? = withContext(dispatchers.io) {
        mutex.withLock {
            mutableState.value.accessTokenOrNull()
        }
    }

    private companion object {
        /** توكن وهمي للتجربة فقط. */
        val DEMO_TOKENS = AccountTokens(
            accessToken = "fake-access-token",
            refreshToken = "fake-refresh-token",
            expiresAtEpochSeconds = null
        )
    }
}
