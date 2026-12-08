#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
round 36b — إصلاح الاستيرادات الناقصة في AppContainer.kt

المشكلة: راوند 36 حطّ الكود اللي بيوصّل CommunityRepository و CommentRepository
بالنسخ الحقيقية، لكن سطور الاستيراد التلاتة دي متضافتش، فالكومبايلر شاف
RealCommunityRepository و SocialPostCache و RealCommentRepository كأسماء
مش معروفة.

السكربت ده بيضيف التلاتة بس، وبطريقة idempotent: لو موجودين مش بيكتب حاجة.
مش بيلمس أي كود تاني.

الاستخدام:
    python3 round36b_appcontainer_imports.py
"""

import os
import sys

ROOT = "app/src/main/java/com/example/alumni_connect_ai_redesign"
CONTAINER = os.path.join(ROOT, "core/di/AppContainer.kt")

NEEDED = [
    ("com.example.alumni_connect_ai_redesign.data.remote.SocialPostCache", "data/remote/SocialPostCache.kt"),
    ("com.example.alumni_connect_ai_redesign.data.repository.RealCommunityRepository", "data/repository/RealCommunityRepository.kt"),
    ("com.example.alumni_connect_ai_redesign.data.repository.RealCommentRepository", "data/repository/RealCommentRepository.kt"),
]


def main():
    if not os.path.exists(CONTAINER):
        print("! مش لاقي {}".format(CONTAINER))
        print("  شغّل السكربت من جذر المشروع (نفس مكان gradlew).")
        return 1

    # الملفات نفسها لازم تكون موجودة، وإلا المشكلة مش في الاستيرادات.
    missing_files = [rel for _, rel in NEEDED if not os.path.exists(os.path.join(ROOT, rel))]
    if missing_files:
        print("! الملفات دي مش موجودة، يعني راوند 36 مش اتطبّق كامل:")
        for rel in missing_files:
            print("   - " + rel)
        return 1

    with open(CONTAINER, encoding="utf-8") as fh:
        lines = fh.read().split("\n")

    existing = set()
    last_import = -1
    for i, line in enumerate(lines):
        s = line.strip()
        if s.startswith("import "):
            existing.add(s[len("import "):].strip())
            last_import = i

    if last_import < 0:
        print("! مفيش أي سطر import في AppContainer.kt — الملف شكله مش زي المتوقع.")
        return 1

    to_add = [fqn for fqn, _ in NEEDED if fqn not in existing]
    if not to_add:
        print("= الاستيرادات التلاتة موجودة خلاص — مفيش حاجة تتكتب.")
        return 0

    # الترتيب الأبجدي جوه البلوك، زي باقي الملف.
    block = ["import " + fqn for fqn in sorted(to_add)]
    new_lines = lines[: last_import + 1] + block + lines[last_import + 1 :]
    text = "\n".join(new_lines)

    # تحقق قبل الكتابة: كل اسم بقى مستورد مرة واحدة بس.
    for fqn in to_add:
        if text.count("import " + fqn) != 1:
            print("! تحقق فشل قبل الكتابة: " + fqn)
            return 1

    with open(CONTAINER, "w", encoding="utf-8") as fh:
        fh.write(text)

    print("= core/di/AppContainer.kt: اتضاف {} استيراد".format(len(to_add)))
    for fqn in sorted(to_add):
        print("   + " + fqn)
    print("تم.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
