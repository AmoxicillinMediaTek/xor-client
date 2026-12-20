package dev.xorclient;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.gui.XorClientScreen;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AutoRespawn;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.NoEntityInteract;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class XorClientClient implements ClientModInitializer {
	public static final String MOD_ID = "xorclient";

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "main"));

	private static ModuleManager moduleManager;
	private static KeyMapping openGuiKey;

	@Override
	public void onInitializeClient() {
		moduleManager = new ModuleManager();
		moduleManager.register(new AutoRespawn());
		moduleManager.register(new NoEntityInteract());
		moduleManager.register(new Gui());
		moduleManager.load();

		openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.xorclient.open_gui", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openGuiKey.consumeClick()) {
				if (client.screen == null && client.player != null && client.level != null) {
					client.setScreen(new XorClientScreen(moduleManager));
				}
			}
			moduleManager.onClientTick(client);
		});
	}

	public static ModuleManager getModuleManager() {
		return moduleManager;
	}
}
