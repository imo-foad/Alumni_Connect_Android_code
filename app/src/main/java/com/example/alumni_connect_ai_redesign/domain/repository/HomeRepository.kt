package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.HomeSnapshot

/**
 * عقد قراءة لوحة الخريج (شاشة ٠٧).
 *
 * التحميل واحد لأن التصميم بيرسم الشاشة كوحدة واحدة (كارت الاكتمال +
 * التوصيات + آخر نشاط). لما الباك إند يتوصل، بيتكتب تنفيذ بـ Supabase
 * بنفس التوقيع، والشاشة ما تتغيّرش.
 */
interface HomeRepository {
    suspend fun loadHome(): AppResult<HomeSnapshot>
}
