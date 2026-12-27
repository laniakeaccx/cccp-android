package app.pocketfoundry.ui.screens.launcher

import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import app.pocketfoundry.LauncherActivity
import app.pocketfoundry.core.game.GameEnding
import app.pocketfoundry.core.game.Session
import app.pocketfoundry.ui.kit.BUTTON_HEIGHT
import app.pocketfoundry.ui.kit.Cccp
import app.pocketfoundry.ui.kit.Frame
import app.pocketfoundry.ui.kit.MATCH
import app.pocketfoundry.ui.kit.MaxWidth
import app.pocketfoundry.ui.kit.Tone
import app.pocketfoundry.ui.kit.WRAP
import app.pocketfoundry.ui.kit.add
import app.pocketfoundry.ui.kit.button
import app.pocketfoundry.ui.kit.capped
import app.pocketfoundry.ui.kit.column
import app.pocketfoundry.ui.kit.label
import app.pocketfoundry.ui.kit.message
import app.pocketfoundry.ui.kit.pad
import app.pocketfoundry.ui.kit.shown
import app.pocketfoundry.ui.kit.stack

/** The game's main menu: gold techno entries over the title backdrop, only Play framed like a menu button. */
class HomeScreen(private val launcher: LauncherActivity) {
    private val status = label(launcher, "", 14f, Cccp.MUTED, 600).capped(1)
    private val play = button(launcher, "Play", Tone.GREEN, size = 18f) { launcher.play(null) }
    private val resume = button(launcher, "Resume", Tone.GREEN, size = 18f, onClick = launcher::showGame)
    private val settings = entry("Settings") { launcher.showSettings(true) }
    private val logs = entry("Logs") { LogActivity.open(launcher) }
    private val report = entry("Report") { LogActivity.open(launcher, report = true) }
    private val quit = entry("Quit") { confirmQuit() }

    private val footerLeft = label(launcher, "", 14f, Cccp.ERROR).capped(3)
    private val footer = stack(launcher, Frame.SHALLOW, padding = 10) { add(footerLeft) }

    private val menu = column(launcher, gap = 4) {
        add(status, bottom = 8)
        add(play, height = BUTTON_HEIGHT + 4)
        add(resume, height = BUTTON_HEIGHT + 4)
        add(settings)
        add(logs)
        add(report)
        add(quit)
    }

    val view: View = FrameLayout(launcher).apply {
        add(MaxWidth(launcher, 260).apply { add(menu) }, WRAP, WRAP, Gravity.START or Gravity.BOTTOM, start = 36, bottom = 28)
        add(MaxWidth(launcher, 420).apply { add(footer) }, WRAP, WRAP, Gravity.BOTTOM or Gravity.END, end = 24, bottom = 20)
    }

    fun update(busy: String?, error: String?) {
        val inGame = Session.inGame
        val idle = busy == null
        status.text = busy ?: when (Session.state) {
            Session.State.QUITTING -> "Quitting…"
            Session.State.RUNNING, Session.State.PAUSED -> "Paused"
            Session.State.STOPPED -> ""
        }
        status.shown = status.text.isNotEmpty()
        play.shown = !inGame
        resume.shown = inGame
        for (b in listOf(play, settings, logs)) b.isEnabled = idle
        resume.isEnabled = idle && Session.live
        quit.isEnabled = idle

        val ending = Session.lastGame?.takeIf { error == null && !inGame }
        val failure = error ?: ending?.let { GameEnding.describe(launcher, it, advise = true) }
        report.shown = ending?.failure != null || ending?.closedBy != null
        footer.shown = failure != null
        footerLeft.text = failure ?: ""
    }

    private fun entry(text: String, onClick: () -> Unit) =
        label(launcher, text, 18f, Cccp.HEADING, 700).apply {
            setShadowLayer(3f, 1.5f, 1.5f, Cccp.SHADOW)
            pad(horizontal = 6, vertical = 7)
            background = RippleDrawable(ColorStateList.valueOf(0x40FCD113), null, null)
            setOnClickListener { onClick() }
        }

    private fun confirmQuit() {
        val host = launcher.host
        if (!Session.inGame) {
            host.show("Quit Cortex Command?", 440, "Cancel",
                button(launcher, "Quit", Tone.GREEN) { host.close(); launcher.finish() }) {
                message("Leave the launcher?", null)
            }
            return
        }
        val quit = button(launcher, "Quit", Tone.GREEN) { host.close(); Session.quit() }
        host.show("Quit Cortex Command?", 440, "Cancel", quit) {
            message("Progress since the last in-game save is lost.", null)
        }
    }
}

