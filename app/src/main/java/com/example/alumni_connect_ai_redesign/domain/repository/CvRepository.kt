package com.example.alumni_connect_ai_redesign.domain.repository

import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.CvFile
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionDecision
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionSet

/**
 * عقد السيرة الذاتية (الإطاران ٢١ و٢٢).
 *
 * كل عملية بتكتب (رفع، تحليل، قبول/رفض اقتراح، تأكيد مراجعة) أمر بيرجّع
 * الحالة الجديدة من السيرفر، عشان الشاشة تتحدّث من الرد نفسه.
 */
interface CvRepository {

    suspend fun loadFiles(): AppResult<List<CvFile>>

    /** رفع ملف جديد — بيرجّع القائمة بعد الرفع. */
    suspend fun uploadCv(fileName: String, sizeKb: Int, source: String? = null): AppResult<List<CvFile>>

    /**
     * استبدال ملف موجود بملف تاني اختاره المستخدم — بيرجّع القائمة بعد
     * الاستبدال، والملف بيرجع "لم تُحلَّل" لأن محتواه اتغيّر.
     */
    suspend fun replaceCv(
        cvId: String,
        fileName: String,
        sizeKb: Int,
        source: String? = null
    ): AppResult<List<CvFile>>

    /** حذف ملف — بيرجّع القائمة بعد الحذف. */
    suspend fun deleteCv(cvId: String): AppResult<List<CvFile>>

    /** تحليل سيرة — بيرجّع معرّف الملف بعد ما بقى محلَّل. */
    suspend fun analyzeCv(cvId: String): AppResult<String>

    suspend fun loadSuggestions(cvId: String): AppResult<CvSuggestionSet>

    /** قرار على اقتراح واحد — بيرجّع المجموعة بعد التحديث. */
    suspend fun decideSuggestion(
        cvId: String,
        suggestionId: String,
        decision: CvSuggestionDecision
    ): AppResult<CvSuggestionSet>

    /** تأكيد المراجعة — بيرجّع عدد العناصر اللي اتقبلت. */
    suspend fun confirmReview(cvId: String): AppResult<Int>

    /**
     * تعديل حقول اقتراح قبل التأكيد (جولة ٣٤) — بيرجّع المجموعة بعد التعديل.
     * التعديل بيتبعت مع "تأكيد المراجعة" جوّه payload القرار. الافتراضي "مش متاح".
     */
    suspend fun editSuggestion(
        cvId: String,
        suggestionId: String,
        fields: CvSuggestionFields
    ): AppResult<CvSuggestionSet> = AppResult.Failure(AppError.NotFound("cv_file_unavailable"))

    /**
     * رابط مؤقت (٥ دقايق) لفتح الملف من التخزين الخاص. الافتراضي "مش متاح" (المسار المحاكى
     * مفيهوش ملف حقيقي).
     */
    suspend fun signedFileUrl(cvId: String): AppResult<String> =
        AppResult.Failure(AppError.NotFound("cv_file_unavailable"))
}
