package com.example.data.supabase

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val dob: String? = null,
    val email: String,
    val phone: String? = null,
    val institution: String,
    val role: String = "Student",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class LostItemDto(
    val id: String? = null,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("item_name") val itemName: String,
    val category: String,
    @SerialName("color_shape") val colorShape: String? = null,
    @SerialName("identifiable_trait") val identifiableTrait: String? = null,
    @SerialName("hidden_detail") val hiddenDetail: String? = null,
    val urgency: String = "STANDARD",
    @SerialName("alert_scope") val alertScope: String,
    @SerialName("campus_zone") val campusZone: String? = null,
    @SerialName("exact_sub_location") val exactSubLocation: String? = null,
    @SerialName("radius_meters") val radiusMeters: Int? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    val status: String = "Active",
)

@Serializable
data class ItemSecretDto(
    @SerialName("item_id") val itemId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("hidden_detail") val hiddenDetail: String,
)

@Serializable
data class ResolvedLogDto(
    val id: String? = null,
    @SerialName("original_item_id") val originalItemId: String? = null,
    @SerialName("item_name") val itemName: String,
    val category: String,
    @SerialName("campus_zone") val campusZone: String? = null,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("owner_name") val ownerName: String? = null,
    @SerialName("finder_id") val finderId: String? = null,
    @SerialName("finder_name") val finderName: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
)

private val UUID_REGEX = Regex(
    "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
)

fun String?.toValidUuidOrNull(): String? {
    val trimmed = this?.trim().orEmpty()
    return trimmed.takeIf { UUID_REGEX.matches(it) }
}

fun parseSupabaseTimestampMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return System.currentTimeMillis()
    val cleaned = iso.trim()
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(cleaned)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return System.currentTimeMillis()
}

fun packColorShape(primaryColor: String, shapeSize: String): String {
    val color = primaryColor.trim()
    val shape = shapeSize.trim()
    return when {
        color.isNotEmpty() && shape.isNotEmpty() -> "$color | $shape"
        color.isNotEmpty() -> color
        else -> shape
    }
}

fun unpackColorShape(packed: String?): Pair<String, String> {
    if (packed.isNullOrBlank()) return "" to ""
    val parts = packed.split("|", limit = 2).map { it.trim() }
    return if (parts.size == 2) {
        parts[0] to parts[1]
    } else {
        parts[0] to ""
    }
}
