package dev.xorclient.gui.component;

import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public final class Divider {
	private float x;
	private float y;
	private float width;
	private int color = Theme.DIVIDER;

	public void setBounds(float x, float y, float width) {
		this.x = x;
		this.y = y;
		this.width = width;
	}

	public void setColor(int color) {
		this.color = color;
	}

	public void render(GuiGraphics graphics) {
		int ix = Math.round(x);
		int iy = Math.round(y);
		graphics.fill(ix, iy, Math.round(x + width), iy + 1, color);
	}
}
