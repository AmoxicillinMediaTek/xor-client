package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;

public final class AutoRespawn extends Module {
	private boolean respawned;

	public AutoRespawn() {
		super("AutoRespawn",
				"Automatically respawns you after death, getting you back into action faster.",
				ModuleTab.PLAYER);
		addSetting(new KeybindSetting("Keybind", KeybindSetting.NONE));
	}

	@Override
	public void onEnable() {
		respawned = false;
	}

	@Override
	public void onDisable() {
		respawned = false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player == null || client.level == null) {
			return;
		}
		if (client.player.isAlive()) {
			respawned = false;
			return;
		}
		if (!respawned && client.player.isDeadOrDying() && client.screen instanceof DeathScreen) {
			respawned = true;
			client.player.respawn();
			client.setScreen(null);
		}
	}
}
