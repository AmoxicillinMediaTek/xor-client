package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icons;
import dev.xorclient.gui.Theme;
import dev.xorclient.module.ModuleTab;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Tab {
	private final ModuleTab tab;
	private float x;
	private float y;
	private float w;
	private float h;
	private boolean selected;
	private boolean iconOnly;

	public Tab(ModuleTab tab) {
		this.tab = tab;
	}

	public ModuleTab getTab() {
		return tab;
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public void setIconOnly(boolean iconOnly) {
		this.iconOnly = iconOnly;
	}

	public boolean isSelected() {
		return selected;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public void render(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		float radius = h / 2f;
		boolean hovered = contains(mouseX, mouseY);
		if (selected) {
			Draw.roundedBorder(graphics, x, y, w, h, radius, 1f, Theme.TAB_BORDER, Theme.TAB_BOTTOM);
			Draw.roundedGradient(graphics, x + 1f, y + 1f, w - 2f, h - 2f, Math.max(0f, radius - 1f),
					Theme.TAB_TOP, Theme.TAB_BOTTOM);
			Draw.roundedRect(graphics, x + h * 0.16f, y + h * 0.25f, Math.max(2f, h * 0.07f), h * 0.5f, 1.5f,
					Theme.ACCENT);
		} else if (hovered) {
			Draw.roundedRect(graphics, x, y, w, h, radius, Theme.TAB_HOVER);
		}

		int iconColor = selected ? Theme.ACCENT : Theme.TEXT_MUTED;
		float iconSize = h * 0.46f;
		float centerY = y + h / 2f;
		if (iconOnly) {
			Icons.draw(graphics, tab.getIcon(), x + w / 2f, centerY, iconSize, iconColor);
		} else {
			float iconCenterX = x + h * 0.62f;
			Icons.draw(graphics, tab.getIcon(), iconCenterX, centerY, iconSize, iconColor);
			float labelX = iconCenterX + iconSize * 0.5f + h * 0.22f;
			float maxWidth = x + w - labelX - h * 0.18f;
			int lineHeight = Theme.lineHeight(font);
			Draw.textTruncated(graphics, font, tab.getTitle(), labelX, Theme.centeredTextY(y, h, lineHeight), maxWidth,
					selected ? Theme.TEXT : Theme.TEXT_MUTED);
		}
	}
}
