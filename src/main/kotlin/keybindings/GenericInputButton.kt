package moe.nea.firmament.keybindings

import java.nio.FloatBuffer
import org.lwjgl.sdl.SDLMouse
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.put
import net.minecraft.client.Minecraft
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.InputWithModifiers
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonInfo
import com.mojang.blaze3d.platform.InputConstants
import com.mojang.blaze3d.platform.MacosUtil
import net.minecraft.network.chat.Component
import moe.nea.firmament.util.MC
import moe.nea.firmament.util.mc.InitLevel

@Serializable(with = GenericInputButton.Serializer::class)
sealed interface GenericInputButton {

	object Serializer : KSerializer<GenericInputButton> {
		override val descriptor: SerialDescriptor
			get() = SerialDescriptor("Firmament:GenericInputButton", JsonElement.serializer().descriptor)

		override fun serialize(
			encoder: Encoder,
			value: GenericInputButton
		) {
			JsonElement.serializer().serialize(
				encoder,
				when (value) {
					is KeyCodeButton -> buildJsonObject { put("sdlKey", value.key) }
					is MouseButton -> buildJsonObject { put("sdlMouse", value.mouseButton) }
					Unbound -> JsonNull
				})
		}

		override fun deserialize(decoder: Decoder): GenericInputButton {
			val element = JsonElement.serializer().deserialize(decoder)
			if (element is JsonNull)
				return Unbound
			require(element is JsonObject)
			(element["sdlKey"] as? JsonPrimitive)?.let {
				return KeyCodeButton(it.int)
			}
			(element["sdlMouse"] as? JsonPrimitive)?.let {
				return MouseButton(it.int)
			}
			// Bindings saved before the GLFW -> SDL switch in 26.3
			(element["keyCode"] as? JsonPrimitive)?.let {
				return LegacyGlfwInput.keyToButton(it.int)
			}
			(element["mouse"] as? JsonPrimitive)?.let {
				return MouseButton(LegacyGlfwInput.mouseToSdl(it.int))
			}
			// Platform specific scancodes can not be translated.
			if (element["scanCode"] != null)
				return Unbound
			error("Could not parse GenericInputButton: $element")
		}
	}

	companion object {

		fun of(event: KeyEvent) = ofKey(event.input())
		fun escape() = ofKey(InputConstants.KEY_ESCAPE)

		/**
		 * @param key an SDL scancode, as used by the `InputConstants.KEY_*` constants and [KeyEvent.input]
		 */
		fun ofKey(key: Int): GenericInputButton = if (key == UNKNOWN_KEY) Unbound else KeyCodeButton(key)
		fun unbound(): GenericInputButton = Unbound
		fun mouse(mouseButton: Int): GenericInputButton = MouseButton(mouseButton)
		private const val UNKNOWN_KEY = 0
	}

	data object Unbound : GenericInputButton {
		override fun toInputKey(): InputConstants.Key {
			return InputConstants.UNKNOWN
		}

		override fun isBound(): Boolean {
			return false
		}

		override fun isPressed(): Boolean {
			return false
		}
	}

	data class MouseButton(
		val mouseButton: Int
	) : GenericInputButton {
		override fun toInputKey(): InputConstants.Key {
			return InputConstants.Type.MOUSE.getOrCreate(mouseButton)
		}

		override fun isPressed(): Boolean {
			// Vanilla only tracks the first three buttons
			val buttons = SDLMouse.SDL_GetMouseState(null as FloatBuffer?, null as FloatBuffer?)
			return buttons and (1 shl (mouseButton - 1)) != 0
		}
	}

	/**
	 * @param key an SDL scancode, as used by the `InputConstants.KEY_*` constants
	 */
	data class KeyCodeButton(
		val key: Int
	) : GenericInputButton {
		override fun toInputKey(): InputConstants.Key {
			return InputConstants.Type.KEYBOARD.getOrCreate(key)
		}

		override fun isPressed(): Boolean {
			return InputConstants.isKeyDown(key)
		}

		override fun isCtrl(): Boolean {
			return key in InputModifiers.controlKeys
		}

		override fun isAlt(): Boolean {
			return key in InputModifiers.altKeys
		}

		override fun isShift(): Boolean {
			return key in InputModifiers.shiftKeys
		}

		override fun isSuper(): Boolean {
			return key in InputModifiers.superKeys
		}
	}

	fun isBound() = true

	fun isModifier() = isCtrl() || isAlt() || isSuper() || isShift()
	fun isCtrl() = false
	fun isAlt() = false
	fun isSuper() = false
	fun isShift() = false

	fun toInputKey(): InputConstants.Key
	fun format(): Component =
		if (InitLevel.isAtLeast(InitLevel.RENDER_INIT)) {
			toInputKey().displayName
		} else {
			Component.nullToEmpty(toString())
		}

	fun matches(inputAction: GenericInputAction) = inputAction.matches(this)
	fun isPressed(): Boolean
}

sealed interface GenericInputAction {
	fun matches(inputButton: GenericInputButton): Boolean

