package app.pocketfoundry.core.game

import android.system.Os
import app.pocketfoundry.core.system.Paths
import java.io.File
import java.io.IOException

/**
 * Cortex Command finds Data/, Mods/ and Userdata/ relative to its working directory. Data stays inside the imported
 * game (an import replaces it), while Mods and Userdata, with the player's settings and saves, live beside the link.
 */
internal object CccpFiles {
    fun prepare(paths: Paths) {
        val work = paths.gameWork
        work.mkdirs()
        File(work, "Mods").mkdirs()
        File(work, "Userdata").mkdirs()
        val link = File(work, "Data")
        val target = paths.gameDataFolder.path
        if (runCatching { Os.readlink(link.path) }.getOrNull() == target) return
        link.delete()
        try {
            Os.symlink(target, link.path)
        } catch (e: Exception) {
            throw IOException("Can't link $link to $target", e)
        }
    }
}
