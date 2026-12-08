package com.example.alumni_connect_ai_redesign.domain.model

/**
 * قاعدة "النشر باسم الشركة": الهوية المؤسسية متاحة بس لو الشركة موثّقة ودور المستخدم فيها
 * OWNER أو RECRUITER. الـVIEWER والشركة غير الموثّقة مش بيشوفوها. السيرفر هو المرجع
 * (`get_my_social_actors` بيرجّع `can_publish`)، والقاعدة دي بتمنع الواجهة من عرض غير المسموح.
 */
object ActingAsRules {

    private val publishingRoles = setOf(CompanyRole.OWNER, CompanyRole.RECRUITER)

    fun canActAs(actor: SocialActor): Boolean =
        !actor.isOrganization ||
            (actor.isVerified && actor.canPublish && actor.companyRole in publishingRoles)

    /** خيارات مبدّل الهوية: الحساب الشخصي (أول هوية شخصية) ثم الجهات المسموحة. */
    fun options(actors: List<SocialActor>): List<SocialActor> =
        listOfNotNull(actors.firstOrNull { !it.isOrganization }) +
            actors.filter { it.isOrganization && canActAs(it) }

    /** المبدّل بيظهر بس لو فيه جهة مسموحة غير الحساب الشخصي. */
    fun showSwitch(options: List<SocialActor>): Boolean = options.size > 1

    /** المعرّف اللي بيتبعت للسيرفر: null للحساب الشخصي (الافتراضي)، ومعرّف الجهة للشركة. */
    fun actorIdFor(selected: SocialActor?): String? = selected?.takeIf { it.isOrganization }?.id
}
