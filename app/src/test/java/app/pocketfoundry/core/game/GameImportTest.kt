package app.pocketfoundry.core.game

import app.pocketfoundry.core.system.Paths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class GameImportTest {
    @get:Rule val folder = TemporaryFolder()
    private val paths by lazy { Paths(folder.root, folder.root) }

    private fun game(vararg files: String) = folder.newFolder().also { dir ->
        for (path in files) File(dir, path).apply { parentFile.mkdirs() }.writeText("")
    }

    @Test fun `the full game is played`() {
        assertNull(GameImport.refusal(paths, game("bin/CortexCommand", "Data/Base.rte/Index.ini")))
    }

    @Test fun `a game without its data folder is refused`() {
        val refusal = GameImport.refusal(paths, game("bin/CortexCommand"))
        assertTrue(refusal!!.startsWith("Data/Base.rte is missing"))
    }

    private fun folder(dir: File, text: String) = dir.apply { mkdirs(); File(this, "bin").writeText(text) }

    private fun File.game() = File(this, "bin").readText()

    private val failsIntoPlace = { from: File, to: File -> from != paths.gameStaging && from.renameTo(to) }

    @Test fun `an imported game takes the old one's place, leaving nothing aside`() {
        folder(paths.game, "old")
        GameImport.replace(paths, folder(paths.gameStaging, "new"))
        assertEquals("new", paths.game.game())
        assertFalse(paths.gameReplaced.exists())
        assertFalse(paths.gameStaging.exists())
    }

    @Test fun `an imported game that can't be moved into place leaves the old one where it was`() {
        folder(paths.game, "old")
        assertThrows(IOException::class.java) {
            GameImport.replace(paths, folder(paths.gameStaging, "new"), failsIntoPlace)
        }
        assertEquals("old", paths.game.game())
        assertFalse(paths.gameReplaced.exists())
    }

    @Test fun `a game left aside by an import that stopped between its moves comes back`() {
        folder(paths.gameReplaced, "old")
        assertThrows(IOException::class.java) {
            GameImport.replace(paths, folder(paths.gameStaging, "new"), failsIntoPlace)
        }
        assertEquals("old", paths.game.game())
        GameImport.replace(paths, paths.gameStaging)
        assertEquals("new", paths.game.game())
        assertFalse(paths.gameReplaced.exists())
    }

    @Test fun `the first import needs no old game`() {
        GameImport.replace(paths, folder(paths.gameStaging, "new"))
        assertEquals("new", paths.game.game())
    }

    @Test fun `another build is refused by its missing binary`() {
        assertEquals("That isn't the Cortex Command aarch64 build (bin/CortexCommand is missing)",
                     GameImport.refusal(paths, game("bin/x64/CortexCommand", "Data/Base.rte/Index.ini")))
    }
}
