package com.example.mindspark.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

/** Shared Supabase client. Every module uses this one object to talk to the database. */
val supabase = createSupabaseClient(
    supabaseUrl = "https://fcfuawxfsrdpbzqarqxc.supabase.co",
    supabaseKey = "sb_publishable_8a7dEnShMRYjwA1rST2Fzg_ovkM2THf"
) {
    install(Auth)        // login and registration
    install(Postgrest)   // read and write tables
    install(Realtime)    // live chat updates
    install(Storage)
}
