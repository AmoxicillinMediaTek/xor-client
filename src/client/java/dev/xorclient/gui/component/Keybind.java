package dev.xorclient.gui.component;

import java.util.function.IntConsumer;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Keybind {
	private static final int MAX_KEY_CODE = 348; // GLFW_KEY_LAST

	private float x;
	private float y;
	private float w;
	private float h;
	private int keyCode;
	private final boolean allowNone;
	private final int fallbackKeyCode;
	private boolean listening;
	private boolean disabled;
	private IntConsumer onBind;

	public Keybind(int initialKeyCode) {
		this(initialKeyCode, true, KeybindSetting.NONE);
	}

	public Keybind(int initialKeyCode, boolean allowNone, int fallbackKeyCode) {
		this.allowNone = allowNone;
		boolean validFallback = fallbackKeyCode > 0 && fallbackKeyCode <= MAX_KEY_CODE;
		this.fallbackKeyCode = allowNone ? fallbackKeyCode
				: (validFallback ? fallbackKeyCode : InputConstants.KEY_RSHIFT);
		this.keyCode = normalize(initialKeyCode);
	}

	private int normalize(int keyCode) {
		if (keyCode <= 0 || keyCode > MAX_KEY_CODE) {
			return allowNone ? KeybindSetting.NONE : fallbackKeyCode;
		}
		return keyCode;
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setKeyCode(int keyCode) {
		this.keyCode = normalize(keyCode);
	}

	public int getKeyCode() {
		return keyCode;
	}

	public void setOnBind(IntConsumer onBind) {
		this.onBind = onBind;
	}

	public boolean isListening() {
		return listening;
	}

	public void setListening(boolean listening) {
		this.listening = listening;
	}

	public void setDisabled(boolean disabled) {
		this.disabled = disabled;
		if (disabled) {
			listening = false;
		}
	}

	public boolean isDisabled() {
		return disabled;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public boolean mouseClicked(double mx, double my, int button) {
		if (disabled) {
			return false;
		}
		if (button == 0 && contains(mx, my)) {
			listening = true;
			return true;
		}
		return false;
	}

	public boolean keyPressed(int key) {
		if (!listening || disabled) {
			return false;
		}
		int bound;
		if (key == InputConstants.KEY_ESCAPE) {
			bound = allowNone ? KeybindSetting.NONE : fallbackKeyCode;
		} else {
			bound = key;
		}
		keyCode = normalize(bound);
		listening = false;
		if (onBind != null) {
			onBind.accept(keyCode);
		}
		return true;
	}

	public static String keyName(int keyCode) {
		if (keyCode < 0) {
			return "None";
		}
		return InputConstants.Type.KEYSYM.getOrCreate(keyCode).getDisplayName().getString();
	}

	public void render(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		boolean hovered = contains(mouseX, mouseY) && !disabled;
		int fillColor = hovered || listening ? Theme.FIELD_HOVER : Theme.FIELD;
		int borderColor = listening ? Theme.ACCENT : (hovered ? Theme.CARD_BORDER_HOVER : Theme.FIELD_BORDER);
		int textColor = listening ? Theme.ACCENT : Theme.TEXT;
		if (disabled) {
			fillColor = Draw.dim(fillColor);
			borderColor = Draw.dim(borderColor);
			textColor = Draw.dim(textColor);
		}
		Draw.roundedBorder(graphics, x, y, w, h, 6f, 1f, borderColor, fillColor);
		String label = listening ? "Press a key..." : keyName(keyCode);
		Draw.centeredTruncated(graphics, font, label, x + w / 2f, Theme.centeredTextY(y, h, font.lineHeight), w - 12f,
				textColor, listening);
	}
}
