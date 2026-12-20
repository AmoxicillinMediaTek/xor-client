package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.xorclient.util.BactroOptions;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(Gui.class)
public abstract class MixinGui {
	/**
	 * A carved pumpkin on the head no longer draws the blur overlay.
	 */
	@Redirect(method = "renderCameraOverlays(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
			require = 0)
	private ItemStack xorclient$noPumpkinBlur(LocalPlayer player, EquipmentSlot slot) {
		ItemStack stack = player.getItemBySlot(slot);
		if (BactroOptions.noPumpkinBlur() && slot.isArmor() && stack.is(Items.CARVED_PUMPKIN)) {
			return ItemStack.EMPTY;
		}
		return stack;
	}
}
