#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round34c — تعديل فاضي من غير نداء شبكة، وتصحيح تاريخ اختبار الكبيسة.

الاختبارين اللي وقعوا ليهم سببين مختلفين:

1) RealCvRepositoryTest > editSuggestionValidatesInput
   جولة ٣٤ب نقلت التحقق بعد fetchSuggestions (لأن النوع بيتعرف من الصف)، فبقى
   تعديل فاضي بيروح للشبكة الأول. الاختبار (من ٣٤أ) بيتوقع رفض فوري من غير أي
   طلب — زي رفض الملفات الغلط قبل الرفع. الحل: تعديل من غير أي قيمة بيترفض قبل
   النداء، والباقي بيتحقق بعد ما نعرف النوع.

2) CvSuggestionValidatorTest > datesFollowTheRealCalendar
   ده غلط في بيانات الاختبار نفسه: الحالة التانية بتغيّر البداية لـ 2024-02-29
   وبتسيب النهاية 2024-01-01 — يعني النهاية قبل البداية، فالمدقق بيرجّع
   END_BEFORE_START عن حق والمجموعة مش فاضية. التصحيح: النهاية 2024-12-31.
   قاعدة end >= start زي ما هي (السيرفر بيعملها كمان).

تشغيل تاني = مفيش تغيير. لازم يكون ٣٤ب متطبّق (الملفات دي جاية منه).
"""

import sys
from pathlib import Path

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
REPO = Path(MAIN + "/data/repository/RealCvRepository.kt")
VALIDATOR = Path(MAIN + "/domain/validation/CvSuggestionValidator.kt")
VALIDATOR_TEST = Path(
    "app/src/test/java/com/example/alumni_connect_ai_redesign/domain/CvSuggestionValidatorTest.kt"
)

GUARD = "CvSuggestionValidator.hasNoValues(normalized)"

REPO_OLD_VALIDATE = """        val normalized = CvSuggestionValidator.normalize(fields)
        if (CvSuggestionValidator.validate(type, normalized).isNotEmpty() ||"""

REPO_NEW_VALIDATE = """        if (CvSuggestionValidator.validate(type, normalized).isNotEmpty() ||"""

REPO_OLD_FETCH = """        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        val type = when (AppRows.text(target, "kind")) {"""

REPO_NEW_FETCH = """        val normalized = CvSuggestionValidator.normalize(fields)
        // تعديل من غير أي قيمة مالوش معنى لأي نوع — بنرفضه قبل أي نداء شبكة.
        if (CvSuggestionValidator.hasNoValues(normalized)) {
            return AppResult.Failure(AppError.Validation(FIELDS_INVALID_CODE))
        }
        val loaded = fetchSuggestions(cvId).getOrReturn { return it }
        val target = loaded.second.firstOrNull { AppRows.text(it, "id") == suggestionId } ?: return notFound()
        val type = when (AppRows.text(target, "kind")) {"""

VALIDATOR_ANCHOR = "    fun validate(type: CvSuggestionType, fields: CvSuggestionFields): Set<CvFieldError> {"

VALIDATOR_INSERT = """    /** تعديل من غير أي قيمة (لا مستوى ولا نص) — مرفوض قبل أي نداء شبكة. */
    fun hasNoValues(fields: CvSuggestionFields): Boolean =
        fields.level == null &&
            listOf(fields.title, fields.company, fields.startDate, fields.endDate, fields.issuer, fields.issueDate)
                .all { it.isNullOrBlank() }

""" + VALIDATOR_ANCHOR

TEST_OLD = """            CvSuggestionValidator.validate(CvSuggestionType.EXPERIENCE, bad.copy(startDate = "2024-02-29")).isEmpty(),"""

TEST_NEW = """            CvSuggestionValidator.validate(
                CvSuggestionType.EXPERIENCE,
                bad.copy(startDate = "2024-02-29", endDate = "2024-12-31")
            ).isEmpty(),"""

# (الملف، القديم، الجديد، العلامة اللي بتقول إنه متطبّق، الوصف)
PATCHES = [
    (REPO, REPO_OLD_VALIDATE, REPO_NEW_VALIDATE, GUARD, "repo: التحقق المتأخر اتشال"),
    (REPO, REPO_OLD_FETCH, REPO_NEW_FETCH, GUARD, "repo: تعديل فاضي بيترفض قبل الشبكة"),
    (VALIDATOR, VALIDATOR_ANCHOR, VALIDATOR_INSERT, "fun hasNoValues(", "validator: hasNoValues"),
    (VALIDATOR_TEST, TEST_OLD, TEST_NEW, 'endDate = "2024-12-31"', "test: تاريخ الكبيسة بقى متسق"),
]


def main() -> int:
    texts = {}
    failed = False

    for path, old, new, marker, label in PATCHES:
        if not path.exists():
            print("!! مش لاقي " + str(path))
            failed = True
            continue
        if path not in texts:
            texts[path] = path.read_text(encoding="utf-8")
        text = texts[path]
        if marker in text:
            print("= " + label + ": متطبّق خلاص — مفيش تغيير.")
            continue
        if old not in text:
            print("!! " + label + ": مش لاقي البلوك المتوقع في " + str(path))
            print("   ابعتلي الملف ده وأنا أظبطه.")
            failed = True
            continue
        texts[path] = text.replace(old, new, 1)
        print("+ " + label)

    if failed:
        print("!! مفيش أي حاجة اتكتبت — التعديلات كلها أو لا حاجة.")
        return 1

    for path, text in texts.items():
        path.write_text(text, encoding="utf-8")

    print("تم. الخطوة الجاية: compileDebugUnitTestKotlin ثم printUnitSummary.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
