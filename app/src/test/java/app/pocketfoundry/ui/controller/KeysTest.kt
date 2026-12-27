package app.pocketfoundry.ui.controller

import android.view.KeyEvent
import app.pocketfoundry.core.controller.DpadDir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeysTest {
    private class Clock {
        var now = 0L
        private val scheduled = LinkedHashMap<Runnable, Long>()
        val read: () -> Long = { now }
        val schedule: (Runnable, Long) -> Unit = { runnable, delay -> scheduled[runnable] = now + delay }
        val cancel: (Runnable) -> Unit = { scheduled.remove(it) }

        fun advance(ms: Long) {
            now += ms
            while (true) {
                val next = scheduled.entries.filter { it.value <= now }.minByOrNull { it.value } ?: break
                scheduled.remove(next.key)
                next.key.run()
            }
        }
    }

    private val sent = ArrayList<String>()
    private val clock = Clock()
    private val out = KeyOut(clock.read, clock.schedule, clock.cancel) { code, down ->
        sent += (if (down) "+" else "-") + code
    }

    @Test fun `a combination presses in order and lets go in reverse`() {
        out.press(intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z))
        out.release(intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z))
        clock.advance(50)
        assertEquals(listOf("+${KeyEvent.KEYCODE_CTRL_LEFT}", "+${KeyEvent.KEYCODE_Z}",
                            "-${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_CTRL_LEFT}"), sent)
    }

    @Test fun `a tap shorter than the game's frame waits before letting go`() {
        out.press(intArrayOf(KeyEvent.KEYCODE_Z))
        clock.advance(20)
        out.release(intArrayOf(KeyEvent.KEYCODE_Z))
        assertFalse(out.isHeld(KeyEvent.KEYCODE_Z))
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}"), sent)
        clock.advance(29)
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}"), sent)
        clock.advance(1)
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_Z}"), sent)
    }

    @Test fun `pressing again during the wait sends the late release first, then the new press`() {
        out.press(intArrayOf(KeyEvent.KEYCODE_Z))
        out.release(intArrayOf(KeyEvent.KEYCODE_Z))
        clock.advance(10)
        out.press(intArrayOf(KeyEvent.KEYCODE_Z))
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_Z}", "+${KeyEvent.KEYCODE_Z}"), sent)
        clock.advance(100)
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_Z}", "+${KeyEvent.KEYCODE_Z}"), sent)
        out.release(intArrayOf(KeyEvent.KEYCODE_Z))
        assertEquals(listOf("+${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_Z}", "+${KeyEvent.KEYCODE_Z}",
                            "-${KeyEvent.KEYCODE_Z}"), sent)
    }

    @Test fun `releasing everything cancels a release still waiting`() {
        out.press(intArrayOf(KeyEvent.KEYCODE_Z))
        out.release(intArrayOf(KeyEvent.KEYCODE_Z))
        clock.advance(10)
        out.press(intArrayOf(KeyEvent.KEYCODE_X))
        sent.clear()
        out.releaseAll()
        assertEquals(setOf("-${KeyEvent.KEYCODE_Z}", "-${KeyEvent.KEYCODE_X}"), sent.toSet())
        assertEquals(2, sent.size)
        clock.advance(100)
        assertEquals(2, sent.size)
    }

    @Test fun `a latched Ctrl stays down through Undo's own Ctrl`() {
        val ctrl = intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT)
        val undo = intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z)
        out.press(ctrl)
        out.press(undo)
        out.release(undo)
        assertTrue(out.isHeld(KeyEvent.KEYCODE_CTRL_LEFT))
        assertEquals(1, sent.count { it == "+${KeyEvent.KEYCODE_CTRL_LEFT}" })
        clock.advance(50)
        out.release(ctrl)
        assertFalse(out.isHeld(KeyEvent.KEYCODE_CTRL_LEFT))
        assertEquals("-${KeyEvent.KEYCODE_CTRL_LEFT}", sent.last())
    }

    @Test fun `letting go of a key that isn't down sends nothing`() {
        out.release(intArrayOf(KeyEvent.KEYCODE_E))
        assertTrue(sent.isEmpty())
    }

    @Test fun `releasing everything lets go of every key once`() {
        out.press(intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT))
        out.press(intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT))
        out.press(intArrayOf(KeyEvent.KEYCODE_W))
        sent.clear()
        out.releaseAll()
        assertEquals(setOf("-${KeyEvent.KEYCODE_SHIFT_LEFT}", "-${KeyEvent.KEYCODE_W}"), sent.toSet())
        assertEquals(2, sent.size)
        assertFalse(out.isHeld(KeyEvent.KEYCODE_SHIFT_LEFT))
    }

    @Test fun `a mouse button is held as a key is, Shift+Left click Shift first, and only buttons count as buttons`() {
        val shiftClick = intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT, KeyNames.MOUSE_LEFT)
        out.press(shiftClick)
        out.press(intArrayOf(KeyNames.MOUSE_LEFT))
        assertTrue(out.heldButtons().contentEquals(intArrayOf(KeyNames.MOUSE_LEFT)))
        out.release(shiftClick)
        assertTrue(out.heldButtons().contentEquals(intArrayOf(KeyNames.MOUSE_LEFT)))
        out.release(intArrayOf(KeyNames.MOUSE_LEFT))
        assertEquals(0, out.heldButtons().size)
        clock.advance(50)
        assertEquals(listOf("+${KeyEvent.KEYCODE_SHIFT_LEFT}", "+${KeyNames.MOUSE_LEFT}", "-${KeyEvent.KEYCODE_SHIFT_LEFT}",
                            "-${KeyNames.MOUSE_LEFT}"), sent)
    }

    @Test fun `mouse buttons are X's 1, 2 and 3, named as clicks, with a mouse for a sign`() {
        assertEquals(1, KeyNames.button(KeyNames.MOUSE_LEFT))
        assertEquals(2, KeyNames.button(KeyNames.MOUSE_MIDDLE))
        assertEquals(3, KeyNames.button(KeyNames.MOUSE_RIGHT))
        assertFalse(KeyNames.isMouse(KeyEvent.KEYCODE_E))
        assertEquals("Shift+Left click", KeyNames.label(intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT, KeyNames.MOUSE_LEFT)))
        assertEquals("Shift" to "Right click", KeyNames.legend(intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT, KeyNames.MOUSE_RIGHT)))
        assertEquals(KeyIcon.MOUSE_MIDDLE, KeyNames.sign(intArrayOf(KeyNames.MOUSE_MIDDLE)))
        assertEquals(null, KeyNames.sign(intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyNames.MOUSE_LEFT)))
        assertFalse(KeyNames.light(intArrayOf(KeyNames.MOUSE_LEFT)))
    }

    @Test fun `the mouse's keys are there to add, in the game's drawer, and the picker has its buttons`() {
        val mouse = Keys.controls(KeySets.GAME, trackpad = true).filter { it.codes.any(KeyNames::isMouse) }
        assertEquals(listOf("mouse-left", "mouse-right", "mouse-middle"), mouse.map { it.id })
        val left = mouse.first { it.id == "mouse-left" }
        val right = mouse.first { it.id == "mouse-right" }
        assertTrue(left.shown && left.inDrawer)
        assertTrue(right.shown && right.inDrawer)
        assertFalse(mouse.first { it.id == "mouse-middle" }.shown)
        val picked = KeyNames.KEYBOARD.flatten().map { it.first }
        assertTrue(listOf(KeyNames.MOUSE_LEFT, KeyNames.MOUSE_MIDDLE, KeyNames.MOUSE_RIGHT).all { it in picked })
        assertEquals(KeyNames.KEYBOARD[0].sumOf { it.second.toDouble() }, KeyNames.KEYBOARD.last().sumOf { it.second.toDouble() }, 0.001)
    }

    @Test fun `the stick holds nothing near its middle`() {
        assertEquals(0, Keys.stickDirections(0.2f, -0.1f, 1f))
    }

    @Test fun `the stick holds W, A, S or D each way, and two of them on a diagonal`() {
        assertEquals(DpadDir.UP.bit, Keys.stickDirections(0.05f, -0.9f, 1f))
        assertEquals(DpadDir.DOWN.bit, Keys.stickDirections(-0.05f, 0.9f, 1f))
        assertEquals(DpadDir.LEFT.bit, Keys.stickDirections(-1f, 0.1f, 1f))
        assertEquals(DpadDir.RIGHT.bit, Keys.stickDirections(0.9f, 0f, 1f))
        assertEquals(DpadDir.UP.bit or DpadDir.RIGHT.bit, Keys.stickDirections(0.6f, -0.6f, 1f))
        assertEquals(listOf(KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_D),
                     listOf(DpadDir.UP, DpadDir.LEFT, DpadDir.DOWN, DpadDir.RIGHT).map(Keys::stickCode))
    }

    @Test fun `the D-pad presses nothing in its middle, one arm straight on and two on a diagonal`() {
        assertEquals(0, DpadDir.aim(0.1f, 0.1f, 1f, 0.2f))
        assertEquals(DpadDir.DOWN.bit, DpadDir.aim(0.1f, 0.9f, 1f, 0.2f))
        assertEquals(DpadDir.DOWN.bit or DpadDir.LEFT.bit, DpadDir.aim(-5f, 5f, 10f, 0.2f))
    }

    @Test fun `keys, tools and drawers are keycaps, only keys and tools go in a drawer, and RS is the right stick`() {
        val controls = Keys.controls(KeySets.GAME, trackpad = true) + defaultControls()
        for (c in controls) {
            assertEquals(c.id, c.kind is Kind.Key || c.kind is Kind.ToolKey || c.kind is Kind.Drawer, c.kind.cap)
            assertEquals(c.id, c.kind is Kind.Key || c.kind is Kind.ToolKey, c.kind.fitsDrawer)
        }
        assertEquals(listOf("RS"), controls.filter { it.kind.isRightStick }.map { it.id })
    }

    @Test fun `a key brings its set and takes it away again, the game's set going back to itself`() {
        assertEquals("set-2", KeySets.next(KeySets.GAME, "set-2"))
        assertEquals(KeySets.GAME, KeySets.next("set-2", "set-2"))
        assertEquals(KeySets.GAME, KeySets.next("set-2", KeySets.GAME))
        assertEquals(KeySets.GAME, KeySets.next(KeySets.GAME, KeySets.GAME))
    }

    @Test fun `every key has its own id, something to send or a sign, and a name`() {
        assertEquals(Keys.catalog.size, Keys.catalog.map { it.id }.toSet().size)
        for (def in Keys.catalog) {
            when (def.kind) {
                Kind.Key -> assertTrue(def.id, def.codes.isNotEmpty())
                Kind.KeyStick, Kind.Trackpad -> {}
                else -> assertTrue(def.id, def.icon != null || def.label.isNotEmpty())
            }
            assertTrue(def.id, def.name.isNotEmpty())
            if (def.kind != Kind.Trackpad) assertTrue(def.id, def.units in Keys.WIDTHS.toList())
        }
    }

    @Test fun `the trackpad is in the game's keys with Touch on Box, as wide as the pad's box, and off them otherwise`() {
        val with = Keys.controls(KeySets.GAME, trackpad = true).first { it.kind == Kind.Trackpad }
        assertTrue(with.shown)
        assertEquals(Kind.Trackpad.HALF_WIDTH, with.units)
        assertFalse(Keys.controls(KeySets.GAME).first { it.kind == Kind.Trackpad }.shown)
        assertFalse(Keys.controls("set-1", trackpad = true).first { it.kind == Kind.Trackpad }.shown)
    }

    @Test fun `a key is named as on a keyboard, the modifiers first`() {
        assertEquals("Ctrl+Z", KeyNames.label(intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z)))
        assertEquals("Ctrl+Shift+F", KeyNames.label(KeyNames.withModifiers(
            listOf(KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_CTRL_LEFT), KeyEvent.KEYCODE_F)))
        assertEquals("Esc", KeyNames.label(intArrayOf(KeyEvent.KEYCODE_ESCAPE)))
        assertEquals("F11", KeyNames.label(intArrayOf(KeyEvent.KEYCODE_F11)))
        assertEquals("Shift", KeyNames.label(KeyNames.withModifiers(listOf(KeyEvent.KEYCODE_SHIFT_LEFT), KeyEvent.KEYCODE_SHIFT_LEFT)))
        assertEquals("Ctrl+Z", Keys.own("k1", intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z)).label)
    }

    @Test fun `letters have the pale cap, modifiers and combinations the dark one`() {
        assertTrue(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_E)))
        assertTrue(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_SPACE)))
        assertTrue(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_SLASH)))
        assertFalse(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_SHIFT_LEFT)))
        assertFalse(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_ESCAPE)))
        assertFalse(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_F1)))
        assertFalse(KeyNames.light(intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_Z)))
    }

    @Test fun `the picker's keyboard names every key it offers`() {
        val codes = KeyNames.KEYBOARD.flatten().map { it.first }.filter { it != KeyNames.GAP }
        assertEquals(codes.size, codes.toSet().size)
        for (code in codes) assertTrue("$code", KeyNames.name(code) != "?")
    }

    @Test fun `a width is the nearest a keycap has`() {
        assertEquals(1f, Keys.WIDTHS[Keys.widthIndex(1.1f)])
        assertEquals(2.25f, Keys.WIDTHS[Keys.widthIndex(2.3f)])
        assertEquals("6.25", Keys.widthName(Keys.WIDTHS[Keys.widthIndex(9f)]))
        assertEquals("2", Keys.widthName(2f))
    }

    @Test fun `each set shows its keys inside the frame, and the game's and the player's have the editor`() {
        for (set in listOf(KeySets.GAME, "set-1")) {
            val controls = Keys.controls(set)
            assertTrue(set, controls.any { it.shown })
            for (c in controls.filter { it.shown && !it.inDrawer }) {
                assertTrue("$set ${c.id}", c.x in 0f..1f && c.y in 0f..1f)
            }
            val shown = controls.filter { it.shown }
            assertNotNull(shown.find { it.id == Keys.DRAWER && !it.inDrawer })
            assertTrue(shown.any { (it.kind as? Kind.ToolKey)?.tool == Tool.ADJUST && it.inDrawer })
        }
        val game = Keys.controls(KeySets.GAME).filter { it.shown && !it.inDrawer }.map { it.id }
        assertEquals(listOf("esc", "stick", "jump", "shift", "ctrl", "q", "e", "r", "f", Keys.DRAWER), game)
        val keys = Keys.controls(KeySets.GAME)
        assertTrue(keys.first { it.id == "shift" }.latch)
        assertFalse(keys.first { it.id == "ctrl" }.latch)
    }

    @Test fun `the More drawer has drop, weapons, clicks, Enter and the editor's tools, and the player's has its tools`() {
        val game = Keys.controls(KeySets.GAME).filter { it.shown && it.drawer == Keys.DRAWER }.map { it.id }
        assertEquals(listOf("g", "1", "2", "mouse-left", "mouse-right", "enter", "keyboard", "edit", "hide"), game)
        val own = Keys.controls("set-1").filter { it.shown && it.drawer == Keys.DRAWER }.map { it.id }
        assertEquals(listOf("keyboard", "edit", "hide"), own)
    }

    @Test fun `2 is the next weapon and left click fires, as Cortex Command has them`() {
        val keys = Keys.controls(KeySets.GAME)
        val next = keys.first { it.id == "2" }
        assertEquals("2", next.label)
        assertEquals("Next weapon", next.name)
        val fire = keys.first { it.id == "mouse-left" }
        assertEquals("Left click", fire.label)
        assertEquals("Fire", fire.name)
        assertTrue(fire.inDrawer)
        val pie = keys.first { it.id == "mouse-right" }
        assertEquals("Pie menu", pie.name)
        assertTrue(pie.inDrawer)
    }

    @Test fun `the keys keep off the middle third, where the game is`() {
        for (set in KeySets.BUILT_IN.keys) {
            for (c in Keys.controls(set).filter { it.shown && !it.inDrawer && it.kind is Kind.Key }) {
                assertTrue("$set ${c.id} at ${c.x}", c.x < 0.5f || c.x > 0.64f)
            }
        }
    }

    @Test fun `the pad's play tools are in its More drawer, which can't be removed`() {
        val controls = defaultControls()
        val more = controls.single { it.kind is Kind.Drawer }
        val tools = controls.filter { it.kind is Kind.ToolKey }
        assertEquals(listOf(Tool.ADJUST, Tool.KEYBOARD, Tool.HIDE), tools.map { (it.kind as Kind.ToolKey).tool })
        assertTrue(tools.all { it.drawer == more.id && it.shown })
        assertTrue(Keys.kept(more) && tools.all(Keys::kept))
    }

    @Test fun `Map, More and Menu share the top row, mirrored, a touch on one never landing on another`() {
        val row = defaultControls().filter { it.id in setOf("VIEW", Keys.DRAWER, "MENU") }.sortedBy { it.defaultX }
        assertEquals(listOf("VIEW", Keys.DRAWER, "MENU"), row.map { it.id })
        assertTrue(row.all { it.defaultY == row[0].defaultY && it.anchor == Anchor.TOP })
        assertEquals(1f, row[0].defaultX + row[2].defaultX, 0.0001f)
        for ((a, b) in row.zipWithNext()) {
            val apart = (b.defaultX - a.defaultX) * 2.2f
            assertTrue(apart > (a.size * a.kind.reach + b.size * b.kind.reach) / 2)
        }
    }
}
