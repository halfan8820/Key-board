package com.example.hid

/**
 * Standard USB/Bluetooth HID Usage Page 0x07 (Keyboard/Keypad) definitions.
 */
object HidModifiers {
    const val NONE: Int = 0x00
    const val CTRL: Int = 0x01
    const val SHIFT: Int = 0x02
    const val ALT: Int = 0x04
    const val META: Int = 0x08

    fun format(modifiers: Int): List<String> = buildList {
        if ((modifiers and CTRL) != 0) add("CTRL")
        if ((modifiers and SHIFT) != 0) add("SHIFT")
        if ((modifiers and ALT) != 0) add("ALT")
        if ((modifiers and META) != 0) add("CMD")
    }

    fun toggle(current: Int, flag: Int): Int = current xor flag
}

enum class KeyCategory(val displayName: String) {
    LETTERS("Letters"),
    NUMBERS("Numbers"),
    EDITING("Editing & Nav"),
    FUNCTION("Function"),
    SYMBOLS("Symbols")
}

data class HidKeySpec(
    val code: Int,
    val name: String,
    val shortName: String,
    val category: KeyCategory
)

data class KeyPreset(
    val label: String,
    val subtitle: String,
    val modifiers: Int,
    val keyCode: Int,
    val colorKey: String
)

object HidKeyCatalog {

    val allKeys: List<HidKeySpec> = buildList {
        // Letters A-Z (0x04..0x1D)
        for (i in 0 until 26) {
            val letter = ('A' + i).toString()
            add(HidKeySpec(0x04 + i, letter, letter, KeyCategory.LETTERS))
        }

        // Numbers 1-9, 0 (0x1E..0x27)
        for (i in 1..9) {
            add(HidKeySpec(0x1E + (i - 1), i.toString(), i.toString(), KeyCategory.NUMBERS))
        }
        add(HidKeySpec(0x27, "0", "0", KeyCategory.NUMBERS))

        // Editing & Navigation
        add(HidKeySpec(0x2C, "Space", "SPACE", KeyCategory.EDITING))
        add(HidKeySpec(0x28, "Enter", "ENTER", KeyCategory.EDITING))
        add(HidKeySpec(0x2A, "Backspace", "BKSP", KeyCategory.EDITING))
        add(HidKeySpec(0x4C, "Delete", "DEL", KeyCategory.EDITING))
        add(HidKeySpec(0x2B, "Tab", "TAB", KeyCategory.EDITING))
        add(HidKeySpec(0x29, "Escape", "ESC", KeyCategory.EDITING))
        add(HidKeySpec(0x52, "Up Arrow", "UP", KeyCategory.EDITING))
        add(HidKeySpec(0x51, "Down Arrow", "DOWN", KeyCategory.EDITING))
        add(HidKeySpec(0x50, "Left Arrow", "LEFT", KeyCategory.EDITING))
        add(HidKeySpec(0x4F, "Right Arrow", "RIGHT", KeyCategory.EDITING))
        add(HidKeySpec(0x4A, "Home", "HOME", KeyCategory.EDITING))
        add(HidKeySpec(0x4D, "End", "END", KeyCategory.EDITING))
        add(HidKeySpec(0x4B, "Page Up", "PGUP", KeyCategory.EDITING))
        add(HidKeySpec(0x4E, "Page Down", "PGDN", KeyCategory.EDITING))
        add(HidKeySpec(0x49, "Insert", "INS", KeyCategory.EDITING))
        add(HidKeySpec(0x46, "Print Screen", "PRTSC", KeyCategory.EDITING))

        // Function Keys F1-F12 (0x3A..0x45)
        for (i in 1..12) {
            add(HidKeySpec(0x3A + (i - 1), "F$i", "F$i", KeyCategory.FUNCTION))
        }

        // Symbols
        add(HidKeySpec(0x2D, "Minus (-)", "-", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x2E, "Equals (=)", "=", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x2F, "Left Bracket ([)", "[", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x30, "Right Bracket (])", "]", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x31, "Backslash (\\)", "\\", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x33, "Semicolon (;)", ";", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x34, "Quote (')", "'", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x35, "Grave (`)", "`", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x36, "Comma (,)", ",", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x37, "Period (.)", ".", KeyCategory.SYMBOLS))
        add(HidKeySpec(0x38, "Slash (/)", "/", KeyCategory.SYMBOLS))
    }

    private val keyMap: Map<Int, HidKeySpec> = allKeys.associateBy { it.code }

    fun findByCode(code: Int): HidKeySpec =
        keyMap[code] ?: HidKeySpec(0x2C, "Space", "SPACE", KeyCategory.EDITING)

    fun keysForCategory(category: KeyCategory): List<HidKeySpec> =
        allKeys.filter { it.category == category }

    fun formatCombo(modifiers: Int, keyCode: Int): String {
        val parts = HidModifiers.format(modifiers).toMutableList()
        parts.add(findByCode(keyCode).shortName)
        return parts.joinToString(" + ")
    }

    fun formatHex(modifiers: Int, keyCode: Int): String {
        val modHex = "0x%02X".format(modifiers and 0xFF)
        val keyHex = "0x%02X".format(keyCode and 0xFF)
        return "$modHex · $keyHex"
    }

    /**
     * Built-in quick presets showcasing single keys and video editing shortcuts.
     */
    val presets: List<KeyPreset> = listOf(
        KeyPreset("SPACE", "Play / Pause", HidModifiers.NONE, 0x2C, "orange"),
        KeyPreset("C", "Cut / Razor Tool", HidModifiers.NONE, 0x06, "cyan"),
        KeyPreset("UNDO", "Step Backward", HidModifiers.CTRL, 0x1D, "amber"),
        KeyPreset("REDO", "Step Forward", HidModifiers.CTRL or HidModifiers.SHIFT, 0x1D, "indigo"),
        KeyPreset("COPY", "Copy Selection", HidModifiers.CTRL, 0x06, "mint"),
        KeyPreset("PASTE", "Paste Clipboard", HidModifiers.CTRL, 0x19, "mint"),
        KeyPreset("SAVE", "Quick Save", HidModifiers.CTRL, 0x16, "crimson"),
        KeyPreset("ENTER", "Confirm / Return", HidModifiers.NONE, 0x28, "orange"),
        KeyPreset("DEL", "Ripple Delete", HidModifiers.NONE, 0x4C, "crimson"),
        KeyPreset("NEXT", "Next Frame", HidModifiers.NONE, 0x4F, "cyan")
    )
}
