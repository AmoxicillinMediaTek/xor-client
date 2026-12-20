package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class Label {
	private String text;
	private int color;
	private boolean bold;

	public Label(String text, int color, boolean bold) {
		this.text = text;
		this.color = color;
		this.bold = bold;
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

	public boolean isBold() {
		return bold;
	}

	public void setBold(boolean bold) {
		this.bold = bold;
	}

	public float width(Font font) {
		return Draw.textWidth(font, text, bold);
	}

	public float height(Font font) {
		return font.lineHeight;
	}

	public void render(GuiGraphics graphics, Font font, float x, float y) {
		Draw.text(graphics, font, text, x, y, color, bold);
	}

	public void renderTruncated(GuiGraphics graphics, Font font, float x, float y, float maxWidth) {
		Draw.textTruncated(graphics, font, text, x, y, maxWidth, color, bold);
	}

	public void renderCentered(GuiGraphics graphics, Font font, float centerX, float y) {
		Draw.centered(graphics, font, text, centerX, y, color, bold);
	}

	public void renderCenteredTruncated(GuiGraphics graphics, Font font, float centerX, float y, float maxWidth) {
		Draw.centeredTruncated(graphics, font, text, centerX, y, maxWidth, color, bold);
	}

	public void renderScaled(GuiGraphics graphics, Font font, float x, float y, float scale) {
		graphics.pose().pushMatrix();
		try {
			graphics.pose().translate(x, y);
			graphics.pose().scale(scale, scale);
			if (bold) {
				graphics.drawString(font, Component.literal(text).withStyle(ChatFormatting.BOLD), 0, 0, color, false);
			} else {
				graphics.drawString(font, text, 0, 0, color, false);
			}
		} finally {
			graphics.pose().popMatrix();
		}
	}
}
