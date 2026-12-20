package dev.xorclient.module.impl;

import dev.xorclient.gui.Theme;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.ModeSetting;

public final class Gui extends Module {
	private final ModeSetting font;

	public Gui() {
		super("GUI",
				"Customize the look of the XOR Client interface, like the font.",
				ModuleTab.SETTINGS);
		this.font = addSetting(new ModeSetting("Font", Theme.FONT_MINECRAFT,
				Theme.FONT_MINECRAFT, Theme.FONT_JETBRAINS_MONO, Theme.FONT_ROBOTO_MONO));
		setEnabled(true);
	}

	@Override
	public void notifyChanged() {
		Theme.setGuiFont(isEnabled() ? font.getMode() : Theme.FONT_MINECRAFT);
		super.notifyChanged();
	}
}
