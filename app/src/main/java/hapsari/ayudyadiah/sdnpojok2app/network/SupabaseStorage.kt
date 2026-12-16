package hapsari.ayudyadiah.sdnpojok2app.network

import hapsari.ayudyadiah.sdnpojok2app.AppConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage

object SupabaseStorage {
    val client by lazy {
        require(AppConfig.SUPABASE_URL.isNotBlank()) { "SUPABASE_URL belum diatur di local.properties" }
        require(AppConfig.SUPABASE_KEY.isNotBlank()) { "SUPABASE_KEY belum diatur di local.properties" }

        createSupabaseClient(AppConfig.SUPABASE_URL, AppConfig.SUPABASE_KEY) {
            install(Storage)
        }
    }
}
