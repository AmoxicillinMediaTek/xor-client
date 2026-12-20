package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;

public final class NoRotate extends Module {
	public NoRotate() {
		super("NoRotate",
				"Prevents the server from forcing your view rotation.",
				ModuleTab.PLAYER);
		addSetting(new KeybindSetting("Keybind"));
	}
}
