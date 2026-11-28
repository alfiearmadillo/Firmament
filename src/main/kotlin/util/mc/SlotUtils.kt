package moe.nea.firmament.util.mc

import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.inventory.ContainerInput
import moe.nea.firmament.util.MC

object SlotUtils {
	// Button ids of the container click protocol, which are independent of the input library
	private const val CLICK_BUTTON_LEFT = 0
	private const val CLICK_BUTTON_RIGHT = 1
	private const val CLICK_BUTTON_MIDDLE = 2

	fun Slot.clickMiddleMouseButton(handler: AbstractContainerMenu) {
		MC.interactionManager?.handleContainerInput(
			handler.containerId,
			this.index,
			CLICK_BUTTON_MIDDLE,
			ContainerInput.CLONE,
			MC.player!!
		)
	}

	fun Slot.swapWithHotBar(handler: AbstractContainerMenu, hotbarIndex: Int) {
		MC.interactionManager?.handleContainerInput(
			handler.containerId, this.index,
			hotbarIndex, ContainerInput.SWAP,
			MC.player!!
		)
	}

	fun Slot.clickRightMouseButton(handler: AbstractContainerMenu) {
		MC.interactionManager?.handleContainerInput(
			handler.containerId,
			this.index,
			CLICK_BUTTON_RIGHT,
			ContainerInput.PICKUP,
			MC.player!!
		)
	}

	fun Slot.clickLeftMouseButton(handler: AbstractContainerMenu) {
		MC.interactionManager?.handleContainerInput(
			handler.containerId,
			this.index,
			CLICK_BUTTON_LEFT,
			ContainerInput.PICKUP,
			MC.player!!
		)
	}
}
