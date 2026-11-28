package moe.nea.firmament.keybindings

/**
 * Translates input ids saved by versions that used GLFW (before Minecraft 26.3 moved to SDL).
 */
object LegacyGlfwInput {
	private val keyToSdlScancode: Map<Int, Int> = buildMap {
		for (i in 0..25) put(65 + i, 4 + i) // A-Z
		put(48, 39) // 0
		for (i in 1..9) put(48 + i, 29 + i) // 1-9
		put(32, 44) // space
		put(39, 52) // apostrophe
		put(44, 54) // comma
		put(45, 45) // minus
		put(46, 55) // period
		put(47, 56) // slash
		put(59, 51) // semicolon
		put(61, 46) // equal
		put(91, 47) // left bracket
		put(92, 49) // backslash
		put(93, 48) // right bracket
		put(96, 53) // grave accent
		put(256, 41) // escape
		put(257, 40) // enter
		put(258, 43) // tab
		put(259, 42) // backspace
		put(260, 73) // insert
		put(261, 76) // delete
		put(262, 79) // right
		put(263, 80) // left
		put(264, 81) // down
		put(265, 82) // up
		put(266, 75) // page up
		put(267, 78) // page down
		put(268, 74) // home
		put(269, 77) // end
		put(280, 57) // caps lock
		put(281, 71) // scroll lock
		put(282, 83) // num lock
		put(283, 70) // print screen
		put(284, 72) // pause
		for (i in 0..11) put(290 + i, 58 + i) // F1-F12
		for (i in 0..11) put(302 + i, 104 + i) // F13-F24
		put(320, 98) // keypad 0
		for (i in 1..9) put(320 + i, 88 + i) // keypad 1-9
		put(330, 99) // keypad decimal
		put(331, 84) // keypad divide
		put(332, 85) // keypad multiply
		put(333, 86) // keypad subtract
		put(334, 87) // keypad add
		put(335, 88) // keypad enter
		put(336, 103) // keypad equal
		put(340, 225) // left shift
		put(341, 224) // left control
		put(342, 226) // left alt
		put(343, 227) // left super
		put(344, 229) // right shift
		put(345, 228) // right control
		put(346, 230) // right alt
		put(347, 231) // right super
		put(348, 101) // menu
	}

	fun keyToButton(glfwKey: Int): GenericInputButton {
		val scancode = keyToSdlScancode[glfwKey] ?: return GenericInputButton.Unbound
		return GenericInputButton.ofKey(scancode)
	}

	/**
	 * GLFW numbers buttons left, right, middle from 0; SDL numbers them left, middle, right from 1.
	 */
	fun mouseToSdl(glfwButton: Int): Int = when (glfwButton) {
		0 -> 1
		1 -> 3
		2 -> 2
		else -> glfwButton + 1
	}
}
