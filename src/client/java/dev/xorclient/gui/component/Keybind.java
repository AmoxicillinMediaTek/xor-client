package dev.xorclient.gui.component;

import java.util.function.IntConsumer;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Keybind {
	private float x;
	private float y;
	private float w;
	private float h;
	private int keyCode;
	private boolean listening;
	private IntConsumer onBind;

	public Keybind(int initialKeyCode) {
		this.keyCode = initialKeyCode < 0 ? KeybindSetting.NONE : initialKeyCode;
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setKeyCode(int keyCode) {
		this.keyCode = keyCode < 0 ? KeybindSetting.NONE : keyCode;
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

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && contains(mx, my)) {
			listening = true;
			return true;
		}
		return false;
	}

	public boolean keyPressed(int key) {
		if (!listening) {
			return false;
		}
		int bound = key == InputConstants.KEY_ESCAPE ? KeybindSetting.NONE : key;
		keyCode = bound;
		listening = false;
		if (onBind != null) {
			onBind.accept(bound);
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
		boolean hovered = contains(mouseX, mouseY);
		int fillColor = hovered || listening ? Theme.FIELD_HOVER : Theme.FIELD;
		int borderColor = listening ? Theme.ACCENT : (hovered ? Theme.CARD_BORDER_HOVER : Theme.FIELD_BORDER);
		Draw.roundedBorder(graphics, x, y, w, h, 6f, 1f, borderColor, fillColor);
		String label = listening ? "Press a key..." : keyName(keyCode);
		int lineHeight = Theme.lineHeight(font);
		Draw.centeredTruncated(graphics, font, label, x + w / 2f, Theme.centeredTextY(y, h, lineHeight), w - 12f,
				listening ? Theme.ACCENT : Theme.TEXT);
	}
}
