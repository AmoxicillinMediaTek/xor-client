package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.xorclient.util.BactroOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(ClientLevel.class)
public abstract class MixinClientLevel {
	/**
	 * The elder guardian face and its glow never show up. The sound is untouched.
	 */
	@Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V", at = @At("HEAD"),
			cancellable = true, require = 0)
	private void xorclient$noElderGuardian(ParticleOptions options, boolean alwaysRender, boolean ignoreRange,
			double x, double y, double z, double dx, double dy, double dz, CallbackInfo ci) {
		if (BactroOptions.noElderGuardian() && options == ParticleTypes.ELDER_GUARDIAN) {
			ci.cancel();
		}
	}
}
