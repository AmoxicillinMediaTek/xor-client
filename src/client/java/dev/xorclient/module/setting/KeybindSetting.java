package dev.xorclient.module.setting;

import com.mojang.blaze3d.platform.InputConstants;

public final class KeybindSetting extends Setting {
	public static final int NONE = -1;
	private static final int MAX_KEY_CODE = 348; // GLFW_KEY_LAST

	private final int defaultKeyCode;
	private final boolean allowNone;
	private final boolean togglesModule;
	private int keyCode;
	private Runnable onPress;
	private boolean down;

	public KeybindSetting(String name) {
		this(name, NONE);
	}

	public KeybindSetting(String name, int defaultKeyCode) {
		this(name, defaultKeyCode, true, true);
	}

	public KeybindSetting(String name, int defaultKeyCode, boolean allowNone, boolean togglesModule) {
		super(name);
		this.allowNone = allowNone;
		this.togglesModule = togglesModule;
		if (isValidKeyCode(defaultKeyCode)) {
			this.defaultKeyCode = defaultKeyCode;
		} else {
			this.defaultKeyCode = allowNone ? NONE : InputConstants.KEY_RSHIFT;
		}
		this.keyCode = normalize(defaultKeyCode);
	}

	private static boolean isValidKeyCode(int keyCode) {
		return keyCode > 0 && keyCode <= MAX_KEY_CODE;
	}

	private int normalize(int keyCode) {
		if (!isValidKeyCode(keyCode)) {
			return allowNone ? NONE : defaultKeyCode;
		}
		return keyCode;
	}

	public int getKeyCode() {
		return keyCode;
	}

	public int getDefaultKeyCode() {
		return defaultKeyCode;
	}

	public boolean isAllowNone() {
		return allowNone;
	}

	public boolean togglesModule() {
		return togglesModule;
	}

	public void setKeyCode(int keyCode) {
		int normalized = normalize(keyCode);
		if (this.keyCode != normalized) {
			this.keyCode = normalized;
			onChange();
		}
	}

	/**
	 * Optional action run when this keybind is pressed. Only used by keybinds that do not
	 * toggle their module, so a module can bind an extra key to a custom action.
	 */
	public Runnable getOnPress() {
		return onPress;
	}

	public void setOnPress(Runnable onPress) {
		this.onPress = onPress;
	}

	public boolean isDown() {
		return down;
	}

	public void setDown(boolean down) {
		this.down = down;
	}
}
