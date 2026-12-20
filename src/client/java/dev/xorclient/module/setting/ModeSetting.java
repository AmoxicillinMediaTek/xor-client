package dev.xorclient.module.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModeSetting extends Setting {
	private final List<String> options;
	private String mode;

	public ModeSetting(String name, String defaultMode, String... options) {
		super(name);
		List<String> list = new ArrayList<>();
		for (String option : options) {
			list.add(option);
		}
		this.options = Collections.unmodifiableList(list);
		this.mode = this.options.contains(defaultMode) ? defaultMode : (this.options.isEmpty() ? "" : this.options.get(0));
	}

	public List<String> getOptions() {
		return options;
	}

	public String getMode() {
		return mode;
	}

	public void setMode(String mode) {
		if (mode != null && options.contains(mode) && !this.mode.equals(mode)) {
			this.mode = mode;
			onChange();
		}
	}
}
