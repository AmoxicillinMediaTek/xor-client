package dev.xorclient.mixin;

import dev.xorclient.module.impl.MaceSwap;
import dev.xorclient.module.impl.SpearLunge;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true, require = 0)
	private void xorclient$onStartAttack(CallbackInfoReturnable<Boolean> cir) {
		Minecraft client = Minecraft.getInstance();
		if (MaceSwap.onUserAttack(client)) {
			// The extend chain attacks on its own, the vanilla click is skipped.
			cir.setReturnValue(false);
			return;
		}
		SpearLunge.onUserAttack(client);
	}
}
