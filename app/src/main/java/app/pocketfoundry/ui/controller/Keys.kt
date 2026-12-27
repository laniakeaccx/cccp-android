package app.pocketfoundry.ui.controller

import android.os.SystemClock
import android.view.KeyEvent
import app.pocketfoundry.core.controller.DpadDir
import app.pocketfoundry.core.system.mainHandler
import kotlin.math.abs

object KeySets {
    const val PAD = "pad"
    const val GAME = "game"
    val BUILT_IN = mapOf(GAME to "In game")
    const val OWN = "set-"

    fun next(current: String, target: String) = if (target == GAME || current == target) GAME else target
}

enum class KeyIcon(val path: String, val stroke: Float = 2f) {
    KEYBOARD("M3.5 5h13A1.5 1.5 0 0 1 18 6.5v7a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 2 13.5v-7A1.5 1.5 0 0 1 3.5 5zM5 8h1M8 8h1M11 8h1M14 8h1M6 12h8"),
    DOTS("M4 10h.01M10 10h.01M16 10h.01", stroke = 3.4f),
    EDIT("M3 6h14M3 10h14M3 14h14M7 4.5v3M13 8.5v3M9 12.5v3"),
    HIDE("M2 10s3-6 8-6 8 6 8 6-3 6-8 6-8-6-8-6zM10 7.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5M4 16L16 4"),
    STICK("M10 3a7 7 0 1 0 0 14a7 7 0 1 0 0-14M10 7a3 3 0 1 0 0 6a3 3 0 1 0 0-6"),
    PLUS("M10 4v12M4 10h12", stroke = 2.4f),
    MINUS("M4 10h12", stroke = 2.4f),
    SHOW("M2 10s3-6 8-6 8 6 8 6-3 6-8 6-8-6-8-6zM10 7.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5"),
    ADD("M5.5 3.5h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2h-9a2 2 0 0 1-2-2v-9a2 2 0 0 1 2-2zM10 7v6M7 10h6"),
    REMOVE("M4 6.2h12M8 3.7h4M5.8 7.9l1.05 8.75h6.3l1.05-8.75"),
    OPACITY("M10 4.4a5.6 5.6 0 1 0 0 11.2a5.6 5.6 0 1 0 0-11.2M10 4.4v11.2M7.4 5.1v9.8M5.2 7v6"),
    RESET("M12.63 5.45A5.25 5.25 0 1 1 6.63 5.98M12.63 5.45l.5-2.8M12.63 5.45l2.97.7"),
    DONE("M4.75 10.35l3.85 3.85l7-8.05"),
    TOUCH("M8.61 6.22a1.39 1.39 0 0 1 2.78 0v3.65l2.39.51l1.51 1.26v3.02l-1.51 2.27h-4.41l-2.52-2.65l-1.39-2.39" +
          "l.76-.76l2.39.89zM6.92 4.78a3.4 3.4 0 0 1 6.16 0"),
    UP("M10 15.5v-11M5.5 9L10 4.5L14.5 9", stroke = 2.2f),
    DOWN("M10 4.5v11M5.5 11L10 15.5L14.5 11", stroke = 2.2f),
    LEFT("M15.5 10h-11M9 5.5L4.5 10L9 14.5", stroke = 2.2f),
    RIGHT("M4.5 10h11M11 5.5L15.5 10L11 14.5", stroke = 2.2f),
    MOUSE_LEFT("$MOUSE_BODY$MOUSE_SPLIT M6.6 5v2.2M8.3 3.6v3.6", stroke = 1.8f),
    MOUSE_MIDDLE("$MOUSE_BODY M10 3.8v3", stroke = 1.8f),
    MOUSE_RIGHT("$MOUSE_BODY$MOUSE_SPLIT M13.4 5v2.2M11.7 3.6v3.6", stroke = 1.8f);

    companion object {
        const val BOX = 20f
    }
}

// An enum's own constants can't be used in its entries.
private const val MOUSE_BODY = "M10 1.5a6 6 0 0 1 6 6v5a6 6 0 0 1-12 0v-5a6 6 0 0 1 6-6zM4 8.5h12"
private const val MOUSE_SPLIT = "M10 1.5v7"

object KeyNames {
    val MODIFIERS = intArrayOf(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_ALT_LEFT)

    /** Android has no key codes below 0; X's buttons are 1 left, 2 middle, 3 right. */
    const val MOUSE_LEFT = -1
    const val MOUSE_MIDDLE = -2
    const val MOUSE_RIGHT = -3

