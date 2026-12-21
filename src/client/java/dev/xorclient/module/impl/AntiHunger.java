package dev.xorclient.module.impl;

import dev.xorclient.XorClientClient;
import dev.xorclient.mixin.ServerboundMovePlayerPacketAccessor;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/**
 * Spoofs the ground flag of the movement packets, so the server does not add the walking
 * and sprinting exhaustion that makes the hunger bar drop.
 */
public final class AntiHunger extends Module {
	public AntiHunger() {
		super("AntiHunger",
				"Reduces or negates hunger loss, allowing you to sprint and perform actions longer.",
				ModuleTab.PLAYER);
		addSetting(new KeybindSetting("Keybind"));
	}

	/**
	 * Called for every packet that is sent to the server.
	 */
	public static void onPacket(Packet packet) {
		if (!(packet instanceof ServerboundMovePlayerPacket move)) {
			return;
		}
		if (!moduleEnabled()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.level == null) {
			return;
		}
		LocalPlayer player = client.player;
		if (!player.onGround()) {
			return;
		}
		if (player.fallDistance > 0.0) {
			return;
		}
		if (client.gameMode != null && client.gameMode.isDestroying()) {
			return;
		}
		if (player.getAbilities().flying || player.isFallFlying()) {
			return;
		}
		((ServerboundMovePlayerPacketAccessor) move).xorclient$setOnGround(false);
	}

	private static boolean moduleEnabled() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		AntiHunger module = manager.getModule(AntiHunger.class);
		return module != null && module.isEnabled();
	}
}
