package dev.xorclient.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Procedural vector-like icons drawn from fills only.
 */
public final class Icons {
	private Icons() {
	}

	public static void draw(GuiGraphics graphics, Icon icon, float cx, float cy, float size, int color) {
		switch (icon) {
			case PERSON -> person(graphics, cx, cy, size, color);
			case GEAR -> gear(graphics, cx, cy, size, color);
			case LIST -> list(graphics, cx, cy, size, color);
			case GRID -> grid(graphics, cx, cy, size, color);
			case SEARCH -> search(graphics, cx, cy, size, color);
			case BACK -> back(graphics, cx, cy, size, color);
			case SLIDERS -> sliders(graphics, cx, cy, size, color);
			case CHEVRON_DOWN -> chevronDown(graphics, cx, cy, size, color);
			case SWORDS -> swords(graphics, cx, cy, size, color);
			case MACE -> mace(graphics, cx, cy, size, color);
			case SPEAR -> spear(graphics, cx, cy, size, color);
			case GLOBE -> globe(graphics, cx, cy, size, color);
			case PEARL -> pearl(graphics, cx, cy, size, color);
			case HITBOX -> hitbox(graphics, cx, cy, size, color);
			case DOTS -> dots(graphics, cx, cy, size, color);
			case BOOK -> book(graphics, cx, cy, size, color);
		}
	}

	/**
	 * Three small filled circles in a row.
	 */
	private static void dots(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float radius = Math.max(1.2f, s * 0.13f);
		float spacing = s * 0.30f;
		for (int i = -1; i <= 1; i++) {
			Draw.fillCircle(graphics, cx + i * spacing, cy, radius, color);
		}
	}

	/**
	 * A small closed book: a cover with a lighter page block on top.
	 */
	private static void book(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float w = s * 0.62f;
		float h = s * 0.44f;
		float x = cx - w / 2f;
		float y = cy - h / 2f;
		Draw.roundedRect(graphics, x, y, w, h, Math.max(1f, s * 0.06f), color);
		float spine = Math.max(1f, s * 0.07f);
		Draw.roundedRect(graphics, x + spine * 0.5f, y + h * 0.18f, w * 0.55f, h * 0.26f,
				Math.max(0.5f, s * 0.03f), 0xFFFFFFFF);
	}

	private static void person(GuiGraphics graphics, float cx, float cy, float s, int color) {
		Draw.fillCircle(graphics, cx, cy - s * 0.18f, s * 0.17f, color);
		Draw.fillCircleClipped(graphics, cx, cy + s * 0.33f, s * 0.31f, Float.NEGATIVE_INFINITY, cy + s * 0.37f,
				color);
	}

	private static void gear(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float ringRadius = s * 0.29f;
		float ringThickness = Math.max(1.4f, s * 0.15f);
		Draw.ringCircle(graphics, cx, cy, ringRadius, ringThickness, color);
		float toothInner = s * 0.24f;
		float toothOuter = s * 0.46f;
		float toothThickness = Math.max(1.3f, s * 0.15f);
		for (int i = 0; i < 8; i++) {
			double angle = i * Math.PI / 4.0;
			float dx = (float) Math.cos(angle);
			float dy = (float) Math.sin(angle);
			Draw.thickLine(graphics, cx + dx * toothInner, cy + dy * toothInner, cx + dx * toothOuter,
					cy + dy * toothOuter, toothThickness, color);
		}
	}

	private static void list(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float rowGap = s * 0.28f;
		float bullet = Math.max(1.5f, s * 0.14f);
		float lineHeight = Math.max(1.5f, s * 0.12f);
		for (int i = -1; i <= 1; i++) {
			float rowY = cy + i * rowGap;
			Draw.roundedRect(graphics, cx - s * 0.40f, rowY - bullet / 2f, bullet, bullet, bullet * 0.35f, color);
			Draw.roundedRect(graphics, cx - s * 0.16f, rowY - lineHeight / 2f, s * 0.56f, lineHeight,
					lineHeight * 0.5f, color);
		}
	}

	private static void grid(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float cell = s * 0.33f;
		float gap = s * 0.12f;
		float startX = cx - (cell * 2f + gap) / 2f;
		float startY = cy - (cell * 2f + gap) / 2f;
		float r = Math.max(1f, s * 0.07f);
		for (int row = 0; row < 2; row++) {
			for (int col = 0; col < 2; col++) {
				Draw.roundedRect(graphics, startX + col * (cell + gap), startY + row * (cell + gap), cell, cell, r,
						color);
			}
		}
	}

	private static void search(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float r = s * 0.29f;
		float thickness = Math.max(1.5f, s * 0.11f);
		float lensX = cx - s * 0.08f;
		float lensY = cy - s * 0.08f;
		Draw.ringCircle(graphics, lensX, lensY, r, thickness, color);
		Draw.thickLine(graphics, cx + s * 0.13f, cy + s * 0.13f, cx + s * 0.37f, cy + s * 0.37f,
				Math.max(1.5f, s * 0.12f), color);
	}

	private static void back(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float thickness = Math.max(1.5f, s * 0.13f);
		Draw.thickLine(graphics, cx - s * 0.34f, cy, cx + s * 0.34f, cy, thickness, color);
		Draw.thickLine(graphics, cx - s * 0.08f, cy - s * 0.24f, cx - s * 0.35f, cy, thickness, color);
		Draw.thickLine(graphics, cx - s * 0.08f, cy + s * 0.24f, cx - s * 0.35f, cy, thickness, color);
	}

