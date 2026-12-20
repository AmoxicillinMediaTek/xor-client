package dev.xorclient.gui.component;

import java.util.List;
import java.util.function.IntConsumer;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icon;
import dev.xorclient.gui.Icons;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Dropdown implements Popup {
	private static final float POPUP_PAD = 4f;

	private float x;
	private float y;
	private float w;
	private float h;
	private final List<String> options;
	private int selected;
	private boolean open;
	private boolean disabled;
	private IntConsumer onSelect;

	public Dropdown(List<String> options, int initialSelected) {
		this.options = options;
		this.selected = Math.max(0, Math.min(initialSelected, Math.max(0, options.size() - 1)));
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setSelected(int selected) {
		if (selected >= 0 && selected < options.size()) {
			this.selected = selected;
		}
	}

	public void setOnSelect(IntConsumer onSelect) {
		this.onSelect = onSelect;
	}

	public void setDisabled(boolean disabled) {
		this.disabled = disabled;
		if (disabled) {
			open = false;
		}
	}

	public boolean isDisabled() {
		return disabled;
	}

	public int getSelected() {
		return selected;
	}

	public boolean isOpen() {
		return open;
	}

	public void setOpen(boolean open) {
		this.open = open;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private float optionHeight(Font font) {
		return Math.max(Theme.textBoxHeight(font.lineHeight), h);
	}

	/**
	 * Returns {x, y, w, h} for the popup, clamped to stay on screen.
	 */
	public float[] popupBounds(Font font, int screenW, int screenH) {
		float optionH = optionHeight(font);
		float popupH = POPUP_PAD * 2f + options.size() * optionH;
		float popupW = Math.min(w, Math.max(20f, screenW - 8f));
		if (popupW < 20f) {
			popupW = Math.max(1f, screenW - 8f);
		}
		float popupX = Draw.clamp(x, 4f, Math.max(4f, screenW - 4f - popupW));
		float popupY = y + h + 3f;
		if (popupY + popupH > screenH - 4f) {
			popupY = screenH - 4f - popupH;
			if (popupY < 4f) {
				popupY = 4f;
			}
		}
		return new float[]{popupX, popupY, popupW, popupH};
	}

	public void renderButton(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		boolean hovered = contains(mouseX, mouseY) && !disabled;
		int borderColor = open || hovered ? Theme.ACCENT_BORDER : Theme.FIELD_BORDER;
		int fillColor = open || hovered ? Theme.FIELD_HOVER : Theme.FIELD;
		int textColor = Theme.TEXT;
		int chevronColor = Theme.TEXT_MUTED;
		if (disabled) {
			borderColor = Draw.dim(borderColor);
			fillColor = Draw.dim(fillColor);
			textColor = Draw.dim(textColor);
			chevronColor = Draw.dim(chevronColor);
		}
		Draw.roundedBorder(graphics, x, y, w, h, 6f, 1f, borderColor, fillColor);

		float pad = Math.max(6f, h * 0.36f);
		String label = options.isEmpty() ? "" : options.get(selected);
		float chevronSize = Math.min(h * 0.46f, 12f);
		float textMax = Math.max(4f, w - pad * 2f - chevronSize - 2f);
		Draw.textTruncated(graphics, font, label, x + pad, Theme.centeredTextY(y, h, font.lineHeight), textMax,
				textColor, false);
		Icons.draw(graphics, Icon.CHEVRON_DOWN, x + w - pad - chevronSize / 2f, y + h / 2f, chevronSize,
				chevronColor);
	}

	public void renderPopup(GuiGraphics graphics, Font font, int mouseX, int mouseY, int screenW, int screenH) {
		if (!open) {
			return;
		}
		float[] bounds = popupBounds(font, screenW, screenH);
		float px = bounds[0];
		float py = bounds[1];
		float pw = bounds[2];
		float ph = bounds[3];
		Draw.roundedBorder(graphics, px, py, pw, ph, 7f, 1f, Theme.ACCENT_BORDER, Theme.POPUP);

		float optionH = optionHeight(font);
		float pad = 5f;
		for (int i = 0; i < options.size(); i++) {
			float oy = py + POPUP_PAD + i * optionH;
			float ox = px + pad;
			float ow = pw - pad * 2f;
			boolean hovered = mouseX >= ox && mouseX < ox + ow && mouseY >= oy && mouseY < oy + optionH;
			boolean isSelected = i == selected;
			if (isSelected) {
				Draw.roundedRect(graphics, ox, oy, ow, optionH, 4f, Theme.POPUP_SELECTED);
			} else if (hovered) {
				Draw.roundedRect(graphics, ox, oy, ow, optionH, 4f, Theme.POPUP_HOVER);
			}
			Draw.textTruncated(graphics, font, options.get(i), ox + 7f,
					Theme.centeredTextY(oy, optionH, font.lineHeight), Math.max(4f, ow - 14f),
					isSelected ? Theme.ACCENT : Theme.TEXT, isSelected);
		}
	}

	public boolean mouseClicked(Font font, double mx, double my, int button, int screenW, int screenH) {
		if (disabled) {
			open = false;
			return false;
		}
		if (button != 0) {
			if (open) {
				open = false;
				return true;
			}
			return false;
		}
		if (!open) {
			if (contains(mx, my)) {
				open = true;
				return true;
			}
			return false;
		}
		float[] bounds = popupBounds(font, screenW, screenH);
		float px = bounds[0];
		float py = bounds[1];
		float pw = bounds[2];
		float pad = 5f;
		float ox = px + pad;
		float ow = pw - pad * 2f;
		float optionH = optionHeight(font);
		float optionsTop = py + POPUP_PAD;
		float optionsH = options.size() * optionH;
		if (mx >= ox && mx < ox + ow && my >= optionsTop && my < optionsTop + optionsH) {
			int index = (int) ((my - optionsTop) / optionH);
			if (index >= 0 && index < options.size()) {
				if (selected != index) {
					selected = index;
					if (onSelect != null) {
						onSelect.accept(index);
					}
				}
				open = false;
				return true;
			}
		}
		open = false;
		return true;
	}
}
