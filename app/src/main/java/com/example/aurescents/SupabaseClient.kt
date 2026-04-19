package com.example.aurescents

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

val supabase = createSupabaseClient(
    supabaseUrl = "https://wjukcijrdbhevbxpnmbp.supabase.co",
    supabaseKey = "sb_publishable_d2ftCXyZCrsOlBNAZ4mhjQ_p89Cenww"
) {
    install(Auth) {
        scheme = "com.example.aurescents"
        host = "login-callback"
    }
    install(Postgrest)
    install(Storage)
    install(ComposeAuth)
}
