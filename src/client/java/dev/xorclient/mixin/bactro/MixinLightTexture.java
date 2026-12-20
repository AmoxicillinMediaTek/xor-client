package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.xorclient.util.BactroOptions;
import net.minecraft.client.renderer.LightTexture;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(LightTexture.class)
public abstract class MixinLightTexture {
	/**
	 * Uses the biggest gamma value while fullbright is on, without touching the option.
	 */
	@Redirect(method = "updateLightTexture(F)V", at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1),
			require = 0)
	private float xorclient$fullbright(Double value) {
		if (BactroOptions.fullbright()) {
			return 15.0F;
		}
		return value.floatValue();
	}
}
