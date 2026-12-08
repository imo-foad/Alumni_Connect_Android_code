#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round34a3 — قراءة مستوى المهارة بعد التعديل (MiniJson.asLong).

السبب: CvRowMapper.mergedPayload بيحط المستوى كـ Int (levelToRow بيرجّع 1/3/5)،
و MiniJson.asLong كان بيقبل Long و Double بس ويرجّع null لأي Int. فبعد تعديل
مستوى مهارة، الاقتراح اللي بيرجع من المستودع كان level = null (الشريحة كانت
هتظهر "مبتدئ" في الوضع الحقيقي، والاختبار وقع على أول assert).

الحل: asLong يقبل أي Number. ملف واحد بس — مش بيلمس أي حاجة جولة ٣٤ب بتعدّلها،
فالترتيب (قبل ٣٤ب أو بعده) مش مهم. تشغيل تاني = مفيش تغيير.
"""

import re
import sys
from pathlib import Path

TARGET = Path(
    "app/src/main/java/com/example/alumni_connect_ai_redesign/core/json/MiniJson.kt"
)

OLD = """    fun asLong(value: Any?): Long? = when (value) {
        is Long -> value
        is Double -> value.toLong()
        else -> null
    }"""

NEW = """    fun asLong(value: Any?): Long? = when (value) {
        is Number -> value.toLong()
        else -> null
    }"""

FALLBACK = re.compile(r"is Long -> value(\r?\n)(\s*)is Double -> value\.toLong\(\)")


def main() -> int:
    if not TARGET.exists():
        print("!! مش لاقي " + str(TARGET))
        print("   شغّل السكربت من جذر المشروع (اللي فيه مجلد app/).")
        return 1

    text = TARGET.read_text(encoding="utf-8")

    if "is Number -> value.toLong()" in text:
        print("= MiniJson.asLong بيقبل أي Number خلاص — مفيش تغيير.")
        return 0

    if OLD in text:
        patched = text.replace(OLD, NEW, 1)
        how = "block"
    else:
        patched, count = FALLBACK.subn("is Number -> value.toLong()", text, count=1)
        how = "regex"
        if count != 1:
            print("!! شكل asLong في MiniJson.kt مختلف عن المتوقع. ابعتلي البلوك ده من الملف:")
            print(OLD)
            return 1

    TARGET.write_text(patched, encoding="utf-8")
    print("+ MiniJson.asLong بقى بيقبل أي Number (" + how + ") — المستوى بيتقرأ صح بعد التعديل.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
