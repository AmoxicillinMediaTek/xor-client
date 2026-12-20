package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public final class Card {
	private float x;
	private float y;
	private float w;
	private float h;
	private float radius = 8f;

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setRadius(float radius) {
		this.radius = radius;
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

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public void renderBackground(GuiGraphics graphics, double mouseX, double mouseY) {
		boolean hovered = contains(mouseX, mouseY);
		int fill = hovered ? Theme.CARD_HOVER : Theme.CARD;
		int border = hovered ? Theme.CARD_BORDER_HOVER : Theme.CARD_BORDER;
		Draw.roundedBorder(graphics, x, y, w, h, radius, 1f, border, fill);
	}
}
