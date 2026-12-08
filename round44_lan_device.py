#!/usr/bin/env python3
"""round44 — السماح بـ HTTP محلي من جهاز حقيقي على نفس الشبكة.

نسخة debug كانت بتسمح بـ cleartext لـ 10.0.2.2 بس (عنوان الإيمولاتور)، فالتطبيق
على موبايل حقيقي بيترفض قبل ما يبعت أي طلب. بنسمح بـ cleartext في debug لأي
عنوان، ونسخة release زي ما هي. Idempotent.
"""
import os

PATH = os.path.join("app", "src", "debug", "res", "xml", "network_security_config.xml")

CONTENT = """<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <!-- debug فقط: أي HTTP محلي (إيمولاتور أو موبايل على نفس الشبكة).
         نسخة release مش بتقرأ الملف ده، فتفضل HTTPS بس. -->
    <base-config cleartextTrafficPermitted="true" />
</network-security-config>
"""

def main():
    if not os.path.isfile(PATH):
        print("missing:", PATH)
        return 1
    with open(PATH, encoding="utf-8") as f:
        current = f.read()
    if current == CONTENT:
        print("nothing to fix: debug network security config already allows LAN HTTP")
        return 0
    with open(PATH, "w", encoding="utf-8") as f:
        f.write(CONTENT)
    print("rewritten:", PATH)
    print("debug builds now allow cleartext HTTP to any host; release is untouched")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