	private static void sliders(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float thickness = Math.max(1.2f, s * 0.09f);
		float halfW = s * 0.38f;
		float[] ys = {cy - s * 0.27f, cy, cy + s * 0.27f};
		float[] knobOffsets = {-s * 0.10f, s * 0.16f, -s * 0.22f};
		for (int i = 0; i < 3; i++) {
			Draw.thickLine(graphics, cx - halfW, ys[i], cx + halfW, ys[i], thickness, color);
		}
		for (int i = 0; i < 3; i++) {
			Draw.fillCircle(graphics, cx + knobOffsets[i], ys[i], Math.max(1.8f, s * 0.13f), color);
		}
	}

	private static void chevronDown(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float thickness = Math.max(1.5f, s * 0.12f);
		Draw.thickLine(graphics, cx - s * 0.28f, cy - s * 0.13f, cx, cy + s * 0.16f, thickness, color);
		Draw.thickLine(graphics, cx + s * 0.28f, cy - s * 0.13f, cx, cy + s * 0.16f, thickness, color);
	}

	private static void swords(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float half = s * 0.40f;
		float thickness = Math.max(1.5f, s * 0.11f);
		// Two diagonal blades crossing each other.
		Draw.thickLine(graphics, cx - half, cy + half, cx + half, cy - half, thickness, color);
		Draw.thickLine(graphics, cx + half, cy + half, cx - half, cy - half, thickness, color);
		// Short crossguards near the lower ends of the blades.
		float guard = s * 0.13f;
		float guardOffset = half * 0.68f;
		Draw.thickLine(graphics, cx - guardOffset - guard, cy + guardOffset - guard,
				cx - guardOffset + guard, cy + guardOffset + guard, thickness, color);
		Draw.thickLine(graphics, cx + guardOffset - guard, cy + guardOffset + guard,
				cx + guardOffset + guard, cy + guardOffset - guard, thickness, color);
	}

	/**
	 * A mace: a thin diagonal handle with a small square head.
	 */
	private static void mace(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float handle = Math.max(1.5f, s * 0.11f);
		Draw.thickLine(graphics, cx - s * 0.32f, cy + s * 0.34f, cx + s * 0.06f, cy - s * 0.04f, handle, color);
		float head = s * 0.30f;
		Draw.roundedRect(graphics, cx + s * 0.01f, cy - s * 0.35f, head, head, s * 0.05f, color);
	}

	/**
	 * A spear: a thin diagonal shaft with a small pointed head.
	 */
	private static void spear(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float shaft = Math.max(1.4f, s * 0.09f);
		Draw.thickLine(graphics, cx - s * 0.32f, cy + s * 0.34f, cx + s * 0.17f, cy - s * 0.15f, shaft, color);
		float tip = Math.max(1.3f, s * 0.10f);
		Draw.thickLine(graphics, cx + s * 0.17f, cy - s * 0.15f, cx + s * 0.01f, cy - s * 0.21f, tip, color);
		Draw.thickLine(graphics, cx + s * 0.17f, cy - s * 0.15f, cx + s * 0.21f, cy + s * 0.01f, tip, color);
	}

	/**
	 * A globe: a circle with one horizontal and one vertical line.
	 */
	private static void globe(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float radius = s * 0.36f;
		float thickness = Math.max(1.3f, s * 0.09f);
		Draw.ringCircle(graphics, cx, cy, radius, thickness, color);
		Draw.thickLine(graphics, cx - radius, cy, cx + radius, cy, thickness, color);
		Draw.thickLine(graphics, cx, cy - radius, cx, cy + radius, thickness, color);
	}

	/**
	 * An ender pearl: a filled circle with a small highlight.
	 */
	private static void pearl(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float radius = s * 0.31f;
		Draw.fillCircle(graphics, cx, cy, radius, color);
		Draw.fillCircle(graphics, cx - s * 0.11f, cy - s * 0.11f, radius * 0.28f, 0xFFFFFFFF);
	}

	/**
	 * A hitbox: a square outline with small corner marks.
	 */
	private static void hitbox(GuiGraphics graphics, float cx, float cy, float s, int color) {
		float half = s * 0.32f;
		float thickness = Math.max(1.3f, s * 0.09f);
		float mark = s * 0.12f;
		Draw.thickLine(graphics, cx - half, cy - half, cx + half, cy - half, thickness, color);
		Draw.thickLine(graphics, cx - half, cy + half, cx + half, cy + half, thickness, color);
		Draw.thickLine(graphics, cx - half, cy - half, cx - half, cy + half, thickness, color);
		Draw.thickLine(graphics, cx + half, cy - half, cx + half, cy + half, thickness, color);
		Draw.thickLine(graphics, cx - half, cy - half, cx - half + mark, cy - half, thickness * 1.6f, color);
		Draw.thickLine(graphics, cx + half, cy + half, cx + half - mark, cy + half, thickness * 1.6f, color);
	}

	/**
	 * The sidebar XOR mark: one mint diagonal and one white diagonal crossing each other.
	 */
	public static void xLogo(GuiGraphics graphics, float cx, float cy, float size, int mintColor, int whiteColor) {
		float half = size * 0.38f;
		float thickness = Math.max(2f, size * 0.16f);
		Draw.thickLine(graphics, cx - half, cy - half, cx + half, cy + half, thickness, mintColor);
		Draw.thickLine(graphics, cx + half, cy - half, cx - half, cy + half, thickness, whiteColor);
	}
}