    fun isMouse(code: Int) = code < 0

    fun button(code: Int) = -code

    private val names: Map<Int, String> = buildMap {
        for (i in 0..25) put(KeyEvent.KEYCODE_A + i, ('A' + i).toString())
        for (i in 0..9) put(KeyEvent.KEYCODE_0 + i, i.toString())
        for (i in 1..12) put(KeyEvent.KEYCODE_F1 + i - 1, "F$i")
        putAll(mapOf(
            KeyEvent.KEYCODE_ESCAPE to "Esc", KeyEvent.KEYCODE_TAB to "Tab", KeyEvent.KEYCODE_SPACE to "Space",
            KeyEvent.KEYCODE_ENTER to "Enter", KeyEvent.KEYCODE_DEL to "Backspace", KeyEvent.KEYCODE_FORWARD_DEL to "Delete",
            KeyEvent.KEYCODE_INSERT to "Insert", KeyEvent.KEYCODE_MOVE_HOME to "Home", KeyEvent.KEYCODE_MOVE_END to "End",
            KeyEvent.KEYCODE_PAGE_UP to "PgUp", KeyEvent.KEYCODE_PAGE_DOWN to "PgDn", KeyEvent.KEYCODE_DPAD_UP to "Up",
            KeyEvent.KEYCODE_DPAD_DOWN to "Down", KeyEvent.KEYCODE_DPAD_LEFT to "Left",
            KeyEvent.KEYCODE_DPAD_RIGHT to "Right", KeyEvent.KEYCODE_GRAVE to "`", KeyEvent.KEYCODE_MINUS to "-",
            KeyEvent.KEYCODE_EQUALS to "=", KeyEvent.KEYCODE_LEFT_BRACKET to "[", KeyEvent.KEYCODE_RIGHT_BRACKET to "]",
            KeyEvent.KEYCODE_BACKSLASH to "\\", KeyEvent.KEYCODE_SEMICOLON to ";", KeyEvent.KEYCODE_APOSTROPHE to "'",
            KeyEvent.KEYCODE_COMMA to ",", KeyEvent.KEYCODE_PERIOD to ".", KeyEvent.KEYCODE_SLASH to "/",
            KeyEvent.KEYCODE_CAPS_LOCK to "Caps", KeyEvent.KEYCODE_SHIFT_LEFT to "Shift",
            KeyEvent.KEYCODE_CTRL_LEFT to "Ctrl", KeyEvent.KEYCODE_ALT_LEFT to "Alt",
            MOUSE_LEFT to "Left click", MOUSE_MIDDLE to "Middle click", MOUSE_RIGHT to "Right click",
        ))
    }

    private val light: Set<Int> = names.keys.filter { code ->
        code in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z || code in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ||
            names.getValue(code).length == 1 || code == KeyEvent.KEYCODE_SPACE
    }.toSet()

    const val GAP = 0
    val KEYBOARD: List<List<Pair<Int, Float>>> = listOf(
        listOf(KeyEvent.KEYCODE_ESCAPE to 1f, GAP to 1f) + (1..4).fn() + listOf(GAP to 0.5f) + (5..8).fn() +
            listOf(GAP to 0.5f) + (9..12).fn() + listOf(GAP to 3.5f),
        listOf(KeyEvent.KEYCODE_GRAVE to 1f) + "1234567890".keys() +
            listOf(KeyEvent.KEYCODE_MINUS to 1f, KeyEvent.KEYCODE_EQUALS to 1f, KeyEvent.KEYCODE_DEL to 2f, GAP to 1.5f,
                   KeyEvent.KEYCODE_MOVE_HOME to 1f, KeyEvent.KEYCODE_PAGE_UP to 1f),
        listOf(KeyEvent.KEYCODE_TAB to 1.5f) + "QWERTYUIOP".keys() +
            listOf(KeyEvent.KEYCODE_LEFT_BRACKET to 1f, KeyEvent.KEYCODE_RIGHT_BRACKET to 1f,
                   KeyEvent.KEYCODE_BACKSLASH to 1.5f, GAP to 0.5f, KeyEvent.KEYCODE_FORWARD_DEL to 1f,
                   KeyEvent.KEYCODE_MOVE_END to 1f, KeyEvent.KEYCODE_PAGE_DOWN to 1f),
        listOf(KeyEvent.KEYCODE_CAPS_LOCK to 1.75f) + "ASDFGHJKL".keys() +
            listOf(KeyEvent.KEYCODE_SEMICOLON to 1f, KeyEvent.KEYCODE_APOSTROPHE to 1f, KeyEvent.KEYCODE_ENTER to 2.25f),
        listOf(KeyEvent.KEYCODE_SHIFT_LEFT to 2.25f) + "ZXCVBNM".keys() +
            listOf(KeyEvent.KEYCODE_COMMA to 1f, KeyEvent.KEYCODE_PERIOD to 1f, KeyEvent.KEYCODE_SLASH to 1f,
                   GAP to 4.25f, KeyEvent.KEYCODE_DPAD_UP to 1f),
        listOf(KeyEvent.KEYCODE_CTRL_LEFT to 1.25f, KeyEvent.KEYCODE_ALT_LEFT to 1.25f, KeyEvent.KEYCODE_SPACE to 6.25f,
               GAP to 1.25f, MOUSE_LEFT to 1f, MOUSE_MIDDLE to 1f, MOUSE_RIGHT to 1f, GAP to 2.5f,
               KeyEvent.KEYCODE_DPAD_LEFT to 1f, KeyEvent.KEYCODE_DPAD_DOWN to 1f, KeyEvent.KEYCODE_DPAD_RIGHT to 1f),
    )

