package dev.xorclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.xorclient.util.XorKeyHook;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;

/**
 * Runs before other clients see the key so XOR Client can take it first.
 */
@Mixin(value = KeyboardHandler.class, priority = 100)
public abstract class MixinKeyboardHandler {
	@Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"), cancellable = true,
			require = 0)
	private void xorclient$onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
		if (XorKeyHook.onKey(window, action, event.key())) {
			ci.cancel();
		}
	}
}
