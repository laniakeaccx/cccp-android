package app.pocketfoundry.core.game

import android.content.Context
import android.net.Uri
import android.util.Log
import app.pocketfoundry.core.system.Paths
import app.pocketfoundry.core.system.ProgressInputStream
import app.pocketfoundry.core.system.TAG
import app.pocketfoundry.core.system.Uris
import app.pocketfoundry.core.system.untarXz
import java.io.File
import java.io.IOException

object GameImport {
    fun installedVersion(context: Context): String? {
        val paths = Paths(context)
        return if (refusal(paths, paths.game) == null) "aarch64" else null
    }

    fun installedRefusal(context: Context): String? {
        val paths = Paths(context)
        return if (paths.game.exists()) refusal(paths, paths.game) else null
    }

    fun import(context: Context, uri: Uri, onPercent: (Int) -> Unit) {
        val paths = Paths(context)
        val started = System.nanoTime()
        val staging = paths.gameStaging
        staging.deleteRecursively()
        try {
            ProgressInputStream(Uris.open(context, uri), Uris.size(context, uri), onPercent).use { untarXz(it, staging, strip = 1) }
            refusal(paths, staging)?.let { throw IOException(it) }
            replace(paths, staging)
        } catch (e: Exception) {
            staging.deleteRecursively()
            throw e
        }
        Log.i(TAG, "Imported the game in ${(System.nanoTime() - started) / 1_000_000} ms")
    }

    /** The old game is moved aside, not deleted, until the new one is in place: a failed move would lose it. */
    internal fun replace(paths: Paths, staging: File, move: (File, File) -> Boolean = File::renameTo) {
        val old = paths.gameReplaced
        // An import stopped between the two moves left the player's game aside.
        if (old.exists() && !paths.game.exists()) move(old, paths.game)
        if (paths.game.exists()) {
            old.deleteRecursively()
            if (!move(paths.game, old)) throw IOException("Couldn't move the game into place")
        }
        if (!move(staging, paths.game)) {
            if (old.exists()) move(old, paths.game)
            throw IOException("Couldn't move the game into place")
        }
        old.deleteRecursively()
    }

    /**
     * A headless server build has the same binary but none of the graphics, and only says so once started: its
     * entity sprites are most of the full game's 1.4 GB, and the server has the folder with only their .lua files in
     * it.
     */
    fun refusal(paths: Paths, dir: File): String? {
        val binary = paths.gameBinary.relativeTo(paths.game)
        val index = File(paths.gameDataFolder, "Base.rte/Index.ini").relativeTo(paths.game)
        return when {
            !dir.resolve(binary).exists() -> "That isn't the Cortex Command aarch64 build ($binary is missing)"
            !dir.resolve(index).exists() -> "Data/Base.rte is missing: the archive needs the game's Data folder"
            else -> null
        }
    }

    const val HEADLESS = "That's the game's headless server, which has no graphics: import the full game."
}
