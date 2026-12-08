package com.example.alumni_connect_ai_redesign.core.localization

import androidx.compose.runtime.Composable
import com.example.alumni_connect_ai_redesign.R
import com.example.alumni_connect_ai_redesign.domain.model.ActivityStatus
import com.example.alumni_connect_ai_redesign.domain.model.CompletionItem
import com.example.alumni_connect_ai_redesign.domain.model.IdentityKind
import com.example.alumni_connect_ai_redesign.domain.model.IdentityNote
import com.example.alumni_connect_ai_redesign.domain.model.IdentityPermission
import com.example.alumni_connect_ai_redesign.domain.model.ProgramKind
import com.example.alumni_connect_ai_redesign.domain.model.RecommendationKind

/**
 * ترجمة قيم الدومين لنصوص معروضة.
 *
 * الدومين بيحمل أنواع (مش نصوص) عشان يفضل مستقل عن اللغة، والتحويل هنا في
 * مكان واحد بدل ما كل شاشة تكتب `when` بنفسها.
 */
@Composable
fun identityKindLabel(kind: IdentityKind): String = appString(
    when (kind) {
        IdentityKind.GRADUATE -> R.string.identity_kind_graduate
        IdentityKind.STUDENT -> R.string.identity_kind_student
        IdentityKind.FACULTY -> R.string.identity_kind_faculty
        IdentityKind.COMPANY -> R.string.identity_kind_company
        IdentityKind.ADMIN -> R.string.identity_kind_admin
    }
)

@Composable
fun identityPermissionLabel(permission: IdentityPermission): String = appString(
    when (permission) {
        IdentityPermission.VIEW_OPPORTUNITIES -> R.string.perm_view_opportunities
        IdentityPermission.APPLY -> R.string.perm_apply
        IdentityPermission.RECOMMENDATIONS -> R.string.perm_recommendations
        IdentityPermission.TRAINING -> R.string.perm_training
    }
)

@Composable
fun identityNoteLabel(note: IdentityNote): String = appString(
    when (note) {
        IdentityNote.NO_NEW_ACCOUNT -> R.string.identity_note_no_new_account
    }
)

@Composable
fun completionItemLabel(item: CompletionItem): String = appString(
    when (item) {
        CompletionItem.PROJECT -> R.string.completion_item_project
        CompletionItem.CERTIFICATE -> R.string.completion_item_certificate
        CompletionItem.SKILL -> R.string.completion_item_skill
        CompletionItem.PHOTO -> R.string.completion_item_photo
    }
)

@Composable
fun recommendationKindLabel(kind: RecommendationKind): String = appString(
    when (kind) {
        RecommendationKind.JOB -> R.string.recommendation_kind_job
        RecommendationKind.TRAINING_PROGRAM -> R.string.recommendation_kind_training_program
        RecommendationKind.TRAINING -> R.string.recommendation_kind_training
    }
)

@Composable
fun activityStatusLabel(status: ActivityStatus): String = appString(
    when (status) {
        ActivityStatus.UNDER_REVIEW -> R.string.activity_status_under_review
        ActivityStatus.ACCEPTED -> R.string.activity_status_accepted
        ActivityStatus.REJECTED -> R.string.activity_status_rejected
    }
)

/** اسم نوع البرنامج — بيتستخدم في شاشة الرؤى وفي أي مكان بيعرض برنامج مختصر. */
@Composable
fun programKindLabel(kind: ProgramKind): String = appString(
    when (kind) {
        ProgramKind.TRAINING -> R.string.program_kind_training
        ProgramKind.WORKSHOP -> R.string.program_kind_workshop
        ProgramKind.COURSE -> R.string.program_kind_course
    }
)
