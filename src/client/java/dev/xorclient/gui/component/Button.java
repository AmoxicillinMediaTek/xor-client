package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icon;
import dev.xorclient.gui.Icons;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Button {
	private float x;
	private float y;
	private float w;
	private float h;
	private float radius = 6f;
	private int fill = Theme.CARD;
	private int hoverFill = Theme.CARD_HOVER;
	private int border = Theme.CARD_BORDER;
	private int hoverBorder = Theme.CARD_BORDER_HOVER;
	private int activeFill = Theme.ACCENT_SOFT;
	private int activeBorder = Theme.ACCENT_BORDER;
	private int iconColor = Theme.TEXT_MUTED;
	private int activeIconColor = Theme.ACCENT;
	private int textColor = Theme.TEXT;
	private Icon icon;
	private String label;
	private float iconSize = 16f;
	private boolean active;
	private boolean bold;
	private boolean disabled;
	private Runnable action;

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public float getX() {
		return x;
	}

	public float getY() {
		return y;
	}

	public float getWidth() {
		return w;
	}

	public float getHeight() {
		return h;
	}

	public void setColors(int fill, int hoverFill, int border, int hoverBorder) {
		this.fill = fill;
		this.hoverFill = hoverFill;
		this.border = border;
		this.hoverBorder = hoverBorder;
	}

	public void setActiveColors(int activeFill, int activeBorder, int activeIconColor) {
		this.activeFill = activeFill;
		this.activeBorder = activeBorder;
		this.activeIconColor = activeIconColor;
	}

	public void setIcon(Icon icon, int iconColor, float iconSize) {
		this.icon = icon;
		this.iconColor = iconColor;
		this.iconSize = iconSize;
	}

	public void setLabel(String label, int textColor, boolean bold) {
		this.label = label;
		this.textColor = textColor;
		this.bold = bold;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	/**
	 * Greys the button out and stops it from reacting to clicks.
	 */
	public void setDisabled(boolean disabled) {
		this.disabled = disabled;
	}

	public boolean isDisabled() {
		return disabled;
	}

	public void setRadius(float radius) {
		this.radius = radius;
	}

	public void setAction(Runnable action) {
		this.action = action;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public boolean mouseClicked(double mx, double my, int button) {
		if (disabled) {
			return false;
		}
		if (button == 0 && contains(mx, my)) {
			if (action != null) {
				action.run();
			}
			return true;
		}
		return false;
	}

	public void render(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		boolean hovered = !disabled && contains(mouseX, mouseY);
		int bg;
		int bd;
		int ic;
		int tc;
		if (active) {
			bg = activeFill;
			bd = activeBorder;
			ic = activeIconColor;
			tc = activeIconColor;
		} else {
			bg = hovered ? hoverFill : fill;
			bd = hovered ? hoverBorder : border;
			ic = iconColor;
			tc = textColor;
		}
		if (disabled) {
			bg = Draw.dim(bg);
			bd = Draw.dim(bd);
			ic = Draw.dim(ic);
			tc = Draw.dim(tc);
		}
		if ((bd >>> 24) != 0) {
			Draw.roundedBorder(graphics, x, y, w, h, radius, 1f, bd, bg);
		} else if ((bg >>> 24) != 0) {
			Draw.roundedRect(graphics, x, y, w, h, radius, bg);
		} else if (hovered) {
			Draw.roundedRect(graphics, x, y, w, h, radius, hoverFill);
		}

		float centerY = y + h / 2f;
		float textY = Theme.centeredTextY(y, h, font.lineHeight);
		if (icon != null && label != null) {
			float gap = h * 0.18f;
			float textWidth = Draw.textWidth(font, label, bold);
			float total = iconSize + gap + textWidth;
			float startX = x + (w - total) / 2f;
			Icons.draw(graphics, icon, startX + iconSize / 2f, centerY, iconSize, ic);
			Draw.textTruncated(graphics, font, label, startX + iconSize + gap, textY,
					Math.max(0f, x + w - startX - iconSize - gap - 3f), tc, bold);
		} else if (icon != null) {
			Icons.draw(graphics, icon, x + w / 2f, centerY, iconSize, ic);
		} else if (label != null) {
			Draw.centeredTruncated(graphics, font, label, x + w / 2f, textY, w - 8f, tc, bold);
		}
	}
}
