package dev.xorclient.util;

import dev.xorclient.XorClientClient;
import dev.xorclient.gui.XorClientScreen;
import dev.xorclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * Handles the GUI key at the raw keyboard level so XOR Client wins over other clients that
 * use the same key. Opening consumes the press, closing does not, so the very same press
 * still reaches the game and the other client.
 */
public final class XorKeyHook {
	/** GLFW press action. */
	private static final int GLFW_PRESS = 1;

	private static boolean hookSeen;

	private XorKeyHook() {
	}

	/**
	 * True as soon as the raw keyboard hook saw any event, the tick based fallback is then off.
	 */
	public static boolean isHookSeen() {
		return hookSeen;
	}

	public static void markHookSeen() {
		hookSeen = true;
	}

	/**
	 * @return true when XOR Client consumed the event and it must not reach anyone else.
	 */
	public static boolean onKey(long window, int action, int keyCode) {
		hookSeen = true;
		Minecraft client = Minecraft.getInstance();
		if (client == null) {
			return false;
		}
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		if (action != GLFW_PRESS) {
			return false;
		}
		if (keyCode != manager.getGuiKeyCode()) {
			return false;
		}
		if (client.getWindow() == null || client.getWindow().handle() != window) {
			return false;
		}
		if (client.screen instanceof XorClientScreen screen) {
			if (!screen.canCloseWithOpenKey()) {
				return false;
			}
			// Closing does not cancel the event, so the press still reaches the game and
			// another client using the same key can open its own screen.
			screen.closeGui();
			return false;
		}
		Screen parent = null;
		if (client.screen == null) {
			if (client.player == null || client.level == null) {
				return false;
			}
		} else if (client.screen instanceof TitleScreen title) {
			parent = title;
		} else {
			return false;
		}
		manager.openGui(parent);
		return true;
	}
}
