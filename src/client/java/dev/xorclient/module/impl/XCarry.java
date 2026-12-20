package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;

public final class XCarry extends Module {
	public XCarry() {
		super("XCarry",
				"Allows you to carry items in your 2x2 crafting grid, expanding inventory space.",
				ModuleTab.PLAYER);
		addSetting(new KeybindSetting("Keybind"));
	}
}
