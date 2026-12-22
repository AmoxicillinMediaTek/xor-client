package dev.xorclient;

import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AntiHunger;
import dev.xorclient.module.impl.AutoAttack;
import dev.xorclient.module.impl.AutoLibrarian;
import dev.xorclient.module.impl.AutoRespawn;
import dev.xorclient.module.impl.Bactro;
import dev.xorclient.module.impl.FastMine;
import dev.xorclient.module.impl.FastPlace;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.Highlights;
import dev.xorclient.module.impl.Hitbox;
import dev.xorclient.module.impl.JumpReset;
import dev.xorclient.module.impl.KeybindNotification;
import dev.xorclient.module.impl.KeyPearl;
import dev.xorclient.module.impl.MaceSwap;
import dev.xorclient.module.impl.NoEntityInteract;
import dev.xorclient.module.impl.NoHitDelay;
import dev.xorclient.module.impl.NoJumpDelay;
import dev.xorclient.module.impl.NoRotate;
import dev.xorclient.module.impl.SpearLunge;
import dev.xorclient.module.impl.XCarry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class XorClientClient implements ClientModInitializer {
	public static final String MOD_ID = "xorclient";

	private static ModuleManager moduleManager;

	@Override
	public void onInitializeClient() {
		moduleManager = new ModuleManager();
		moduleManager.register(new AntiHunger());
		moduleManager.register(new AutoAttack());
		moduleManager.register(new AutoLibrarian());
		moduleManager.register(new FastMine());
		moduleManager.register(new FastPlace());
		moduleManager.register(new Hitbox());
		moduleManager.register(new KeyPearl());
		moduleManager.register(new KeybindNotification());
		moduleManager.register(new MaceSwap());
		moduleManager.register(new SpearLunge());
		moduleManager.register(new Highlights());
		moduleManager.register(new JumpReset());
		moduleManager.register(new NoHitDelay());
		moduleManager.register(new Bactro());
		moduleManager.register(new AutoRespawn());
		moduleManager.register(new NoEntityInteract());
		moduleManager.register(new NoJumpDelay());
		moduleManager.register(new NoRotate());
		moduleManager.register(new XCarry());
		moduleManager.register(new Gui());
		moduleManager.load();
		moduleManager.setGuiModuleOpenState(false);
		Highlights.registerRenderer();
		ServerTickEvents.END_SERVER_TICK.register(NoHitDelay::onServerTick);

		ClientTickEvents.END_CLIENT_TICK.register(client -> moduleManager.onClientTick(client));
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}
}
