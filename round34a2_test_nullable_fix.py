#!/usr/bin/env python3
"""
Round 34a2: compile fix for the round 34 tests. Run from the project root:
    python3 round34a2_test_nullable_fix.py
RealCvRepositoryTest read transport.requests[5].body (String?) and called
startsWith/contains on it directly. Kotlin requires a non-null receiver there.
Fix: .orEmpty(). Covers both round 34a and 34b test occurrences, in any order.
Idempotent. Static edit only: NOT compiled, NOT tested.
"""
import os
import sys

TEST = "app/src/test/java/com/example/alumni_connect_ai_redesign/repository/RealCvRepositoryTest.kt"
if not os.path.exists(TEST):
    sys.exit("run this from the project root (the folder that contains app/), after round 34a")

text = open(TEST, encoding="utf-8").read()
OLD = "val body = transport.requests[5].body\n"
NEW = "val body = transport.requests[5].body.orEmpty()\n"
count = text.count(OLD)
if count == 0:
    print("already  " + TEST)
else:
    open(TEST, "w", encoding="utf-8").write(text.replace(OLD, NEW))
    print("patched  %s (%d occurrence%s)" % (TEST, count, "" if count == 1 else "s"))

print("")
print("Done. Static edit only: NOT compiled, NOT tested.")
print("Now run:")
print("  ./gradlew :app:compileDebugUnitTestKotlin --no-configuration-cache 2>&1 | grep -E '^e:|BUILD' | head -30")
print("  ./gradlew :app:printUnitSummary 2>&1 | grep -E 'FAILED|tests completed|BUILD'")
