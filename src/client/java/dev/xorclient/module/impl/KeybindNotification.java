package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;

/**
 * Shows a short notice above the hotbar when a module keybind switches a module.
 */
public final class KeybindNotification extends Module {
	public KeybindNotification() {
		super("Keybind Notification",
				"Shows a notification above the hotbar when a module keybind turns a module on or off.",
				ModuleTab.SETTINGS, true);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	protected boolean alwaysShowsKeybindNotification() {
		return true;
	}
}
