package dev.xorclient;

import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AutoAttack;
import dev.xorclient.module.impl.AutoRespawn;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.MaceSwap;
import dev.xorclient.module.impl.NoEntityInteract;
import dev.xorclient.module.impl.NoRotate;
import dev.xorclient.module.impl.SpearLunge;
import dev.xorclient.module.impl.XCarry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class XorClientClient implements ClientModInitializer {
	public static final String MOD_ID = "xorclient";

	private static ModuleManager moduleManager;

	@Override
	public void onInitializeClient() {
		moduleManager = new ModuleManager();
		moduleManager.register(new AutoAttack());
		moduleManager.register(new MaceSwap());
		moduleManager.register(new SpearLunge());
		moduleManager.register(new AutoRespawn());
		moduleManager.register(new NoEntityInteract());
		moduleManager.register(new NoRotate());
		moduleManager.register(new XCarry());
		moduleManager.register(new Gui());
		moduleManager.load();
		moduleManager.setGuiModuleOpenState(false);

		ClientTickEvents.END_CLIENT_TICK.register(client -> moduleManager.onClientTick(client));
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}
}