    private fun IntRange.fn() = map { (KeyEvent.KEYCODE_F1 + it - 1) to 1f }
    private fun String.keys() = map { (if (it.isDigit()) KeyEvent.KEYCODE_0 + (it - '0') else KeyEvent.KEYCODE_A + (it - 'A')) to 1f }

    fun name(code: Int) = names[code] ?: "?"

    fun legend(name: String, units: Float) = if (units < 1.5f) SHORT[name] ?: name else name

    private val SHORT = mapOf("Backspace" to "Bksp", "Delete" to "Del")

    fun sign(codes: IntArray): KeyIcon? = when (codes.singleOrNull()) {
        KeyEvent.KEYCODE_DPAD_UP -> KeyIcon.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> KeyIcon.DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> KeyIcon.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> KeyIcon.RIGHT
        MOUSE_LEFT -> KeyIcon.MOUSE_LEFT
        MOUSE_MIDDLE -> KeyIcon.MOUSE_MIDDLE
        MOUSE_RIGHT -> KeyIcon.MOUSE_RIGHT
        else -> null
    }

    fun label(codes: IntArray): String {
        val mods = MODIFIERS.filter { it in codes }
        val rest = codes.filter { it !in MODIFIERS }
        return (mods + rest).joinToString("+", transform = ::name)
    }

    fun legend(codes: IntArray): Pair<String, String> {
        val mods = MODIFIERS.filter { it in codes }
        val rest = codes.filter { it !in MODIFIERS }
        return if (mods.isEmpty() || rest.isEmpty()) "" to label(codes)
               else mods.joinToString("+", transform = ::name) to rest.joinToString("+", transform = ::name)
    }

    fun light(codes: IntArray) = codes.size == 1 && codes[0] in light

    fun withModifiers(modifiers: Collection<Int>, key: Int): IntArray =
        (MODIFIERS.filter { it in modifiers && it != key } + key).toIntArray()
}

/** Two keys can both hold Ctrl (a latched Ctrl and Undo's Ctrl+Z). */
class KeyOut(private val now: () -> Long = { SystemClock.uptimeMillis() },
             private val schedule: (Runnable, Long) -> Unit = { runnable, delay -> mainHandler.postDelayed(runnable, delay) },
             private val cancel: (Runnable) -> Unit = { mainHandler.removeCallbacks(it) },
             private val send: (code: Int, down: Boolean) -> Unit) {
    private val held = LinkedHashMap<Int, Int>()
    private val pressedAt = HashMap<Int, Long>()
    /** A game that polls its keys once a frame misses a tap that is gone by then: the release waits for its turn. */
    private val lateRelease = HashMap<Int, Runnable>()

    fun press(codes: IntArray) {
        for (code in codes) {
            val count = held[code] ?: 0
            held[code] = count + 1
            if (count == 0) {
                // A release still waiting goes first, so that this press is a new one.
                lateRelease.remove(code)?.let {
                    cancel(it)
                    send(code, false)
                }
                pressedAt[code] = now()
                send(code, true)
            }
        }
    }

    fun release(codes: IntArray) {
        for (i in codes.indices.reversed()) {
            val code = codes[i]
            val count = held[code] ?: continue
            if (count > 1) held[code] = count - 1
            else {
                held.remove(code)
                sendUp(code)
            }
        }
    }

    fun releaseAll() {
        val codes = held.keys.toList()
        held.clear()
        pressedAt.clear()
        for ((code, later) in lateRelease.toList()) {
            cancel(later)
            send(code, false)
        }
        lateRelease.clear()
        for (i in codes.indices.reversed()) send(codes[i], false)
    }

    fun isHeld(code: Int) = code in held

    fun heldButtons(): IntArray = held.keys.filter(KeyNames::isMouse).toIntArray()

    private fun sendUp(code: Int) {
        val wait = (pressedAt[code] ?: 0L) + MIN_HOLD_MS - now()
        if (wait <= 0) {
            pressedAt.remove(code)
            send(code, false)
            return
        }
        val later = Runnable {
            lateRelease.remove(code)
            pressedAt.remove(code)
            send(code, false)
        }
        lateRelease[code] = later
        schedule(later, wait)
    }

    private companion object {
        const val MIN_HOLD_MS = 50L
    }
}

