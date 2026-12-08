#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round35c — الكتالوج بيخفي الفرص المقفولة والمنتهية.

المشكلة: `loadOpportunities` كان بيجيب كل صفوف JOB/INTERNSHIP/TRAINING من
`rest/v1/opportunities` من غير أي فلتر حالة. `OpportunityMapper` بيحوّل الصف
لـ CLOSED لو الحالة مش ACTIVE أو الموعد النهائي عدّى، فالمقفول كان بيوصل
للشاشة كصف مقفول بدل ما يختفي.

اللي بيتعمل:
1) الطلب بقى فيه `status=eq.ACTIVE` — السيرفر بيرجّع المفتوح بس.
2) بعد الـ mapping فيه فلتر كمان على `OpportunityStatus.OPEN`، عشان الصفوف
   اللي حالتها ACTIVE والموعد النهائي بتاعها عدّى تتشال هي كمان (نفس قاعدة
   `public.is_opportunity_open` في 0026).
3) التفاصيل (`loadOpportunity`) زي ما هي: لينك قديم لفرصة مقفولة لسه بيفتح.
4) اختبار المستودع اللي كان بيتأكد إن المقفول بيتعرض بحالة CLOSED اتغيّر لاختبار
   بيتأكد إنه مش بيظهر خالص وإن الطلب فيه فلتر الحالة.
5) قسم في README.txt.

مفيش تغيير في الواجهة ولا في أي عقد. تشغيل تاني = مفيش تغيير.
"""

import sys
from pathlib import Path

MAIN = "app/src/main/java/com/example/alumni_connect_ai_redesign"
TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign"

REPO = Path(MAIN + "/data/repository/RealOpportunityRepository.kt")
T_REPO = Path(TEST + "/repository/RealOpportunityRepositoryTest.kt")
README = Path("README.txt")

IMPORT_OLD = "import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail"
IMPORT_NEW = (
    "import com.example.alumni_connect_ai_redesign.domain.model.OpportunityDetail\n"
    "import com.example.alumni_connect_ai_redesign.domain.model.OpportunityStatus"
)

DOC_OLD = "`rest/v1/saved_opportunities` لعلامة المحفوظ."
DOC_NEW = """`rest/v1/saved_opportunities` لعلامة المحفوظ، والطلب بيحدّد `status=eq.ACTIVE`.
 * - المقفول واللي عدّى موعده مش بيوصلوا للشاشة: السيرفر بيرجّع ACTIVE بس، والباقي
 *   بيتشال بعد الـ mapping بقاعدة `public.is_opportunity_open` (0026). التفاصيل
 *   لسه بتفتح بالمعرّف، فلينك قديم لفرصة مقفولة بيعرض حالته صح."""

QUERY_OLD = '                    "type" to "in.(JOB,INTERNSHIP,TRAINING)",'
QUERY_NEW = """                    "type" to "in.(JOB,INTERNSHIP,TRAINING)",
                    "status" to "eq.ACTIVE","""

RETURN_OLD = "        return AppResult.Success(rows.map { OpportunityMapper.toOpportunity(it, it.id in saved, now) })"
RETURN_NEW = """        return AppResult.Success(
            rows.map { OpportunityMapper.toOpportunity(it, it.id in saved, now) }
                .filter { it.status == OpportunityStatus.OPEN }
        )"""

T_OLD = '''    @Test
    fun pastDeadlineOrNonActiveStatusIsClosed() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(200, "[" + job(idA, "2026-11-01T10:00:00+00:00") + "," + job(idB, "2026-12-31T10:00:00+00:00", "CLOSED") + "]")
            .respond(200, "[]")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        TerminalReport.expectEquals(feature, listOf(OpportunityStatus.CLOSED, OpportunityStatus.CLOSED), list.map { it.status })
        TerminalReport.step(feature, "closed by deadline and by status")
    }'''

T_NEW = '''    @Test
    fun closedAndExpiredRowsNeverReachTheCatalogue() = runBlocking<Unit> {
        val transport = ScriptedTransport()
            .respond(
                200,
                "[" + job(idA, "2026-11-01T10:00:00+00:00") + "," +
                    job(idB, "2026-12-31T10:00:00+00:00", "CLOSED") + "," +
                    training(idC) + "]"
            )
            .respond(200, "[]")
        val list = TerminalReport.expectSuccess(feature, repo(transport).loadOpportunities())
        TerminalReport.expectEquals(feature, listOf(idC), list.map { it.id })
        TerminalReport.expectTrue(
            feature,
            list.all { it.status == OpportunityStatus.OPEN },
            "only open rows survive the filter"
        )
        TerminalReport.expectTrue(
            feature,
            transport.requests[0].url.contains("status=eq.ACTIVE"),
            "the server is asked for active rows only"
        )
        TerminalReport.step(feature, "expired, closed and open rows")
    }'''

README_NEW = '''
الجولة ٣٥ج — الكتالوج بيخفي المقفول والمنتهي
================================================
- قايمة الفرص بقت تطلب `status=eq.ACTIVE` من PostgREST، وبعد التحويل بتشيل أي صف
  حالته مش ACTIVE أو الموعد النهائي بتاعه عدّى (نفس قاعدة `is_opportunity_open`).
- يعني اللي بيظهر في الكتالوج هو الفرص المفتوحة بس؛ المقفول مش بياخد مساحة ولا
  المستخدم بيحاول يقدّم عليه. التفاصيل لسه بتفتح بالمعرّف لو جاله لينك قديم.
- اختبار المستودع اللي كان بيتأكد إن المقفول بيتعرض بحالة CLOSED اتغيّر: بقى
  بيتأكد إنه مش بيظهر خالص وإن الطلب نفسه فيه فلتر الحالة.
- لسه وهمي: المجتمع، الشركات، الكلية، الإدارة، الإعدادات، الحضور، الصورة، حذف
  الحساب، إضافة السيرة يدويًا.
'''

# (الملف، القديم، الجديد، العلامة، الوصف)
PATCHES = [
    (REPO, IMPORT_OLD, IMPORT_NEW, "domain.model.OpportunityStatus", "استيراد OpportunityStatus"),
    (REPO, DOC_OLD, DOC_NEW, "status=eq.ACTIVE`.", "تعليق المستودع"),
    (REPO, QUERY_OLD, QUERY_NEW, '"status" to "eq.ACTIVE",', "فلتر الحالة على السيرفر"),
    (REPO, RETURN_OLD, RETURN_NEW, "it.status == OpportunityStatus.OPEN", "فلتر المفتوح بعد التحويل"),
    (T_REPO, T_OLD, T_NEW, "closedAndExpiredRowsNeverReachTheCatalogue", "اختبار الكتالوج"),
    (README, None, README_NEW, "الجولة ٣٥ج", "قسم README"),
]


def main() -> int:
    texts = {}
    failed = False

    for path, old, new, marker, label in PATCHES:
        if not path.exists() and path == README:
            # المشروع ممكن يكون من غير README.txt: القسم ده اختياري ومش بيفشل السكربت.
            print("= مفيش README.txt — قسم الـ README اتخطى.")
            continue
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
        if old is None:
            texts[path] = text.rstrip("\n") + "\n" + new
            print("+ " + label)
            continue
        if old not in text:
            print("!! " + label + ": مش لاقي البلوك المتوقع في " + str(path))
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
