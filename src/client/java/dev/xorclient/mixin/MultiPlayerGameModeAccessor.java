package dev.xorclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;

/**
 * Exposes the private break cooldown and the break progress of the interaction manager.
 */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
	@Accessor("destroyDelay")
	int xorclient$getBlockBreakingCooldown();

	@Accessor("destroyDelay")
	void xorclient$setBlockBreakingCooldown(int destroyDelay);

	@Accessor("destroyProgress")
	float xorclient$getBreakingProgress();

	@Accessor("destroyProgress")
	void xorclient$setBreakingProgress(float progress);
}
