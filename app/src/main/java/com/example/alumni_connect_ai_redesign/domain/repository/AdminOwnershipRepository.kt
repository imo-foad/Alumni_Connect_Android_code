package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipKind
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipReceipt
import com.example.alumni_connect_ai_redesign.domain.model.OwnershipTransferDraft

/** نقل مالك الشركة ونقل منشئها (٥٧): عمليتان مستقلتان. */
interface AdminOwnershipRepository {
    suspend fun transfer(kind: OwnershipKind, draft: OwnershipTransferDraft): AppResult<OwnershipReceipt>
}
