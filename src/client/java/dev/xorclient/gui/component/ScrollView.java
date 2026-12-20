package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public final class ScrollView {
	private float x;
	private float y;
	private float w;
	private float h;
	private float contentHeight;
	private float scroll;

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		clamp();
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

	public float getScroll() {
		return scroll;
	}

	public void setScroll(float scroll) {
		this.scroll = scroll;
		clamp();
	}

	public void scrollBy(float delta) {
		this.scroll += delta;
		clamp();
	}

	public void setContentHeight(float contentHeight) {
		this.contentHeight = Math.max(0f, contentHeight);
		clamp();
	}

	public float getMaxScroll() {
		return Math.max(0f, contentHeight - h);
	}

	private void clamp() {
		float max = getMaxScroll();
		if (scroll < 0f) {
			scroll = 0f;
		} else if (scroll > max) {
			scroll = max;
		}
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public boolean overflows() {
		return contentHeight > h + 0.5f;
	}

	/**
	 * Returns {thumbX, thumbY, thumbW, thumbH, trackY, trackH} or null when not overflowing.
	 */
	public float[] thumbRect() {
		if (!overflows()) {
			return null;
		}
		float trackX = x + w - 6f;
		float trackY = y + 2f;
		float trackH = Math.max(1f, h - 4f);
		float thumbH = Math.max(22f, trackH * (h / contentHeight));
		if (thumbH > trackH) {
			thumbH = trackH;
		}
		float maxScroll = getMaxScroll();
		float t = maxScroll <= 0f ? 0f : scroll / maxScroll;
		float thumbY = trackY + (trackH - thumbH) * t;
		return new float[]{trackX, thumbY, 4f, thumbH, trackY, trackH};
	}

	public void renderScrollbar(GuiGraphics graphics) {
		float[] thumb = thumbRect();
		if (thumb == null) {
			return;
		}
		Draw.roundedRect(graphics, thumb[0], thumb[1], thumb[2], thumb[3], 2f, Theme.SCROLLBAR);
	}
}
