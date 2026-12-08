package com.example.alumni_connect_ai_redesign.testkit

import com.example.alumni_connect_ai_redesign.core.common.AppDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * مؤشرات حتمية للاختبارات: كل حاجة على [Dispatchers.Unconfined] فمفيش انتظار
 * ومفيش اعتماد على خيوط الماكينة.
 */
object TestDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
}
