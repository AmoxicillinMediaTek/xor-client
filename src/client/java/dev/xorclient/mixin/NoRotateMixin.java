package dev.xorclient.mixin;

import dev.xorclient.XorClientClient;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.NoRotate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class NoRotateMixin {
	@Unique
	private boolean xorclient$noRotateCaptured;
	@Unique
	private float xorclient$noRotateYRot;
	@Unique
	private float xorclient$noRotateXRot;
	@Unique
	private float xorclient$noRotateYRotO;
	@Unique
	private float xorclient$noRotateXRotO;

	@Inject(method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V", at = @At("HEAD"), require = 0)
	private void xorclient$captureRotation(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
		xorclient$noRotateCaptured = false;
		Minecraft client = Minecraft.getInstance();
		if (client == null || !client.isSameThread() || !isNoRotateEnabled()) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}
		xorclient$noRotateYRot = player.getYRot();
		xorclient$noRotateXRot = player.getXRot();
		xorclient$noRotateYRotO = player.yRotO;
		xorclient$noRotateXRotO = player.xRotO;
		xorclient$noRotateCaptured = true;
	}

	@Inject(method = "handleMovePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerPositionPacket;)V", at = @At("TAIL"), require = 0)
	private void xorclient$restoreRotation(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
		if (!xorclient$noRotateCaptured) {
			return;
		}
		xorclient$noRotateCaptured = false;
		Minecraft client = Minecraft.getInstance();
		if (client == null || !client.isSameThread()) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null) {
			return;
		}
		player.setYRot(xorclient$noRotateYRot);
		player.setXRot(xorclient$noRotateXRot);
		player.yRotO = xorclient$noRotateYRotO;
		player.xRotO = xorclient$noRotateXRotO;
	}

	@Inject(method = "handleRotatePlayer(Lnet/minecraft/network/protocol/game/ClientboundPlayerRotationPacket;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void xorclient$cancelRotation(ClientboundPlayerRotationPacket packet, CallbackInfo ci) {
		if (isNoRotateEnabled()) {
			ci.cancel();
		}
	}

	@Unique
	private static boolean isNoRotateEnabled() {
		ModuleManager manager = XorClientClient.getModuleManager();
		return manager != null && manager.isEnabled(NoRotate.class);
	}
}