object Keys {
    class Place(val x: Float, val y: Float, val drawer: String? = null)

    class Def(
        val id: String,
        val kind: Kind,
        val name: String,
        val codes: IntArray = IntArray(0),
        val icon: KeyIcon? = null,
        val label: String = "",
        val units: Float = 1f,
        val size: Float = KEY,
        val latch: Boolean = false,
        val shows: String? = null,
        val places: Map<String, Place> = emptyMap(),
    )

    private fun key(id: String, name: String, vararg codes: Int, units: Float = 1f,
                    latch: Boolean = false, shows: String? = null, places: Map<String, Place> = emptyMap()) =
        Def(id, Kind.Key, name, codes, units = units, latch = latch, shows = shows, places = places)

    private fun inDrawer(drawer: String, vararg sets: String) = sets.associateWith { Place(0f, 0f, drawer) }
    private fun at(x: Float, y: Float, vararg sets: String) = sets.associateWith { Place(x, y) }

    // Cortex Command's own scheme, "Mouse + WASD": the mouse aims, left click fires, right click holds the pie menu,
    // W jumps, Ctrl crouches, Shift runs, Q and E cycle, R reloads, F picks up, G drops, 1 and 2 change weapon.
    // On the game itself a tap clicks, a drag aims and fires, a long press holds the right button, two fingers are Esc.
    private const val OWN_SETS = "*"
    private const val ROW_Y = 0.0799f
    private const val EDGE_X = 0.935f
    private const val NEAR_X = 0.30f

    val catalog: List<Def> = listOf(
        key("esc", "Menu", KeyEvent.KEYCODE_ESCAPE, places = at(0.44f, ROW_Y, KeySets.GAME)),
        Def("stick", Kind.KeyStick, "Move", icon = KeyIcon.STICK, size = STICK,
            places = at(0.095f, 0.66f, KeySets.GAME, OWN_SETS)),
        key("jump", "Jump", KeyEvent.KEYCODE_W, places = at(NEAR_X, 0.36f, KeySets.GAME)),
        key("shift", "Run", KeyEvent.KEYCODE_SHIFT_LEFT, latch = true, places = at(NEAR_X, 0.54f, KeySets.GAME)),
        key("ctrl", "Crouch", KeyEvent.KEYCODE_CTRL_LEFT, places = at(NEAR_X, 0.72f, KeySets.GAME)),
        key("q", "Previous", KeyEvent.KEYCODE_Q, places = at(EDGE_X, 0.46f, KeySets.GAME)),
        key("e", "Next", KeyEvent.KEYCODE_E, places = at(EDGE_X, 0.60f, KeySets.GAME)),
        key("r", "Reload", KeyEvent.KEYCODE_R, places = at(EDGE_X, 0.74f, KeySets.GAME)),
        key("f", "Pick up", KeyEvent.KEYCODE_F, places = at(EDGE_X, 0.88f, KeySets.GAME)),
        key("g", "Drop", KeyEvent.KEYCODE_G, places = inDrawer(DRAWER, KeySets.GAME)),
        key("1", "Last weapon", KeyEvent.KEYCODE_1, places = inDrawer(DRAWER, KeySets.GAME)),
        key("2", "Next weapon", KeyEvent.KEYCODE_2, places = inDrawer(DRAWER, KeySets.GAME)),
        key("mouse-left", "Fire", KeyNames.MOUSE_LEFT, places = inDrawer(DRAWER, KeySets.GAME)),
        key("mouse-right", "Pie menu", KeyNames.MOUSE_RIGHT, places = inDrawer(DRAWER, KeySets.GAME)),
        key("enter", "Enter", KeyEvent.KEYCODE_ENTER, places = inDrawer(DRAWER, KeySets.GAME)),
        key("v", "Hotkey V", KeyEvent.KEYCODE_V),
        key("b", "Hotkey B", KeyEvent.KEYCODE_B),
        key("x", "Hotkey X", KeyEvent.KEYCODE_X),
        key("o", "Hotkey O", KeyEvent.KEYCODE_O),
        key("tab", "Tab", KeyEvent.KEYCODE_TAB),
        key("mouse-middle", "Middle click", KeyNames.MOUSE_MIDDLE),
        Def("keyboard", Kind.ToolKey(Tool.KEYBOARD), "Keyboard", icon = KeyIcon.KEYBOARD,
            places = inDrawer(DRAWER, KeySets.GAME, OWN_SETS)),
        Def("edit", Kind.ToolKey(Tool.ADJUST), "Edit keys", icon = KeyIcon.EDIT,
            places = inDrawer(DRAWER, KeySets.GAME, OWN_SETS)),
        Def("hide", Kind.ToolKey(Tool.HIDE), "Hide keys", icon = KeyIcon.HIDE,
            places = inDrawer(DRAWER, KeySets.GAME, OWN_SETS)),
        Def(DRAWER, Kind.Drawer(), "More", icon = KeyIcon.DOTS,
            places = at(0.56f, ROW_Y, KeySets.GAME, OWN_SETS)),
        Def("trackpad", Kind.Trackpad, "Trackpad", units = Kind.Trackpad.HALF_WIDTH, size = TRACKPAD,
            places = at(0.62f, 0.50f, KeySets.GAME)),
    )

