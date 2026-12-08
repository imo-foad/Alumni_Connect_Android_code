package com.example.alumni_connect_ai_redesign.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alumni_connect_ai_redesign.core.common.AppResult
import com.example.alumni_connect_ai_redesign.core.common.PageRequest
import com.example.alumni_connect_ai_redesign.core.common.error.AppError
import com.example.alumni_connect_ai_redesign.domain.model.AppNotification
import com.example.alumni_connect_ai_redesign.domain.repository.NotificationRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

/** تجميع الإشعارات زي التصميم: اليوم، أمس، وأقدم. */
enum class NotificationDayGroup { TODAY, YESTERDAY, EARLIER }

/**
 * حدث لمرة واحدة بيتبعت للشاشة عبر قناة مش عبر الحالة.
 *
 * الفرق مهم: الحالة بتتبعت بأحدث قيمة بس (conflation)، فلو نفس الرسالة اتطلبت
 * مرتين ورا بعض التانية بتضيع. القناة بتسلم كل حدث مرة واحدة بالظبط، ومش
 * بتعيده بعد تدوير الشاشة.
 */
sealed interface NotificationsEvent {
    data class Notice(val notice: NotificationsNotice) : NotificationsEvent
    data class Failure(val error: AppError) : NotificationsEvent
}

enum class NotificationsNotice { MARKED_ALL }

/** مجموعة إشعارات يوم واحد، متحسوبة في الـ ViewModel وجاهزة للعرض. */
data class NotificationGroup(
    val day: NotificationDayGroup,
    val items: List<AppNotification>
)

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val error: AppError? = null,
    val items: List<AppNotification> = emptyList(),
    val groups: List<NotificationGroup> = emptyList(),
    val unreadCount: Int = 0,
    val hasMore: Boolean = false,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val isMarkingAll: Boolean = false
) {
    val isEmpty: Boolean
        get() = !isLoading && error == null && items.isEmpty()

    /** O(1): العدّاد بيتحدّث مع كل تغيير، مش بيتحسب بالمسح في كل قراءة. */
    val hasUnread: Boolean
        get() = unreadCount > 0
}

class NotificationsViewModel(
    private val notificationRepository: NotificationRepository
) : ViewModel() {

    private val mutableState = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = mutableState.asStateFlow()

    private val eventChannel = Channel<NotificationsEvent>(Channel.BUFFERED)
    val events: Flow<NotificationsEvent> = eventChannel.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        mutableState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            when (val result = notificationRepository.loadNotifications(PageRequest.First)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoading = false, error = null).withItems(
                        items = result.value.items,
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor
                    )
                }

                is AppResult.Failure -> mutableState.update {
                    it.copy(
                        isLoading = false,
                        items = emptyList(),
                        groups = emptyList(),
                        unreadCount = 0,
                        error = result.error
                    )
                }
            }
        }
    }

    fun retry() = load()

    fun loadMore() {
        val current = mutableState.value
        val cursor = current.nextCursor
        if (!current.hasMore || cursor == null || current.isLoadingMore) return

        mutableState.update { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            val request = PageRequest(cursor = cursor)
            when (val result = notificationRepository.loadNotifications(request)) {
                is AppResult.Success -> mutableState.update {
                    it.copy(isLoadingMore = false).withItems(
                        // الصفحة الجديدة بتتلزق بدون تكرار: نفس المعرّف ممكن يرجع
                        // تاني لو الـ cursor اتزحزح، والقائمة في الشاشة بمفاتيح id.
                        items = (it.items + result.value.items).distinctBy { item -> item.id },
                        hasMore = result.value.hasMore,
                        nextCursor = result.value.nextCursor
                    )
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isLoadingMore = false) }
                    eventChannel.send(NotificationsEvent.Failure(result.error))
                }
            }
        }
    }

    fun markRead(notificationId: String) {
        val target = mutableState.value.items.firstOrNull { it.id == notificationId }
        if (target == null || target.isRead) return

        viewModelScope.launch {
            when (val result = notificationRepository.markRead(notificationId)) {
                is AppResult.Success -> mutableState.update { state ->
                    state.withItems(
                        items = state.items.map {
                            if (it.id == result.value.id) result.value else it
                        },
                        hasMore = state.hasMore,
                        nextCursor = state.nextCursor
                    )
                }

                // الفشل بيتقال للمستخدم بدل ما يتبلع: الشاشة هتفضل بنفس النقطة
                // غير المقروءة، فلازم يبقى فيه سبب واضح.
                is AppResult.Failure -> eventChannel.send(NotificationsEvent.Failure(result.error))
            }
        }
    }

    fun markAllRead() {
        val current = mutableState.value
        if (current.isMarkingAll || !current.hasUnread) return

        mutableState.update { it.copy(isMarkingAll = true) }

        viewModelScope.launch {
            when (val result = notificationRepository.markAllRead()) {
                is AppResult.Success -> {
                    mutableState.update {
                        it.copy(isMarkingAll = false).withItems(
                            items = result.value,
                            hasMore = it.hasMore,
                            nextCursor = it.nextCursor
                        )
                    }
                    eventChannel.send(NotificationsEvent.Notice(NotificationsNotice.MARKED_ALL))
                }

                is AppResult.Failure -> {
                    mutableState.update { it.copy(isMarkingAll = false) }
                    eventChannel.send(NotificationsEvent.Failure(result.error))
                }
            }
        }
    }

    /**
     * بيحدّث العناصر والمجموعات والعدّاد مع بعض، عشان التجميع يتحسب مرة واحدة
     * هنا بدل ما يتحسب في الـ composition مع كل إعادة رسم.
     */
    private fun NotificationsUiState.withItems(
        items: List<AppNotification>,
        hasMore: Boolean,
        nextCursor: String?
    ): NotificationsUiState = copy(
        items = items,
        groups = groupByDay(items, System.currentTimeMillis()),
        unreadCount = items.count { !it.isRead },
        hasMore = hasMore,
        nextCursor = nextCursor
    )

    private companion object {
        /** بداية اليوم بتوقيت الجهاز — أساس التجميع. */
        fun startOfDay(millis: Long): Long {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = millis
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            return calendar.timeInMillis
        }

        /** المجموعة اللي الإشعار بيقع فيها نسبةً لتوقيت الجهاز. */
        fun dayGroupOf(createdAtMillis: Long, nowMillis: Long): NotificationDayGroup {
            val todayStart = startOfDay(nowMillis)
            val createdStart = startOfDay(createdAtMillis)
            if (createdStart >= todayStart) return NotificationDayGroup.TODAY

            val yesterdayStart = Calendar.getInstance().apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, -1)
            }.timeInMillis

            return if (createdStart >= yesterdayStart) {
                NotificationDayGroup.YESTERDAY
            } else {
                NotificationDayGroup.EARLIER
            }
        }

        /** LinkedHashMap بيحافظ على أول ظهور، وترتيب الأيام جاي من الـ enum. */
        fun groupByDay(items: List<AppNotification>, nowMillis: Long): List<NotificationGroup> {
            if (items.isEmpty()) return emptyList()

            val buckets = LinkedHashMap<NotificationDayGroup, MutableList<AppNotification>>()
            items.forEach { item ->
                buckets
                    .getOrPut(dayGroupOf(item.createdAt.epochMillis, nowMillis)) { mutableListOf() }
                    .add(item)
            }

            return NotificationDayGroup.entries.mapNotNull { day ->
                buckets[day]?.let { NotificationGroup(day = day, items = it.toList()) }
            }
        }
    }
}
