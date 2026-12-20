package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xorclient.util.BactroOptions;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(ScreenEffectRenderer.class)
public abstract class MixinScreenEffectRenderer {
	@Shadow
	private ItemStack itemActivationItem;

	/**
	 * Moves the first person fire overlay up or down.
	 */
	@Inject(method = "renderFire(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER),
			require = 0)
	private static void xorclient$lowFire(PoseStack poseStack, MultiBufferSource buffer, TextureAtlasSprite sprite,
			CallbackInfo ci) {
		if (poseStack == null) {
			return;
		}
		float offset = BactroOptions.fireOffset();
		if (offset != 0.0F) {
			poseStack.translate(0.0F, offset, 0.0F);
		}
	}

	/**
	 * Scales the totem pop up animation.
	 */
	@Redirect(method = "renderItemActivationAnimation(Lcom/mojang/blaze3d/vertex/PoseStack;FLnet/minecraft/client/renderer/SubmitNodeCollector;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"), require = 0)
	private void xorclient$totemScale(PoseStack poseStack, float x, float y, float z) {
		float scale = BactroOptions.totemScale();
		if (scale != 1.0F && itemActivationItem != null && itemActivationItem.is(Items.TOTEM_OF_UNDYING)) {
			x *= scale;
			y *= scale;
			z *= scale;
		}
		poseStack.scale(x, y, z);
	}
}
