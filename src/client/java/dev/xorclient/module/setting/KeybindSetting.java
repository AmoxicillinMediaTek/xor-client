package dev.xorclient.module.setting;

public final class KeybindSetting extends Setting {
	public static final int NONE = -1;

	private int keyCode;

	public KeybindSetting(String name) {
		this(name, NONE);
	}

	public KeybindSetting(String name, int defaultKeyCode) {
		super(name);
		this.keyCode = normalize(defaultKeyCode);
	}

	private static int normalize(int keyCode) {
		return keyCode < 0 ? NONE : keyCode;
	}

	public int getKeyCode() {
		return keyCode;
	}

	public void setKeyCode(int keyCode) {
		int normalized = normalize(keyCode);
		if (this.keyCode != normalized) {
			this.keyCode = normalized;
			onChange();
		}
	}
}
