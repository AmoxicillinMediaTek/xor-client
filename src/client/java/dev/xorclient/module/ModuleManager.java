package dev.xorclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.config.ConfigManager;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;

public final class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private boolean loading;

	public void register(Module module) {
		module.setChangeListener(this::onModuleChanged);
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

	public void onClientTick(Minecraft client) {
		if (client.player != null && client.level != null) {
			for (Module module : modules) {
				module.onTick(client);
			}
		}
		for (Module module : modules) {
			KeybindSetting keybind = module.getKeybindSetting();
			if (keybind == null || keybind.getKeyCode() < 0) {
				module.keybindDown = false;
				continue;
			}
			boolean down = InputConstants.isKeyDown(client.getWindow(), keybind.getKeyCode());
			if (down && !module.keybindDown && client.screen == null) {
				module.toggle();
			}
			module.keybindDown = down;
		}
	}
}
