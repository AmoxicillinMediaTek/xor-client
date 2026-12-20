package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;

public final class Toggle {
	private boolean value;
	private float progress;
	private long lastNanos;
	private boolean disabled;
	private float x;
	private float y;
	private float w;
	private float h;

	public Toggle(boolean initialValue) {
		this.value = initialValue;
		this.progress = initialValue ? 1f : 0f;
		this.lastNanos = System.nanoTime();
	}

	public boolean getValue() {
		return value;
	}

	public void setValue(boolean value) {
		this.value = value;
	}

	public void setDisabled(boolean disabled) {
		this.disabled = disabled;
	}

	public boolean isDisabled() {
		return disabled;
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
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

	public void render(GuiGraphics graphics) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		long now = System.nanoTime();
		float deltaMs = (now - lastNanos) / 1_000_000f;
		lastNanos = now;
		if (deltaMs < 0f) {
			deltaMs = 0f;
		}
		if (deltaMs > 100f) {
			deltaMs = 100f;
		}
		float target = value ? 1f : 0f;
		float step = deltaMs / 150f;
		if (progress < target) {
			progress = Math.min(target, progress + step);
		} else if (progress > target) {
			progress = Math.max(target, progress - step);
		}

		float radius = h / 2f;
		int trackFill = Draw.lerpColor(Theme.TRACK_OFF, Theme.ACCENT, progress);
		int trackBorder = Draw.lerpColor(Theme.TRACK_OFF_BORDER, Theme.ACCENT_BORDER, progress);
		float knobRadius = Math.max(2f, h / 2f - 2.5f);
		float knobX = Draw.lerp(x + h / 2f, x + w - h / 2f, progress);
		int knobColor = Draw.lerpColor(Theme.KNOB_OFF, Theme.KNOB_ON, progress);
		if (disabled) {
			trackFill = Draw.dim(trackFill);
			trackBorder = Draw.dim(trackBorder);
			knobColor = Draw.dim(knobColor);
		}
		Draw.roundedBorder(graphics, x, y, w, h, radius, 1f, trackBorder, trackFill);
		Draw.fillCircle(graphics, knobX, y + h / 2f, knobRadius, knobColor);
	}
}
