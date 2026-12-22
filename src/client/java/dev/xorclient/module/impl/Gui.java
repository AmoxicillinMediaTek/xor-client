package dev.xorclient.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.gui.Theme;
import dev.xorclient.gui.XorClientScreen;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import net.minecraft.client.Minecraft;

public final class Gui extends Module {
	private final ModeSetting font;
	private final BooleanSetting draggable;
	private final KeybindSetting keybind;

	public Gui() {
		super("GUI",
				"Customize the look of the XOR Client interface, like the font.",
				ModuleTab.SETTINGS);
		this.font = addSetting(new ModeSetting("Font", Theme.FONT_MINECRAFT,
				Theme.FONT_MINECRAFT, Theme.FONT_JETBRAINS_MONO, Theme.FONT_ROBOTO_MONO));
		this.draggable = addSetting(new BooleanSetting("Draggable", true));
		this.keybind = addSetting(new KeybindSetting("Keybind", InputConstants.KEY_RSHIFT, false, false));
	}

	public int getKeyCode() {
		return keybind.getKeyCode();
	}

	public boolean isDraggable() {
		return draggable.isEnabled();
	}

	public void applyFont() {
		Theme.setGuiFont(isEnabled() ? font.getMode() : Theme.FONT_MINECRAFT);
	}

	@Override
	public void onDisable() {
		if (isConfigLoading()) {
			return;
		}
		saveConfig();
		Minecraft client = Minecraft.getInstance();
		if (client != null && client.screen instanceof XorClientScreen screen) {
			screen.closeGui();
		}
	}

	@Override
	public void notifyChanged() {
		applyFont();
		super.notifyChanged();
	}
}
