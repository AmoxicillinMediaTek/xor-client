package dev.xorclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.xorclient.module.impl.JumpReset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;

@Mixin(ClientPacketListener.class)
public abstract class MixinJumpReset {
	@Inject(method = "handleDamageEvent(Lnet/minecraft/network/protocol/game/ClientboundDamageEventPacket;)V",
			at = @At("TAIL"), require = 0)
	private void xorclient$onDamageEvent(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		JumpReset.onDamage(Minecraft.getInstance(), packet);
	}

	@Inject(method = "handleExplosion(Lnet/minecraft/network/protocol/game/ClientboundExplodePacket;)V",
			at = @At("TAIL"), require = 0)
	private void xorclient$onExplosion(ClientboundExplodePacket packet, CallbackInfo ci) {
		JumpReset.onExplosion(Minecraft.getInstance(), packet);
	}
}
