package dev.xorclient.mixin;

import dev.xorclient.XorClientClient;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.MaceSwap;
import dev.xorclient.module.impl.NoHitDelay;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs before the vanilla attack so slot swapping modules can change the held item first.
 * The slot packet is sent by vanilla right after this point, so the server sees the new
 * slot before the attack packet.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
			at = @At("HEAD"), require = 0)
	private void xorclient$onAttackEntity(Player player, Entity target, CallbackInfo ci) {
		NoHitDelay.onAttack(target);
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return;
		}
		MaceSwap maceSwap = manager.getModule(MaceSwap.class);
		if (maceSwap == null) {
			return;
		}
		maceSwap.onAttack(player, target);
	}
}
