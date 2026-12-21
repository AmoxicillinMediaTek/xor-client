package dev.xorclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.xorclient.module.impl.AntiHunger;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class MixinAntiHunger {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), require = 0)
	private void xorclient$onSendPacket(Packet packet, CallbackInfo ci) {
		AntiHunger.onPacket(packet);
	}
}
