package dev.xorclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

// Every module must have a "Keybind" KeybindSetting that toggles it.
// The GUI module is the exception: its Keybind opens/closes the GUI and never toggles the module.
public abstract class Module {
	private final String name;
	private final String description;
	private final ModuleTab tab;
	private final List<Setting> settings = new ArrayList<>();
	private List<KeybindSetting> keybindSettings;
	private boolean enabled;
	private ModuleManager manager;
	private Consumer<Module> changeListener = module -> {
	};

	protected Module(String name, String description, ModuleTab tab) {
		this(name, description, tab, false);
	}

	protected Module(String name, String description, ModuleTab tab, boolean defaultEnabled) {
		this.name = name;
		this.description = description;
		this.tab = tab;
		this.enabled = defaultEnabled;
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

	/**
	 * Icon shown on the module card. Defaults to the icon of the tab the module lives in.
	 */
	public Icon getIcon() {
		return tab.getIcon();
	}

	/**
	 * True for modules that must never come back enabled after a restart.
	 * Such modules are always stored as off and are always loaded as off.
	 */
	public boolean neverEnableOnStart() {
		return false;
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

	/**
	 * Toggles the module from its toggle keybind and shows the new state above the hotbar.
	 */
	public void toggleFromKeybind() {
		toggle();
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.level == null || client.player == null) {
			return;
		}
		if (!showsKeybindNotification()) {
			return;
		}
		boolean enabled = isEnabled();
		Component message = Component.literal(getName() + ": ")
				.append(Component.literal(enabled ? "ON" : "OFF")
						.withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
		client.gui.setOverlayMessage(message, false);
	}

	/**
	 * The notification is only shown while the Keybind Notification module is on. Turning
	 * that module off with its own keybind still gives feedback.
	 */
	private boolean showsKeybindNotification() {
		if (alwaysShowsKeybindNotification()) {
			return true;
		}
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		return manager.isKeybindNotificationEnabled();
	}

	/**
	 * Modules that always show their own notification override this.
	 */
	protected boolean alwaysShowsKeybindNotification() {
		return false;
	}

	public void onEnable() {
	}

	public void onDisable() {
	}

	public void onTick(Minecraft client) {
	}

	public KeybindSetting getKeybindSetting() {
		KeybindSetting fallback = null;
		for (Setting setting : settings) {
			if (setting instanceof KeybindSetting keybind) {
				if ("Keybind".equals(keybind.getName())) {
					return keybind;
				}
				fallback = keybind;
			}
		}
		return fallback;
	}

	/**
	 * Every keybind of this module, including extra ones that do not toggle the module.
	 */
	public List<KeybindSetting> getKeybindSettings() {
		if (keybindSettings == null) {
			List<KeybindSetting> result = new ArrayList<>();
			for (Setting setting : settings) {
				if (setting instanceof KeybindSetting keybind) {
					result.add(keybind);
				}
			}
			keybindSettings = Collections.unmodifiableList(result);
		}
		return keybindSettings;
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
