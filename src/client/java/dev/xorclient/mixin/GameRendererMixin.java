package dev.xorclient.mixin;

import dev.xorclient.module.impl.Hitbox;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the crosshair target with the closest entity the enlarged hitbox of the
 * Hitbox module hits.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "pick(F)V", at = @At("RETURN"), require = 0)
	private void xorclient$applyHitbox(float partialTick, CallbackInfo ci) {
		Hitbox.updateCrosshairTarget(partialTick);
	}
}
