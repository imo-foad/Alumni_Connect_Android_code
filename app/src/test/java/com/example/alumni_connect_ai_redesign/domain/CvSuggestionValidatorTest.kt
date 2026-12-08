package com.example.alumni_connect_ai_redesign.domain

import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionFields
import com.example.alumni_connect_ai_redesign.domain.model.CvSuggestionType
import com.example.alumni_connect_ai_redesign.domain.validation.CvFieldError
import com.example.alumni_connect_ai_redesign.domain.validation.CvSuggestionValidator
import com.example.alumni_connect_ai_redesign.testkit.TerminalReport
import org.junit.Test

/** تحقق حقول محرّر اقتراحات السيرة (جولة ٣٤ب). */
class CvSuggestionValidatorTest {

    private val feature = "CvSuggestionValidator"

    @Test
    fun normalizeTrimsConvertsArabicDigitsAndDropsBlanks() {
        val normalized = CvSuggestionValidator.normalize(
            CvSuggestionFields(company = "  Nile Labs  ", startDate = "٢٠٢٤-٠١-٠١", endDate = "   ")
        )
        TerminalReport.expectEquals(feature, "Nile Labs", normalized.company)
        TerminalReport.expectEquals(feature, "2024-01-01", normalized.startDate)
        TerminalReport.expectEquals(feature, null, normalized.endDate)
        TerminalReport.step(feature, "normalize")
    }

    @Test
    fun experienceNeedsCompanyTitleStartAndEndUnlessCurrent() {
        val base = CvSuggestionFields(
            title = "Intern",
            company = "Co",
            startDate = "2024-01-01",
            endDate = "2024-08-31"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base).isEmpty(),
            "a complete experience passes"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(company = null))
                .contains(CvFieldError.COMPANY_REQUIRED),
            "company is required"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = null))
                .contains(CvFieldError.END_REQUIRED),
            "end is required unless current"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = null, isCurrent = true)).isEmpty(),
            "a current job needs no end date"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, base.copy(endDate = "2023-12-31"))
                .contains(CvFieldError.END_BEFORE_START),
            "end before start"
        )
        TerminalReport.step(feature, "experience rules")
    }

    @Test
    fun datesFollowTheRealCalendar() {
        val bad = CvSuggestionFields(title = "x", company = "y", startDate = "2023-02-29", endDate = "2024-01-01")
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, bad).contains(CvFieldError.START_INVALID),
            "Feb 29 on a non-leap year is invalid"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(
                CvSuggestionType.EXPERIENCE,
                bad.copy(startDate = "2024-02-29", endDate = "2024-12-31")
            ).isEmpty(),
            "Feb 29 on a leap year passes"
        )
        TerminalReport.step(feature, "calendar")
    }

    @Test
    fun credentialNeedsATitleAndAValidOptionalIssueDate() {
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.CERTIFICATION, CvSuggestionFields())
                .contains(CvFieldError.TITLE_REQUIRED),
            "title is required"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(CvSuggestionType.COURSE, CvSuggestionFields(title = "P", issueDate = "2024-13-01"))
                .contains(CvFieldError.ISSUE_DATE_INVALID),
            "month 13 is invalid"
        )
        TerminalReport.expectTrue(
            feature,
            CvSuggestionValidator.validate(
                CvSuggestionType.CERTIFICATION,
                CvSuggestionFields(title = "AWS", issueDate = "2024-01-31")
            ).isEmpty(),
            "a complete credential passes"
        )
        TerminalReport.step(feature, "credential rules")
    }
}
