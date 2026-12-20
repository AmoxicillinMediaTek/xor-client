package dev.xorclient;

import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AutoRespawn;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.NoEntityInteract;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class XorClientClient implements ClientModInitializer {
	public static final String MOD_ID = "xorclient";

	private static ModuleManager moduleManager;

	@Override
	public void onInitializeClient() {
		moduleManager = new ModuleManager();
		moduleManager.register(new AutoRespawn());
		moduleManager.register(new NoEntityInteract());
		moduleManager.register(new Gui());
		moduleManager.load();

		ClientTickEvents.END_CLIENT_TICK.register(client -> moduleManager.onClientTick(client));
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}
}
