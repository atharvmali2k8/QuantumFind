package com.example.data.supabase

import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseProvider {
    const val BUCKET_AVATARS = "avatars"
    const val BUCKET_ITEM_PHOTOS = "item-photos"
    const val TABLE_PROFILES = "profiles"
    const val TABLE_LOST_ITEMS = "lost_items"
    const val TABLE_ITEM_SECRETS = "item_secrets"
    const val TABLE_RESOLVED_LOGS = "resolved_logs"
    const val RPC_RESOLVE_AND_PURGE = "resolve_and_purge_item"

    private val rawUrl: String = BuildConfig.SUPABASE_URL.trim()
    private val rawAnonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = rawUrl.startsWith("https://", ignoreCase = true) &&
            !rawUrl.contains("PASTE YOUR", ignoreCase = true) &&
            !rawUrl.contains("[", ignoreCase = false) &&
            rawAnonKey.isNotBlank() &&
            !rawAnonKey.contains("PASTE YOUR", ignoreCase = true) &&
            !rawAnonKey.contains("[", ignoreCase = false)

    val client: SupabaseClient by lazy {
        check(isConfigured) {
            "Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties."
        }
        createSupabaseClient(
            supabaseUrl = rawUrl,
            supabaseKey = rawAnonKey,
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }
}