	data class MouseInput(
		val mouseButton: Int
	) : GenericInputAction {
		override fun matches(inputButton: GenericInputButton): Boolean {
			return inputButton is GenericInputButton.MouseButton && inputButton.mouseButton == mouseButton
		}
	}

	data class KeyboardInput(
		val key: Int,
	) : GenericInputAction {
		override fun matches(inputButton: GenericInputButton): Boolean {
			return inputButton is GenericInputButton.KeyCodeButton && inputButton.key == key
		}
	}

	companion object {
		@JvmStatic
		fun mouse(mouseButton: Int): GenericInputAction = MouseInput(mouseButton)

		@JvmStatic
		fun mouse(click: MouseButtonEvent): GenericInputAction = mouse(click.button())

		@JvmStatic
		fun of(input: net.minecraft.client.input.MouseButtonInfo): GenericInputAction = mouse(input.button)
		@JvmStatic
		fun of(input: KeyEvent): GenericInputAction = key(input.input())

		@JvmStatic
		fun key(key: Int): GenericInputAction = KeyboardInput(key)
	}
}

@Serializable
data class InputModifiers(
	val modifiers: Int
) {
	companion object {
		// Firmament's own flags. These match the old GLFW values, so previously saved bindings stay valid.
		private const val FLAG_SHIFT = 1
		private const val FLAG_CONTROL = 2
		private const val FLAG_ALT = 4
		private const val FLAG_SUPER = 8

		@JvmStatic
		fun current(): InputModifiers {
			val ctrl = controlKeys.any { InputConstants.isKeyDown(it) }
			val shift = shiftKeys.any { InputConstants.isKeyDown(it) }
			val alt = altKeys.any { InputConstants.isKeyDown(it) }
			val `super` = superKeys.any { InputConstants.isKeyDown(it) }
			return of(
				ctrl = ctrl,
				shift = shift,
				alt = alt,
				`super` = `super`,
			)
		}


		val superKeys = listOf(InputConstants.KEY_LGUI, InputConstants.KEY_RGUI)
		val controlKeys = if (MacosUtil.IS_MACOS) {
			listOf(InputConstants.KEY_LGUI, InputConstants.KEY_RGUI)
		} else {
			listOf(InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL)
		}
		val shiftKeys = listOf(InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT)
		val altKeys = listOf(InputConstants.KEY_LALT, InputConstants.KEY_RALT)

		fun of(
			vararg useNamedArgs: Boolean,
			ctrl: Boolean = false,
			shift: Boolean = false,
			alt: Boolean = false,
			`super`: Boolean = false
		): InputModifiers {
			require(useNamedArgs.isEmpty())
			return InputModifiers(
				(if (ctrl) FLAG_CONTROL else 0)
					or (if (shift) FLAG_SHIFT else 0)
					or (if (alt) FLAG_ALT else 0)
					or (if (`super`) FLAG_SUPER else 0)
			)
		}

		fun ofKeyCodes(vararg keys: Int): InputModifiers {
			return of(
				ctrl = keys.any { it in controlKeys },
				shift = keys.any { it in shiftKeys },
				alt = keys.any { it in altKeys },
				`super` = keys.any { it in superKeys },
			)
		}

		/**
		 * @param modifiers the modifier mask of a vanilla input event (`InputConstants.MOD_*`)
		 */
		@JvmStatic
		fun of(modifiers: Int) = of(
			ctrl = modifiers and InputConstants.MOD_CONTROL != 0,
			shift = modifiers and InputConstants.MOD_SHIFT != 0,
			alt = modifiers and InputConstants.MOD_ALT != 0,
			`super` = modifiers and InputConstants.MOD_SUPER != 0,
		)

		@JvmStatic
		fun of(input: InputWithModifiers) = of(input.modifiers())

		fun none(): InputModifiers {
			return InputModifiers(0)
		}

		fun ofKey(button: GenericInputButton): InputModifiers {
			return when (button) {
				is GenericInputButton.KeyCodeButton -> ofKeyCodes(button.key)
				else -> none()
			}
		}
	}

	fun isAtLeast(other: InputModifiers): Boolean {
		return this.modifiers and other.modifiers == this.modifiers
	}

	fun without(other: InputModifiers): InputModifiers {
		return InputModifiers(this.modifiers and other.modifiers.inv())
	}

	fun isEmpty() = modifiers == 0

	fun getFlag(flag: Int) = modifiers and flag != 0
	val ctrl get() = getFlag(FLAG_CONTROL) // TODO: consult someone on control vs command again
	val shift get() = getFlag(FLAG_SHIFT)
	val alt get() = getFlag(FLAG_ALT)
	val `super` get() = getFlag(FLAG_SUPER)

	override fun toString(): String {
		return listOfNotNull(
			if (ctrl) "CTRL" else null,
			if (shift) "SHIFT" else null,
			if (alt) "ALT" else null,
			if (`super`) "SUPER" else null,
		).joinToString(" + ")
	}

	fun matches(other: InputModifiers, atLeast: Boolean): Boolean {
		if (atLeast)
			return isAtLeast(other)
		return this == other
	}

	fun format(): Component { // TODO: translation for mods
		return Component.nullToEmpty(toString())
	}

}
