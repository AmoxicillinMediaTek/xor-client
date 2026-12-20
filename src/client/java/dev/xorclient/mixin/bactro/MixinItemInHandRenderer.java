package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xorclient.util.BactroOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private ItemStack mainHandItem;

	@Shadow
	private ItemStack offHandItem;

	@Shadow
	private float mainHandHeight;

	@Shadow
	private float offHandHeight;

	/**
	 * Keeps a held map visible while the player is busy, for example while riding a boat.
	 */
	@Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(FFF)F", ordinal = 0))
	private float xorclient$boatMapMainHand(float value, float min, float max) {
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		if (player == null || !BactroOptions.boatMap() || mainHandItem == null || !mainHandItem.is(Items.FILLED_MAP)) {
			return Mth.clamp(value, min, max);
		}
		ItemStack playerMainHand = player.getMainHandItem();
		float strength = player.getAttackStrengthScale(1.0F);
		float target = mainHandItem == playerMainHand ? strength * strength * strength : 0.0F;
		float difference = target - mainHandHeight;
		return mainHandHeight + Mth.clamp(difference, -0.4F, 0.4F);
	}

	/**
	 * Same for the off hand.
	 */
	@Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(FFF)F", ordinal = 1))
	private float xorclient$boatMapOffHand(float value, float min, float max) {
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		if (player == null || !BactroOptions.boatMap() || offHandItem == null || !offHandItem.is(Items.FILLED_MAP)) {
			return Mth.clamp(value, min, max);
		}
		ItemStack playerOffHand = player.getOffhandItem();
		float target = offHandItem == playerOffHand ? 1.0F : 0.0F;
		float difference = target - offHandHeight;
		return offHandHeight + Mth.clamp(difference, -0.4F, 0.4F);
	}

	/**
	 * Scales the first person held item and moves the held shield.
	 */
	@Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
			at = @At("HEAD"), require = 0)
	private void xorclient$modifyHeldItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
			PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (poseStack == null || stack == null || context == null || !context.firstPerson()) {
			return;
		}
		float scale = BactroOptions.itemScale();
		if (scale != 1.0F && !stack.is(Items.FILLED_MAP)) {
			poseStack.scale(scale, scale, scale);
		}
		float offset = BactroOptions.shieldOffset();
		if (offset != 0.0F && stack.is(Items.SHIELD)) {
			poseStack.translate(0.0F, offset, 0.0F);
		}
	}
}
