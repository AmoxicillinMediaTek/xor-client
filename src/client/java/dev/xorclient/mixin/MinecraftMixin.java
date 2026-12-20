package dev.xorclient.mixin;

import dev.xorclient.module.impl.SpearLunge;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startAttack()Z", at = @At("HEAD"), require = 0)
	private void xorclient$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
		SpearLunge.onUserAttack(Minecraft.getInstance());
	}
}
