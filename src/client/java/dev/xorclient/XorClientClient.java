package dev.xorclient;

import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AutoAttack;
import dev.xorclient.module.impl.AutoRespawn;
import dev.xorclient.module.impl.Bactro;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.Highlights;
import dev.xorclient.module.impl.Hitbox;
import dev.xorclient.module.impl.KeyPearl;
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
		moduleManager.register(new Hitbox());
		moduleManager.register(new KeyPearl());
		moduleManager.register(new MaceSwap());
		moduleManager.register(new SpearLunge());
		moduleManager.register(new Highlights());
		moduleManager.register(new Bactro());
		moduleManager.register(new AutoRespawn());
		moduleManager.register(new NoEntityInteract());
		moduleManager.register(new NoRotate());
		moduleManager.register(new XCarry());
		moduleManager.register(new Gui());
		moduleManager.load();
		moduleManager.setGuiModuleOpenState(false);
		Highlights.registerRenderer();

		ClientTickEvents.END_CLIENT_TICK.register(client -> moduleManager.onClientTick(client));
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}
}