    fun controls(set: String, trackpad: Boolean = false): List<Control> = catalog.map { def ->
        val place = (def.places[set] ?: def.places[OWN_SETS].takeIf { set.startsWith(KeySets.OWN) })
            ?.takeIf { trackpad || def.kind !is Kind.Trackpad }
        Control(def.id, def.kind, place?.takeIf { it.drawer == null }?.x ?: NEW_X,
                place?.takeIf { it.drawer == null }?.y ?: NEW_Y, def.size, label = def.label, name = def.name,
                keyIcon = def.icon, defaultShown = place != null, defaultDrawer = place?.drawer,
                defaultLatch = def.latch, defaultCodes = def.codes, defaultShows = def.shows,
                defaultUnits = def.units)
    }

    fun own(id: String, codes: IntArray, units: Float = 1f, shows: String? = null) =
        Control(id, Kind.Key, NEW_X, NEW_Y, KEY, name = KeyNames.label(codes),
                defaultCodes = codes, defaultShows = shows, defaultUnits = units, own = true)

    fun stickDirections(dx: Float, dy: Float, r: Float) = DpadDir.aim(dx, dy, r, STICK_DEAD_ZONE)

    fun stickCode(dir: DpadDir) = when (dir) {
        DpadDir.UP -> KeyEvent.KEYCODE_W
        DpadDir.DOWN -> KeyEvent.KEYCODE_S
        DpadDir.LEFT -> KeyEvent.KEYCODE_A
        DpadDir.RIGHT -> KeyEvent.KEYCODE_D
    }

    val LONG_PRESSES = intArrayOf(300, 500, 1000)

    /** The caps are rendered only in these widths (kc-pearl-1.25). */
    val WIDTHS = floatArrayOf(1f, 1.25f, 1.5f, 1.75f, 2f, 2.25f, 2.75f, 6.25f)

    fun widthName(units: Float) = if (units % 1f == 0f) units.toInt().toString() else units.toString()

    fun widthIndex(units: Float): Int {
        var best = 0
        for (i in WIDTHS.indices) if (abs(WIDTHS[i] - units) < abs(WIDTHS[best] - units)) best = i
        return best
    }

    const val DRAWER = "more"
    /** The drawer holds the way into the editor, and the editor's tools are in it. */
    fun kept(c: Control) = c.id == DRAWER || c.kind is Kind.ToolKey

    /**
     * Android and Apple ask 48 dp of a thumb's target (a phone is 1440 px, 384 dp tall sideways); the caps are rendered
     * at it (art/controls/controls.py UNIT).
     */
    const val KEY = 0.125f
    private const val STICK = 0.27f
    private const val TRACKPAD = 0.24f
    const val TOP_Y = ROW_Y
    const val BACK_X = 0.2683f
    private const val NEW_X = 0.5f
    private const val NEW_Y = 0.5f
    private const val STICK_DEAD_ZONE = 0.3f
}
