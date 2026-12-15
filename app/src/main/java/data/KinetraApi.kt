package com.kinetra.app.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface KinetraApi {

    // Profile APIs
    @GET("profile_get.php")
    suspend fun getProfile(
        @Query("user_id") userId: Int
    ): Response<ProfileResponse>

    @POST("profile_update.php")
    suspend fun updateProfile(
        @Body request: ProfileUpdateRequest
    ): Response<ProfileResponse>


    // Notification APIs
    @GET("notifications_get.php")
    suspend fun getNotifications(
        @Query("user_id") userId: Int
    ): Response<NotificationListResponse>

    @POST("notifications_mark_read.php")
    suspend fun markNotificationRead(
        @Body request: MarkReadRequest
    ): Response<BaseResponse>

    @GET("notification_preferences.php")
    suspend fun getNotificationPreferences(): Response<NotificationPreferencesResponse>

    @POST("notification_preferences.php")
    suspend fun updateNotificationPreferences(
        @Body request: UpdateNotificationPreferencesRequest
    ): Response<NotificationPreferencesResponse>


    // Appearance customization APIs
    @GET("appearance_get.php")
    suspend fun getAppearance(
        @Query("user_id") userId: Int
    ): Response<AppearanceResponse>

    @POST("appearance_update.php")
    suspend fun updateAppearance(
        @Body request: AppearanceUpdateRequest
    ): Response<AppearanceResponse>
}