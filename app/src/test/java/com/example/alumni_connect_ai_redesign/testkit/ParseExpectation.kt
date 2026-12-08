package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.data.remote.TransportError
import com.example.alumni_connect_ai_redesign.data.remote.TransportFailure

/**
 * الـ mapper لما يقابل قيمة مش معروفة لازم يرمي `TransportError.Parse` — مش
 * يستخدم قيمة افتراضية صامتة. الحالة دي بتتأكد من ده.
 */
fun expectParse(feature: String, label: String, block: () -> Unit) {
    try {
        block()
        throw AssertionError("$feature/$label: expected TransportError.Parse, but nothing was thrown")
    } catch (expected: TransportFailure) {
        TerminalReport.expectTrue(
            "$feature/$label",
            expected.error == TransportError.Parse,
            "expected Parse but was ${expected.error}"
        )
        TerminalReport.step(feature, label)
    }
}
