package com.kinetra.app.data

/**
 * Request body for updating cloud appearance preferences.
 */
data class AppearanceUpdateRequest(
    val user_id: Int,
    val theme_mode: String,
    val accent_color: String,
    val visual_style: String,
    val theme_palette: String
)

/**
 * Response from appearance endpoints (get/update).
 */
data class AppearanceResponse(
    val success: Boolean,
    val message: String? = null,
    val appearance: AppearanceDto? = null
)

/**
 * Data transfer object matching the backend database schema.
 */
data class AppearanceDto(
    val user_id: Int,
    val theme_mode: String,
    val accent_color: String,
    val visual_style: String,
    val theme_palette: String,
    val updated_at: String? = null
)
