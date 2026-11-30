package com.example.data.preferences

import android.content.Context
import java.io.File

/** Reserved local namespace, independent of all Google account IDs. */
internal object GuestGameStorage {
    const val PROFILE_ID = "kiani-local-guest:v1"
    const val ART_PREFS = "kiani_guest_art_v1"
    const val ARCADE_DIR = "kiani-guest-arcade-v1"

    fun arcadeDirectory(context: Context): File = File(context.noBackupFilesDir, ARCADE_DIR)

    fun reset(context: Context): Result<Unit> = runCatching {
        require(context.getSharedPreferences(ART_PREFS, Context.MODE_PRIVATE).edit().clear().commit())
        LocalArtGallery(context, LocalProfileScope.Guest).delete().getOrThrow()
        LocalArcadeAchievements(context, LocalProfileScope.Guest).reset().getOrThrow()
        LocalArcadeCheckpoints(context, LocalProfileScope.Guest).reset().getOrThrow()
        val dir = arcadeDirectory(context)
        require(!dir.exists() || dir.deleteRecursively())
    }
}
