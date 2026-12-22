package dev.xorclient.gui;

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

	public static final String FONT_MINECRAFT = "Minecraft";
	public static final String FONT_JETBRAINS_MONO = "JetBrains Mono";
	public static final String FONT_ROBOTO_MONO = "Roboto Mono";

	public static final float PAD = 4.0f;

	private static final FontDescription JETBRAINS_MONO_FONT = new FontDescription.Resource(
			Identifier.fromNamespaceAndPath("xorclient", "jetbrains"));
	private static final FontDescription ROBOTO_MONO_FONT = new FontDescription.Resource(
			Identifier.fromNamespaceAndPath("xorclient", "robotomono"));
	private static FontDescription activeFont;
	private static Runnable fontChangeListener = () -> {
	};

	public static final int ACCENT = 0xFF34D399;
	public static final int ACCENT_SOFT = 0x2E34D399;
	public static final int ACCENT_FAINT = 0x1F34D399;
	public static final int ACCENT_BADGE = 0x2634D399;
	public static final int ACCENT_BORDER = 0x5934D399;

	public static final int DANGER = 0xFFF87171;
	public static final int DANGER_SOFT = 0x26F87171;
	public static final int DANGER_BORDER = 0x59F87171;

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
	 * Sets the active GUI font option. A missing or unknown option falls back to vanilla.
	 */
	public static void setGuiFont(String option) {
		FontDescription next;
		if (FONT_JETBRAINS_MONO.equals(option)) {
			next = JETBRAINS_MONO_FONT;
		} else if (FONT_ROBOTO_MONO.equals(option)) {
			next = ROBOTO_MONO_FONT;
		} else {
			next = null;
		}
		boolean changed = next == null ? activeFont != null : !next.equals(activeFont);
		activeFont = next;
		if (changed) {
			fontChangeListener.run();
		}
	}

	public static void setFontChangeListener(Runnable listener) {
		fontChangeListener = listener == null ? () -> {
		} : listener;
	}

	public static void removeFontChangeListener(Runnable listener) {
		if (listener != null && fontChangeListener == listener) {
			fontChangeListener = () -> {
			};
		}
	}

	/**
	 * All GUI text must be built through this helper. Vanilla uses the plain
	 * Minecraft font (with bold only where requested); custom fonts never apply
	 * synthetic bold because the bundled files are already Bold.
	 */
	public static Component text(String value, boolean bold) {
		Style style;
		if (activeFont == null) {
			style = Style.EMPTY.withBold(bold);
		} else {
			style = Style.EMPTY.withFont(activeFont);
		}
		return Component.literal(value == null ? "" : value).setStyle(style);
	}

	/**
	 * Preferred alias for non-bold GUI text.
	 */
	public static Component text(String value) {
		return text(value, false);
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
