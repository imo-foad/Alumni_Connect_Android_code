package com.example.alumni_connect_ai_redesign.domain.model

/**
 * حالة الجلسة اللي الواجهة بتستمع لها.
 *
 * [RefreshRequired] معناها: access token انتهى، لكن فيه refresh token لسه صالح،
 * فالجلسة مش ميتة وممنوع تمسحها.
 */
sealed interface SessionState {
    data object SignedOut : SessionState

    data class Authenticated(val tokens: AccountTokens) : SessionState

    /** access token منتهي (أو غير موثوق) مع refresh token صالح للتجديد. */
    data class RefreshRequired(val tokens: AccountTokens) : SessionState
}

/** التوكن الصالح للطلبات المحمية فقط؛ `null` لو مفيش جلسة أو التجديد مطلوب. */
fun SessionState.accessTokenOrNull(): String? =
    (this as? SessionState.Authenticated)?.tokens?.accessToken?.takeIf { it.isNotBlank() }

/** التوكنات المحفوظة لأي حالة فيها جلسة، بما فيها [SessionState.RefreshRequired]. */
fun SessionState.tokensOrNull(): AccountTokens? = when (this) {
    SessionState.SignedOut -> null
    is SessionState.Authenticated -> tokens
    is SessionState.RefreshRequired -> tokens
}
