package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icon;
import dev.xorclient.gui.Icons;
import net.minecraft.client.gui.GuiGraphics;

public final class IconTile {
	private float x;
	private float y;
	private float size;
	private float radius;
	private int fillColor;
	private int borderColor;
	private Icon icon;
	private int iconColor;
	private float iconScale = 0.54f;

	public IconTile(Icon icon, int fillColor, int borderColor, int iconColor) {
		this.icon = icon;
		this.fillColor = fillColor;
		this.borderColor = borderColor;
		this.iconColor = iconColor;
	}

	public void setBounds(float x, float y, float size, float radius) {
		this.x = x;
		this.y = y;
		this.size = size;
		this.radius = radius;
	}

	public void setIcon(Icon icon) {
		this.icon = icon;
	}

	public void setColors(int fillColor, int borderColor, int iconColor) {
		this.fillColor = fillColor;
		this.borderColor = borderColor;
		this.iconColor = iconColor;
	}

	public void setIconScale(float iconScale) {
		this.iconScale = iconScale;
	}

	public float getX() {
		return x;
	}

	public float getY() {
		return y;
	}

	public float getSize() {
		return size;
	}

	public void render(GuiGraphics graphics) {
		if (size <= 0f) {
			return;
		}
		if ((borderColor >>> 24) != 0) {
			Draw.roundedBorder(graphics, x, y, size, size, radius, 1f, borderColor, fillColor);
		} else {
			Draw.roundedRect(graphics, x, y, size, size, radius, fillColor);
		}
		if (icon != null) {
			Icons.draw(graphics, icon, x + size / 2f, y + size / 2f, size * iconScale, iconColor);
		}
	}
}
