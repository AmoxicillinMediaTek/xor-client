package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Label {
	private String text;
	private int color;

	public Label(String text, int color) {
		this.text = text;
		this.color = color;
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	public int getColor() {
		return color;
	}

	public void setColor(int color) {
		this.color = color;
	}

	public float width(Font font) {
		return Draw.textWidth(font, text);
	}

	public float height(Font font) {
		return Theme.lineHeight(font);
	}

	public void render(GuiGraphics graphics, Font font, float x, float y) {
		Draw.text(graphics, font, text, x, y, color);
	}

	public void renderTruncated(GuiGraphics graphics, Font font, float x, float y, float maxWidth) {
		Draw.textTruncated(graphics, font, text, x, y, maxWidth, color);
	}

	public void renderCentered(GuiGraphics graphics, Font font, float centerX, float y) {
		Draw.centered(graphics, font, text, centerX, y, color);
	}

	public void renderCenteredTruncated(GuiGraphics graphics, Font font, float centerX, float y, float maxWidth) {
		Draw.centeredTruncated(graphics, font, text, centerX, y, maxWidth, color);
	}

	public void renderScaled(GuiGraphics graphics, Font font, float x, float y, float scale) {
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(x, y);
			graphics.pose().scale(scale, scale);
			graphics.drawString(font, Theme.text(text), 0, 0, color, false);
		} finally {
			graphics.pose().popMatrix();
		}
	}
}
