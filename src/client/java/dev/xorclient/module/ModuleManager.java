package dev.xorclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.config.ConfigManager;
import dev.xorclient.gui.XorClientScreen;
import dev.xorclient.module.impl.Gui;
import dev.xorclient.module.impl.KeybindNotification;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.util.XorKeyHook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private Gui guiModule;
	private boolean guiKeyDown;
	private boolean loading;
	private String lastTabId = "";
	private float panelOffsetX;
	private float panelOffsetY;

	public void register(Module module) {
		module.setChangeListener(this::onModuleChanged);
		module.setManager(this);
		if (module instanceof Gui gui) {
			guiModule = gui;
		}
		modules.add(module);
		modules.sort(Comparator
				.comparingInt((Module m) -> m.getTab().ordinal())
				.thenComparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
	}

	private void onModuleChanged(Module module) {
		if (!loading) {
			ConfigManager.save(this);
		}
	}

	public void setLoading(boolean loading) {
		this.loading = loading;
	}

	public boolean isLoading() {
		return loading;
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public List<Module> getModules(ModuleTab tab) {
		List<Module> result = new ArrayList<>();
		for (Module module : modules) {
			if (module.getTab() == tab) {
				result.add(module);
			}
		}
		return result;
	}

	public boolean isEnabled(Class<? extends Module> moduleType) {
		for (Module module : modules) {
			if (moduleType.isInstance(module)) {
				return module.isEnabled();
			}
		}
		return false;
	}

	public <T extends Module> T getModule(Class<T> moduleType) {
		for (Module module : modules) {
			if (moduleType.isInstance(module)) {
				return moduleType.cast(module);
			}
		}
		return null;
	}

	public List<ModuleTab> getTabs() {
		Set<ModuleTab> tabs = new LinkedHashSet<>();
		for (Module module : modules) {
			tabs.add(module.getTab());
		}
		return new ArrayList<>(tabs);
	}

	public void load() {
		setLoading(true);
		try {
			ConfigManager.load(this);
		} finally {
			setLoading(false);
		}
	}

	public void save() {
		ConfigManager.save(this);
	}

	public int getGuiKeyCode() {
		int keyCode = guiModule == null ? InputConstants.KEY_RSHIFT : guiModule.getKeyCode();
		return keyCode < 0 ? InputConstants.KEY_RSHIFT : keyCode;
	}

	public void markGuiKeyDown() {
		guiKeyDown = true;
	}

	public String getLastTabId() {
		return lastTabId;
	}

	public void setLastTabId(String lastTabId) {
		this.lastTabId = lastTabId == null ? "" : lastTabId;
	}

	/**
	 * The GUI panel position, stored as a fraction of the screen size so it survives
	 * window resizes and GUI scale changes.
	 */
	public float getPanelOffsetX() {
		return panelOffsetX;
	}

	public float getPanelOffsetY() {
		return panelOffsetY;
	}

	public void setPanelOffset(float offsetX, float offsetY) {
		this.panelOffsetX = offsetX;
		this.panelOffsetY = offsetY;
	}

	/**
	 * True when the GUI panel can be dragged around.
	 */
	public boolean isGuiDraggable() {
		return guiModule != null && guiModule.isDraggable();
	}

	/**
	 * True while the Keybind Notification module is on.
	 */
	public boolean isKeybindNotificationEnabled() {
		KeybindNotification module = getModule(KeybindNotification.class);
		return module != null && module.isEnabled();
	}

	public void setGuiModuleOpenState(boolean open) {
		if (guiModule == null) {
			return;
		}
		guiModule.setEnabledQuietly(open);
		guiModule.applyFont();
	}

	/**
	 * Opens the XOR Client screen. This is the single place that opens it.
	 */
	public void openGui(Screen parent) {
		Minecraft client = Minecraft.getInstance();
		if (client == null) {
			return;
		}
		setGuiModuleOpenState(true);
		client.setScreen(new XorClientScreen(this, parent));
	}

	/**
	 * True for the GUI module, whose enabled state is never stored in the config.
	 */
	public boolean isGuiModule(Module module) {
		return guiModule != null && guiModule == module;
	}

	public void onClientTick(Minecraft client) {
		for (Module module : modules) {
			module.onTick(client);
		}
		for (Module module : modules) {
			for (KeybindSetting keybind : module.getKeybindSettings()) {
				if (keybind.getKeyCode() < 0) {
					keybind.setDown(false);
					continue;
				}
				boolean down = InputConstants.isKeyDown(client.getWindow(), keybind.getKeyCode());
				if (down && !keybind.isDown() && client.screen == null && !keybind.isDisabled()) {
					if (keybind.togglesModule()) {
						module.toggleFromKeybind();
					} else if (keybind.getOnPress() != null && module.isEnabled()) {
						keybind.getOnPress().run();
					}
				}
				keybind.setDown(down);
			}
		}

		int guiKey = getGuiKeyCode();
		boolean guiDown = InputConstants.isKeyDown(client.getWindow(), guiKey);
		// The raw keyboard hook opens the screen, this poll is only the fallback for
		// builds where the hook cannot be applied.
		if (!XorKeyHook.isHookSeen()) {
			boolean inWorld = client.screen == null && client.player != null && client.level != null;
			boolean inMainMenu = client.screen instanceof TitleScreen;
			if (guiDown && !guiKeyDown && (inWorld || inMainMenu)) {
				openGui(inMainMenu ? client.screen : null);
			}
		}
		guiKeyDown = guiDown;
	}
}
