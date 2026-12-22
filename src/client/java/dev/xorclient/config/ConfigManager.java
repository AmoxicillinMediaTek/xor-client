package dev.xorclient.config;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.MultiSelectSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConfigManager {
	private static final Logger LOGGER = LoggerFactory.getLogger("xorclient");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ConfigManager() {
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("xorclient.json");
	}

	public static void load(ModuleManager manager) {
		Path path = configPath();
		if (!Files.exists(path)) {
			return;
		}
		try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement rootElement = JsonParser.parseReader(reader);
			if (rootElement == null || !rootElement.isJsonObject()) {
				return;
			}
			JsonObject root = rootElement.getAsJsonObject();
			JsonElement lastTabElement = root.get("lastTab");
			if (lastTabElement != null && lastTabElement.isJsonPrimitive()) {
				manager.setLastTabId(lastTabElement.getAsString());
			}
			JsonElement offsetXElement = root.get("panelOffsetX");
			JsonElement offsetYElement = root.get("panelOffsetY");
			if (offsetXElement != null && offsetXElement.isJsonPrimitive()
					&& offsetYElement != null && offsetYElement.isJsonPrimitive()) {
				manager.setPanelOffset(offsetXElement.getAsFloat(), offsetYElement.getAsFloat());
			}
			for (Module module : manager.getModules()) {
				JsonElement moduleElement = root.get(module.getName());
				if (moduleElement == null || !moduleElement.isJsonObject()) {
					continue;
				}
				JsonObject moduleObject = moduleElement.getAsJsonObject();
				if (moduleObject.has("enabled") && moduleObject.get("enabled").isJsonPrimitive()) {
					// The GUI module is never stored as enabled, it is always off at startup.
					boolean enabled = manager.isGuiModule(module) ? false
							: moduleObject.get("enabled").getAsBoolean();
					module.setEnabled(enabled);
				}
				JsonElement settingsElement = moduleObject.get("settings");
				if (settingsElement == null || !settingsElement.isJsonObject()) {
					continue;
				}
				JsonObject settingsObject = settingsElement.getAsJsonObject();
				for (Setting setting : module.getSettings()) {
					JsonElement value = settingsObject.get(setting.getName());
					if (value == null) {
						continue;
					}
					try {
						if (setting instanceof MultiSelectSetting multiSetting) {
							if (value.isJsonArray()) {
								List<String> names = new ArrayList<>();
								for (JsonElement element : value.getAsJsonArray()) {
									if (element != null && element.isJsonPrimitive()) {
										names.add(element.getAsString());
									}
								}
								multiSetting.setSelectedNames(names);
							}
							continue;
						}
						if (!value.isJsonPrimitive()) {
							continue;
						}
						if (setting instanceof BooleanSetting booleanSetting) {
							booleanSetting.setEnabled(value.getAsBoolean());
						} else if (setting instanceof ModeSetting modeSetting) {
							modeSetting.setMode(value.getAsString());
						} else if (setting instanceof KeybindSetting keybindSetting) {
							keybindSetting.setKeyCode(value.getAsInt());
						} else if (setting instanceof NumberSetting numberSetting) {
							numberSetting.setValue(value.getAsDouble());
						}
					} catch (RuntimeException ignored) {
					}
				}
			}
		} catch (IOException | RuntimeException exception) {
			LOGGER.warn("Failed to load XOR Client config", exception);
		}
	}

	public static void save(ModuleManager manager) {
		Path path = configPath();
		try {
			JsonObject root = new JsonObject();
			root.addProperty("lastTab", manager.getLastTabId());
			root.addProperty("panelOffsetX", manager.getPanelOffsetX());
			root.addProperty("panelOffsetY", manager.getPanelOffsetY());
			for (Module module : manager.getModules()) {
				JsonObject moduleObject = new JsonObject();
				moduleObject.addProperty("enabled", manager.isGuiModule(module) ? false : module.isEnabled());
				JsonObject settingsObject = new JsonObject();
				for (Setting setting : module.getSettings()) {
					if (setting instanceof BooleanSetting booleanSetting) {
						settingsObject.addProperty(setting.getName(), booleanSetting.isEnabled());
					} else if (setting instanceof ModeSetting modeSetting) {
						settingsObject.addProperty(setting.getName(), modeSetting.getMode());
					} else if (setting instanceof KeybindSetting keybindSetting) {
						settingsObject.addProperty(setting.getName(), keybindSetting.getKeyCode());
					} else if (setting instanceof NumberSetting numberSetting) {
						settingsObject.addProperty(setting.getName(), numberSetting.getValue());
					} else if (setting instanceof MultiSelectSetting multiSetting) {
						JsonArray array = new JsonArray();
						for (String option : multiSetting.getOptions()) {
							if (multiSetting.isSelected(option)) {
								array.add(option);
							}
						}
						settingsObject.add(setting.getName(), array);
					}
				}
				moduleObject.add("settings", settingsObject);
				root.add(module.getName(), moduleObject);
			}
			Files.createDirectories(path.getParent());
			try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(root, writer);
			}
		} catch (IOException | RuntimeException exception) {
			LOGGER.warn("Failed to save XOR Client config", exception);
		}
	}
}
