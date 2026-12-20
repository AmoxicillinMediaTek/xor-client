package dev.xorclient.mixin.bactro;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import dev.xorclient.util.BactroOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;

/**
 * Adapted from BactroMod by Bactrosaurus, LGPL-3.0-only,
 * https://modrinth.com/mod/bactromod
 */
@Mixin(FogRenderer.class)
public abstract class MixinFogRenderer {
	/**
	 * Removes every kind of fog by pushing the fog distances out of reach.
	 */
	@Redirect(method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;setupFog(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/Camera;Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/DeltaTracker;)V"),
			require = 0)
	private void xorclient$removeFog(FogEnvironment environment, FogData fogData, Camera camera, ClientLevel level,
			float partialTick, DeltaTracker deltaTracker) {
		environment.setupFog(fogData, camera, level, partialTick, deltaTracker);
		if (!BactroOptions.noFog() || fogData == null) {
			return;
		}
		fogData.environmentalStart = Float.MAX_VALUE;
		fogData.environmentalEnd = Float.MAX_VALUE;
		fogData.renderDistanceStart = Float.MAX_VALUE;
		fogData.renderDistanceEnd = Float.MAX_VALUE;
		fogData.skyEnd = 512.0F;
		fogData.cloudEnd = 512.0F;
	}
}
