package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.Identity

/**
 * عقد شاشة الهويات (الإطارين ٠٨ و٠٩).
 *
 * [activateIdentity] مش مرسومة كزر في المستند، لكن الشاشة بتعرض هوية نشطة
 * وهويات موثّقة غير مفعّلة — فالتنقّل بينهم هو الفعل الطبيعي للشاشة،
 * والصلاحيات نفسها مش بتتغيّر من هنا (المستند بينص على كده).
 */
interface IdentityRepository {
    suspend fun loadIdentities(): AppResult<List<Identity>>

    suspend fun activateIdentity(identityId: String): AppResult<List<Identity>>
}
