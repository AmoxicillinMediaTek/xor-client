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
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private Gui guiModule;
	private boolean guiKeyDown;
	private boolean loading;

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

	public void setGuiModuleOpenState(boolean open) {
		if (guiModule == null) {
			return;
		}
		guiModule.setEnabledQuietly(open);
		guiModule.applyFont();
	}

	public void onClientTick(Minecraft client) {
		if (client.player != null && client.level != null) {
			for (Module module : modules) {
				module.onTick(client);
			}
		}
		for (Module module : modules) {
			KeybindSetting keybind = module.getKeybindSetting();
			if (keybind == null || keybind.getKeyCode() < 0 || !keybind.togglesModule()) {
				module.keybindDown = false;
				continue;
			}
			boolean down = InputConstants.isKeyDown(client.getWindow(), keybind.getKeyCode());
			if (down && !module.keybindDown && client.screen == null) {
				module.toggle();
			}
			module.keybindDown = down;
		}

		int guiKey = getGuiKeyCode();
		boolean guiDown = InputConstants.isKeyDown(client.getWindow(), guiKey);
		if (guiDown && !guiKeyDown && client.screen == null && client.player != null && client.level != null) {
			setGuiModuleOpenState(true);
			client.setScreen(new XorClientScreen(this));
		}
		guiKeyDown = guiDown;
	}
}
