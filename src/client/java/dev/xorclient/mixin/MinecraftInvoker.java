package dev.xorclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.Minecraft;

/**
 * Exposes the private vanilla attack entry point and the client side attack delay.
 */
@Mixin(Minecraft.class)
public interface MinecraftInvoker {
	@Invoker("startAttack")
	boolean xorclient$doAttack();

	@Accessor("missTime")
	void xorclient$setMissTime(int missTime);

	@Accessor("rightClickDelay")
	void xorclient$setItemUseCooldown(int rightClickDelay);
}
