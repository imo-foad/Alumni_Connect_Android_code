#!/usr/bin/env python3
"""round38b — ينقل careerRows لمستوى الكلاس في RealProfileRepositoryTest.

الخطأ: الاختبار الجديد addingAPastRolePostsBothDates بيستخدم careerRows، وهي
val محلية جوه careerAndSetCurrentJob، فمش في نطاقه.
الحل: careerRows تبقى خاصية على الكلاس، والنسخة المحلية تتشال.
آمن يتنفذ أكتر من مرة.
"""
import os
import re
import sys

def find_root():
    for start in (os.getcwd(), os.path.dirname(os.path.abspath(__file__))):
        node = os.path.abspath(start)
        while True:
            if os.path.isdir(os.path.join(node, "app")):
                return node
            parent = os.path.dirname(node)
            if parent == node:
                break
            node = parent
    return None


ROOT = find_root()
if ROOT is None:
    print("مش لاقي مجلد app — شغّل السكربت من جذر المشروع.")
    sys.exit(1)

TEST = os.path.join(
    ROOT,
    "app/src/test/java/com/example/alumni_connect_ai_redesign/repository/RealProfileRepositoryTest.kt",
)

ANCHOR = "    private fun <T> failureOf(result: AppResult<T>): AppError = when (result) {"


def main() -> None:
    if not os.path.isfile(TEST):
        print("مفيش RealProfileRepositoryTest.kt — مفيش حاجة أعملها.")
        return
    text = open(TEST, encoding="utf-8").read()

    if "    private val careerRows = " in text:
        print("= RealProfileRepositoryTest: متطبّق خلاص")
    else:
        local = re.search(r'(?ms)^        val careerRows = ("""\[.*?\]""")\n', text)
        if not local:
            print("! مش لاقي val careerRows المحلية — سيبته زي ما هو")
            return
        json_text = local.group(1)
        lines = json_text.split("\n")
        shifted = [lines[0]] + [("        " + l.strip()) for l in lines[1:]]
        class_level = "    private val careerRows = " + "\n".join(shifted) + "\n\n"
        if ANCHOR not in text:
            print("! مش لاقي مكان الحط — سيبته زي ما هو")
            return
        text = text.replace(ANCHOR, class_level + ANCHOR, 1)
        text = text.replace(local.group(0), "", 1)
        open(TEST, "w", encoding="utf-8").write(text)
        print("+ RealProfileRepositoryTest: careerRows بقت خاصية كلاس، والنسخة المحلية اتشالت")

    print("تم.")


if __name__ == "__main__":
    main()
