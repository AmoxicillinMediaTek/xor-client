package dev.xorclient.module.setting;

public final class BooleanSetting extends Setting {
	private boolean value;

	public BooleanSetting(String name, boolean defaultValue) {
		super(name);
		this.value = defaultValue;
	}

	public boolean isEnabled() {
		return value;
	}

	public void setEnabled(boolean value) {
		if (this.value != value) {
			this.value = value;
			onChange();
		}
	}
}
