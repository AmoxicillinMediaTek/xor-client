package dev.xorclient.mixin;

import dev.xorclient.XorClientClient;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.XCarry;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public abstract class XCarryMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void xorclient$cancelInventoryClose(Packet<?> packet, CallbackInfo ci) {
		if (!(packet instanceof ServerboundContainerClosePacket close) || close.getContainerId() != 0) {
			return;
		}
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager != null && manager.isEnabled(XCarry.class)) {
			ci.cancel();
		}
	}
}
