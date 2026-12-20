package dev.xorclient.gui.component;

import java.util.Locale;
import java.util.function.DoubleConsumer;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Slider {
	private static final float VALUE_WIDTH = 42f;

	private float x;
	private float y;
	private float w;
	private float h;
	private final double min;
	private final double max;
	private final double step;
	private double value;
	private boolean dragging;
	private DoubleConsumer onValue;

	public Slider(double min, double max, double step, double initialValue) {
		this.min = min;
		this.max = max;
		this.step = step;
		this.value = snap(initialValue);
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setValue(double value) {
		this.value = snap(value);
	}

	public double getValue() {
		return value;
	}

	public void setOnValue(DoubleConsumer onValue) {
		this.onValue = onValue;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public boolean isDragging() {
		return dragging;
	}

	private double snap(double raw) {
		double clamped = raw < min ? min : (raw > max ? max : raw);
		if (step > 0.0) {
			double steps = Math.round((clamped - min) / step);
			clamped = min + steps * step;
			if (clamped < min) {
				clamped = min;
			}
			if (clamped > max) {
				clamped = max;
			}
		}
		return clamped;
	}

	private float trackWidth() {
		return Math.max(24f, w - VALUE_WIDTH - 8f);
	}

	private void updateFromMouse(double mx) {
		float trackW = trackWidth();
		double fraction = Draw.clamp((mx - x) / trackW, 0.0, 1.0);
		double raw = min + fraction * (max - min);
		double next = snap(raw);
		if (Math.abs(next - value) > 1.0E-9) {
			value = next;
			if (onValue != null) {
				onValue.accept(value);
			}
		}
	}

	public boolean mousePressed(double mx, double my, int button) {
		if (button == 0 && contains(mx, my)) {
			dragging = true;
			updateFromMouse(mx);
			return true;
		}
		return false;
	}

	public void mouseDragged(double mx) {
		if (dragging) {
			updateFromMouse(mx);
		}
	}

	public void mouseReleased() {
		dragging = false;
	}

	private String formatValue() {
		if (step >= 1.0 || Math.abs(value - Math.rint(value)) < 1.0E-6) {
			return Long.toString(Math.round(value));
		}
		String text = String.format(Locale.ROOT, "%.2f", value);
		while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
			text = text.substring(0, text.length() - 1);
		}
		return text;
	}

	public void render(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		boolean hovered = contains(mouseX, mouseY);
		float trackX = x;
		float trackW = trackWidth();
		float trackH = 4f;
		float centerY = y + h / 2f;
		float trackY = centerY - trackH / 2f;

		Draw.roundedRect(graphics, trackX, trackY, trackW, trackH, trackH / 2f, Theme.TRACK_OFF);
		double fraction = max > min ? (value - min) / (max - min) : 0.0;
		fraction = Draw.clamp(fraction, 0.0, 1.0);
		float filledW = (float) (trackW * fraction);
		if (filledW > 0.5f) {
			Draw.roundedRect(graphics, trackX, trackY, Math.max(filledW, trackH), trackH, trackH / 2f, Theme.ACCENT);
		}

		float knobRadius = Draw.clamp(h * 0.32f, 4.5f, 7f);
		float knobX = trackX + filledW;
		int knobColor = hovered || dragging ? Theme.TEXT : Theme.ICON_LIGHT;
		Draw.fillCircle(graphics, knobX, centerY, knobRadius, knobColor);

		String text = formatValue();
		int lineHeight = Theme.lineHeight(font);
		float textWidth = Draw.textWidth(font, text);
		Draw.text(graphics, font, text, x + w - textWidth, Theme.centeredTextY(y, h, lineHeight), Theme.TEXT_MUTED);
	}
}
