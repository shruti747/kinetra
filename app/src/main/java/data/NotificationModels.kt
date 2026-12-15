package com.kinetra.app.data

data class EventNotificationMeta(
    val event_id: Int = 0,
    val event_name: String? = null,
    val sport: String? = null,
    val event_date: String? = null,
    val event_time: String? = null,
    val venue: String? = null,
    val locality: String? = null,
    val status: String? = null
)

data class NotificationItem(
    val id: Int,
    val title: String,
    val message: String,
    val category: String, // "reminder", "update", "alert"
    val notification_type: String = "general",
    val event_id: Int? = null,
    val deep_link: String? = null,
    val event_meta: EventNotificationMeta? = null,
    val is_read: Boolean,
    val created_at: String
)

data class NotificationPreferencesDto(
    val notify_nearby_events: Boolean = true,
    val nearby_event_radius_km: Double = 25.0,
    val location: String? = null,
    val locality: String? = null,
    val has_coordinates: Boolean = false
)

data class NotificationPreferencesResponse(
    val success: Boolean,
    val preferences: NotificationPreferencesDto? = null,
    val message: String? = null
)

data class UpdateNotificationPreferencesRequest(
    val notify_nearby_events: Boolean,
    val nearby_event_radius_km: Double,
    val locality: String? = null
)

data class NotificationListResponse(
    val success: Boolean,
    val unread_count: Int = 0,
    val notifications: List<NotificationItem>? = null,
    val message: String? = null
)

data class MarkReadRequest(
    val user_id: Int,
    val notification_id: Int? = null,
    val mark_all: Boolean = false
)

data class BaseResponse(
    val success: Boolean,
    val message: String? = null
)

