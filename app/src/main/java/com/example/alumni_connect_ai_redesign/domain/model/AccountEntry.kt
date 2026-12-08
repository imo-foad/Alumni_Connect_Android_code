package com.example.alumni_connect_ai_redesign.domain.model

/**
 * هويات الحساب بعد الدخول. [defaultIdentityId] هي الهوية اللي الحساب بيشتغل بيها (النشطة)؛
 * ممكن تكون null لو الحساب لسه ما اختارش.
 */
data class AccountIdentities(
    val identities: List<Identity>,
    val defaultIdentityId: String?
) {
    val defaultIdentity: Identity?
        get() = identities.firstOrNull { it.id == defaultIdentityId }
}

/** وجهة ما بعد الدخول، محسوبة من هويات الحساب بس — مفيش دور مكتوب في أي شاشة. */
sealed class EntryDestination {
    /** هوية واحدة بس: على طول لصفحتها الرئيسية. */
    data class Home(val kind: IdentityKind) : EntryDestination()

    /** أكتر من هوية (أو ولا واحدة): شاشة الهويات تختار/تعرض الحالة الفاضية. */
    data object ChooseIdentity : EntryDestination()
}

/** قاعدة نقية: هوية واحدة → صفحتها، غير كده → شاشة الهويات. */
object EntryRules {
    fun resolve(account: AccountIdentities): EntryDestination =
        account.identities.singleOrNull()
            ?.let { EntryDestination.Home(it.kind) }
            ?: EntryDestination.ChooseIdentity
}
