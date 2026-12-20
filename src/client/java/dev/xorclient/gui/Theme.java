package dev.xorclient.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Central color palette, GUI font and layout helpers for every XOR Client component.
 */
public final class Theme {
	private Theme() {
	}

	public static final float FONT_SIZE = 7.0f;
	public static final float PAD = 4.0f;

	private static final FontDescription GUI_FONT = new FontDescription.Resource(
			Identifier.fromNamespaceAndPath("xorclient", "jetbrains"));

	public static final int ACCENT = 0xFF34D399;
	public static final int ACCENT_SOFT = 0x2E34D399;
	public static final int ACCENT_FAINT = 0x1F34D399;
	public static final int ACCENT_BADGE = 0x2634D399;
	public static final int ACCENT_BORDER = 0x5934D399;

	public static final int PANEL = 0xEB0E2B28;
	public static final int SIDEBAR = 0xFF0B2220;
	public static final int PANEL_BORDER = 0x4034D399;
	public static final int TOP_EDGE = 0x66C7F5E6;

	public static final int TAB_TOP = 0xFF1F5F54;
	public static final int TAB_BOTTOM = 0xFF123D37;
	public static final int TAB_BORDER = 0x5934D399;
	public static final int TAB_HOVER = 0x0FFFFFFF;

	public static final int CARD = 0x0FFFFFFF;
	public static final int CARD_HOVER = 0x1AFFFFFF;
	public static final int CARD_BORDER = 0x17FFFFFF;
	public static final int CARD_BORDER_HOVER = 0x26FFFFFF;

	public static final int TEXT = 0xFFFFFFFF;
	public static final int TEXT_MUTED = 0xFF9DB3AE;
	public static final int TEXT_SOFT = 0xFFD9E8E4;

	public static final int DIVIDER = 0x14FFFFFF;
	public static final int FIELD = 0x66000000;
	public static final int FIELD_HOVER = 0x80000000;
	public static final int FIELD_BORDER = 0x1AFFFFFF;

	public static final int POPUP = 0xFA0B2220;
	public static final int POPUP_HOVER = 0x14FFFFFF;
	public static final int POPUP_SELECTED = 0x2634D399;

	public static final int ICON_TILE_BG = 0x66000000;
	public static final int ICON_TILE_BORDER = 0x14FFFFFF;
	public static final int ICON_LIGHT = 0xFFE6F4F1;

	public static final int TRACK_OFF = 0x80000000;
	public static final int TRACK_OFF_BORDER = 0x1FFFFFFF;
	public static final int KNOB_OFF = 0xFF8B9A96;
	public static final int KNOB_ON = 0xFFFFFFFF;

	public static final int SCROLLBAR = 0x59FFFFFF;

	/**
	 * All GUI text must be built through this helper so it uses the bundled
	 * JetBrains Mono Bold font (with the vanilla fallback declared in jetbrains.json).
	 */
	public static Component text(String value) {
		return Component.literal(value == null ? "" : value).setStyle(Style.EMPTY.withFont(GUI_FONT));
	}

	/**
	 * Real line height of the GUI font. JetBrains Mono's ascender + descender is
	 * 1.32 em, which is 9.24 px at size 7; round up so descenders never clip while
	 * staying close to vanilla's 9 px line box.
	 */
	public static int lineHeight(Font font) {
		int measured = (int) Math.ceil(FONT_SIZE * 1.32f);
		return Math.max(font.lineHeight, measured);
	}

	/**
	 * Minimum comfortable height for a single-line text box.
	 */
	public static float textBoxHeight(int lineHeight) {
		return lineHeight + 2f * PAD;
	}

	/**
	 * Module card / grid card / settings row height rule:
	 * max(9% of panel height, 2 * lineHeight + 3 * pad).
	 */
	public static float cardHeight(float panelH, int lineHeight) {
		return Math.max(panelH * 0.09f, 2f * lineHeight + 3f * PAD);
	}

	/**
	 * Centered single-line label position: y + (h - lineHeight) / 2.
	 */
	public static float centeredTextY(float boxY, float boxH, int lineHeight) {
		return boxY + (boxH - lineHeight) / 2f;
	}
}
