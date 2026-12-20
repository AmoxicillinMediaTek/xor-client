package dev.xorclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.Setting;
import net.minecraft.client.Minecraft;

// Every module must have a "Keybind" KeybindSetting that toggles it.
// The GUI module is the exception: its Keybind opens/closes the GUI and never toggles the module.
public abstract class Module {
	private final String name;
	private final String description;
	private final ModuleTab tab;
	private final List<Setting> settings = new ArrayList<>();
	private boolean enabled;
	private ModuleManager manager;
	private Consumer<Module> changeListener = module -> {
	};
	boolean keybindDown;

	protected Module(String name, String description, ModuleTab tab) {
		this.name = name;
		this.description = description;
		this.tab = tab;
	}

	protected <T extends Setting> T addSetting(T setting) {
		setting.setChangeListener(this::notifyChanged);
		settings.add(setting);
		return setting;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public ModuleTab getTab() {
		return tab;
	}

	public List<Setting> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) {
			return;
		}
		this.enabled = enabled;
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
		notifyChanged();
	}

	/**
	 * Changes only the enabled flag, without callbacks, re-layout, screen changes, or config saves.
	 */
	public void setEnabledQuietly(boolean enabled) {
		this.enabled = enabled;
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void onEnable() {
	}

	public void onDisable() {
	}

	public void onTick(Minecraft client) {
	}

	public KeybindSetting getKeybindSetting() {
		for (Setting setting : settings) {
			if (setting instanceof KeybindSetting keybind) {
				return keybind;
			}
		}
		return null;
	}

	public void setChangeListener(Consumer<Module> changeListener) {
		this.changeListener = changeListener == null ? module -> {
		} : changeListener;
	}

	void setManager(ModuleManager manager) {
		this.manager = manager;
	}

	protected boolean isConfigLoading() {
		return manager != null && manager.isLoading();
	}

	protected void saveConfig() {
		if (manager != null) {
			manager.save();
		}
	}

	public void notifyChanged() {
		changeListener.accept(this);
	}
}
