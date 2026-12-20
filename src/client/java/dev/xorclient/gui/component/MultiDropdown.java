package dev.xorclient.gui.component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icon;
import dev.xorclient.gui.Icons;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class MultiDropdown implements Popup {
	private static final float POPUP_PAD = 4f;

	private float x;
	private float y;
	private float w;
	private float h;
	private final List<String> options;
	private final Set<String> selected = new LinkedHashSet<>();
	private boolean open;
	private boolean disabled;
	private Consumer<String> onToggle;

	public MultiDropdown(List<String> options, Collection<String> selected) {
		this.options = options;
		setSelected(selected);
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setSelected(Collection<String> selected) {
		this.selected.clear();
		if (selected != null) {
			for (String option : options) {
				if (selected.contains(option)) {
					this.selected.add(option);
				}
			}
		}
	}

	public void setOnToggle(Consumer<String> onToggle) {
		this.onToggle = onToggle;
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

	@Override
	public boolean isOpen() {
		return open;
	}

	@Override
	public void setOpen(boolean open) {
		this.open = open;
	}

	@Override
	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private void toggle(String option) {
		if (!options.contains(option)) {
			return;
		}
		if (!selected.remove(option)) {
			selected.add(option);
		}
		if (onToggle != null) {
			onToggle.accept(option);
		}
	}

	private String buttonLabel() {
		if (!options.isEmpty() && selected.containsAll(options)) {
			return "All";
		}
		if (selected.isEmpty()) {
			return "None";
		}
		List<String> names = new ArrayList<>();
		for (String option : options) {
			if (selected.contains(option)) {
				names.add(option);
			}
		}
		return String.join(", ", names);
	}

	private float optionHeight(Font font) {
		return Math.max(Theme.textBoxHeight(font.lineHeight), h);
	}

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
			popupY = y - 3f - popupH;
		}
		popupY = Draw.clamp(popupY, 4f, Math.max(4f, screenH - 4f - popupH));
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
		float chevronSize = Math.min(h * 0.46f, 12f);
		float textMax = Math.max(4f, w - pad * 2f - chevronSize - 2f);
		String label = Draw.truncate(font, buttonLabel(), textMax, false);
		Draw.text(graphics, font, label, x + pad, Theme.centeredTextY(y, h, font.lineHeight), textColor, false);
		Icons.draw(graphics, Icon.CHEVRON_DOWN, x + w - pad - chevronSize / 2f, y + h / 2f, chevronSize,
				chevronColor);
	}

	@Override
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
		float boxSize = Math.max(6f, Math.min(optionH * 0.46f, 10f));
		for (int i = 0; i < options.size(); i++) {
			String option = options.get(i);
			float oy = py + POPUP_PAD + i * optionH;
			float ox = px + pad;
			float ow = pw - pad * 2f;
			boolean hovered = mouseX >= ox && mouseX < ox + ow && mouseY >= oy && mouseY < oy + optionH;
			boolean isSelected = selected.contains(option);
			if (hovered) {
				Draw.roundedRect(graphics, ox, oy, ow, optionH, 4f, Theme.POPUP_HOVER);
			}
			float boxX = ox + 3f;
			float boxY = oy + (optionH - boxSize) / 2f;
			if (isSelected) {
				Draw.roundedRect(graphics, boxX, boxY, boxSize, boxSize, 2f, Theme.ACCENT);
				float checkThickness = Math.max(1.4f, boxSize * 0.18f);
				Draw.thickLine(graphics, boxX + boxSize * 0.22f, boxY + boxSize * 0.54f, boxX + boxSize * 0.43f,
						boxY + boxSize * 0.75f, checkThickness, Theme.TEXT);
				Draw.thickLine(graphics, boxX + boxSize * 0.43f, boxY + boxSize * 0.75f, boxX + boxSize * 0.80f,
						boxY + boxSize * 0.28f, checkThickness, Theme.TEXT);
			} else {
				int x0 = Math.round(boxX);
				int y0 = Math.round(boxY);
				int x1 = Math.round(boxX + boxSize);
				int y1 = Math.round(boxY + boxSize);
				int borderColor = 0x40FFFFFF;
				if (x1 - x0 >= 3 && y1 - y0 >= 3) {
					graphics.fill(x0 + 1, y0, x1 - 1, y0 + 1, borderColor);
					graphics.fill(x0 + 1, y1 - 1, x1 - 1, y1, borderColor);
					graphics.fill(x0, y0 + 1, x0 + 1, y1 - 1, borderColor);
					graphics.fill(x1 - 1, y0 + 1, x1, y1 - 1, borderColor);
				} else if (x1 > x0 && y1 > y0) {
					graphics.fill(x0, y0, x1, y1, borderColor);
				}
			}
			float textX = boxX + boxSize + 6f;
			float textMax = Math.max(4f, ox + ow - 4f - textX);
			Draw.textTruncated(graphics, font, option, textX,
					Theme.centeredTextY(oy, optionH, font.lineHeight), textMax, Theme.TEXT, isSelected);
		}
	}

	@Override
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
				toggle(options.get(index));
				return true;
			}
		}
		open = false;
		return true;
	}
}
