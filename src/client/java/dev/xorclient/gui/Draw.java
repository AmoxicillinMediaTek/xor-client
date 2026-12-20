package dev.xorclient.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Lightweight drawing helpers built only on GuiGraphics.fill and text rendering.
 * Rounded rectangles are drawn as per-row corner insets plus a single middle band.
 */
public final class Draw {
	private Draw() {
	}

	public static float clamp(float value, float min, float max) {
		return value < min ? min : (value > max ? max : value);
	}

	public static double clamp(double value, double min, double max) {
		return value < min ? min : (value > max ? max : value);
	}

	public static int clamp(int value, int min, int max) {
		return value < min ? min : (value > max ? max : value);
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	public static int lerpColor(int top, int bottom, float t) {
		t = clamp(t, 0f, 1f);
		int a = (int) lerp((top >>> 24) & 0xFF, (bottom >>> 24) & 0xFF, t);
		int r = (int) lerp((top >>> 16) & 0xFF, (bottom >>> 16) & 0xFF, t);
		int g = (int) lerp((top >>> 8) & 0xFF, (bottom >>> 8) & 0xFF, t);
		int b = (int) lerp(top & 0xFF, bottom & 0xFF, t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	public static int withAlpha(int color, int alpha) {
		return (alpha << 24) | (color & 0x00FFFFFF);
	}

	/**
	 * Scales the alpha of a color down, used for greyed out settings.
	 */
	public static int dim(int color) {
		int alpha = (color >>> 24) & 0xFF;
		return withAlpha(color, Math.round(alpha * 0.4f));
	}

	public static void roundedRect(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color) {
		roundedRect(graphics, x, y, w, h, radius, color, true, true, true, true);
	}

	public static void roundedRect(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color,
			boolean roundTopLeft, boolean roundTopRight, boolean roundBottomLeft, boolean roundBottomRight) {
		if ((color >>> 24) == 0) {
			return;
		}
		int ix = Math.round(x);
		int iy = Math.round(y);
		int iw = Math.round(w);
		int ih = Math.round(h);
		if (iw <= 0 || ih <= 0) {
			return;
		}
		int r = Math.min(Math.round(radius), Math.min(iw, ih) / 2);
		if (r <= 0) {
			graphics.fill(ix, iy, ix + iw, iy + ih, color);
			return;
		}
		int x2 = ix + iw;
		for (int row = 0; row < r; row++) {
			float dy = r - (row + 0.5f);
			float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
			int left = roundTopLeft ? Math.round(inset) : 0;
			int right = roundTopRight ? Math.round(inset) : 0;
			int from = ix + left;
			int to = x2 - right;
			if (to > from) {
				graphics.fill(from, iy + row, to, iy + row + 1, color);
			}
		}
		if (iy + r < iy + ih - r) {
			graphics.fill(ix, iy + r, x2, iy + ih - r, color);
		}
		for (int row = 0; row < r; row++) {
			float dy = r - (row + 0.5f);
			float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
			int left = roundBottomLeft ? Math.round(inset) : 0;
			int right = roundBottomRight ? Math.round(inset) : 0;
			int from = ix + left;
			int to = x2 - right;
			if (to > from) {
				graphics.fill(from, iy + ih - 1 - row, to, iy + ih - row, color);
			}
		}
	}

	public static void roundedGradient(GuiGraphics graphics, float x, float y, float w, float h, float radius,
			int topColor, int bottomColor) {
		roundedGradient(graphics, x, y, w, h, radius, topColor, bottomColor, true, true, true, true);
	}

	public static void roundedGradient(GuiGraphics graphics, float x, float y, float w, float h, float radius,
			int topColor, int bottomColor, boolean roundTopLeft, boolean roundTopRight, boolean roundBottomLeft,
			boolean roundBottomRight) {
		int ix = Math.round(x);
		int iy = Math.round(y);
		int iw = Math.round(w);
		int ih = Math.round(h);
		if (iw <= 0 || ih <= 0) {
			return;
		}
		int r = Math.min(Math.round(radius), Math.min(iw, ih) / 2);
		int x2 = ix + iw;
		int y2 = iy + ih;
		for (int row = 0; row < ih; row++) {
			int yPos = iy + row;
			float t = ih <= 1 ? 0f : row / (float) (ih - 1);
			int color = lerpColor(topColor, bottomColor, t);
			int left = 0;
			int right = 0;
			if (row < r) {
				float dy = r - (row + 0.5f);
				float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
				if (roundTopLeft) {
					left = Math.round(inset);
				}
				if (roundTopRight) {
					right = Math.round(inset);
				}
			} else if (row >= ih - r) {
				int bottomRow = ih - 1 - row;
				float dy = r - (bottomRow + 0.5f);
				float inset = r - (float) Math.sqrt(Math.max(0f, r * r - dy * dy));
				if (roundBottomLeft) {
					left = Math.round(inset);
				}
				if (roundBottomRight) {
					right = Math.round(inset);
				}
			}
			int from = ix + left;
			int to = x2 - right;
			if (to > from) {
				graphics.fill(from, yPos, to, yPos + 1, color);
			}
		}
	}

	public static void roundedBorder(GuiGraphics graphics, float x, float y, float w, float h, float radius,
			float thickness, int borderColor, int fillColor) {
		roundedRect(graphics, x, y, w, h, radius, borderColor);
		float t = Math.max(1f, thickness);
		roundedRect(graphics, x + t, y + t, w - t * 2f, h - t * 2f, Math.max(0f, radius - t), fillColor);
	}

	public static void fillCircle(GuiGraphics graphics, float cx, float cy, float radius, int color) {
		fillCircleClipped(graphics, cx, cy, radius, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, color);
	}

	public static void fillCircleClipped(GuiGraphics graphics, float cx, float cy, float radius, float minY, float maxY,
			int color) {
		if (radius <= 0f || (color >>> 24) == 0) {
			return;
		}
		int y0 = (int) Math.floor(cy - radius);
		int y1 = (int) Math.ceil(cy + radius);
		for (int y = y0; y < y1; y++) {
			if (y < minY || y >= maxY) {
				continue;
			}
			float dy = (y + 0.5f) - cy;
			if (Math.abs(dy) > radius) {
				continue;
			}
			float dx = (float) Math.sqrt(Math.max(0f, radius * radius - dy * dy));
			int xa = Math.round(cx - dx);
			int xb = Math.round(cx + dx);
			if (xb > xa) {
				graphics.fill(xa, y, xb, y + 1, color);
			}
		}
	}

	public static void ringCircle(GuiGraphics graphics, float cx, float cy, float radius, float thickness, int color) {
		float inner = radius - Math.max(1f, thickness);
		if (radius <= 0f || inner <= 0f) {
			fillCircle(graphics, cx, cy, radius, color);
			return;
		}
		int y0 = (int) Math.floor(cy - radius);
		int y1 = (int) Math.ceil(cy + radius);
		for (int y = y0; y < y1; y++) {
			float dy = (y + 0.5f) - cy;
			if (Math.abs(dy) > radius) {
				continue;
			}
			float dxOuter = (float) Math.sqrt(Math.max(0f, radius * radius - dy * dy));
			int xa = Math.round(cx - dxOuter);
			int xb = Math.round(cx + dxOuter);
			if (Math.abs(dy) < inner) {
				float dxInner = (float) Math.sqrt(Math.max(0f, inner * inner - dy * dy));
				int ia = Math.round(cx - dxInner);
				int ib = Math.round(cx + dxInner);
				if (ia > xa) {
					graphics.fill(xa, y, ia, y + 1, color);
				}
				if (xb > ib) {
					graphics.fill(ib, y, xb, y + 1, color);
				}
			} else if (xb > xa) {
				graphics.fill(xa, y, xb, y + 1, color);
			}
		}
	}

	public static void thickLine(GuiGraphics graphics, float x1, float y1, float x2, float y2, float thickness,
			int color) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)));
		if (steps <= 0) {
			graphics.fill(Math.round(x1 - thickness / 2f), Math.round(y1 - thickness / 2f),
					Math.round(x1 + thickness / 2f), Math.round(y1 + thickness / 2f), color);
			return;
		}
		float half = Math.max(0.5f, thickness / 2f);
		int lastX = Integer.MIN_VALUE;
		int lastY = Integer.MIN_VALUE;
		for (int i = 0; i <= steps; i++) {
			float t = i / (float) steps;
			int px = Math.round(x1 + dx * t);
			int py = Math.round(y1 + dy * t);
			if (px == lastX && py == lastY) {
				continue;
			}
			lastX = px;
			lastY = py;
			int ax = Math.round(px - half);
			int ay = Math.round(py - half);
			int bx = Math.round(px + half);
			int by = Math.round(py + half);
			if (bx <= ax) {
				bx = ax + 1;
			}
			if (by <= ay) {
				by = ay + 1;
			}
			graphics.fill(ax, ay, bx, by, color);
		}
	}

	public static void enableScissor(GuiGraphics graphics, float x, float y, float w, float h) {
		graphics.enableScissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w),
				(int) Math.ceil(y + h));
	}

	public static int textWidth(Font font, String text, boolean bold) {
		if (text == null || text.isEmpty()) {
			return 0;
		}
		return font.width(Theme.text(text, bold));
	}

	public static String truncate(Font font, String text, float maxWidth, boolean bold) {
		if (text == null || text.isEmpty()) {
			return "";
		}
		if (textWidth(font, text, bold) <= maxWidth) {
			return text;
		}
		String ellipsis = "...";
		int ellipsisWidth = textWidth(font, ellipsis, bold);
		if (maxWidth <= ellipsisWidth) {
			return ellipsis;
		}
		int low = 0;
		int high = text.length();
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (textWidth(font, text.substring(0, mid), bold) + ellipsisWidth <= maxWidth) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		int end = low;
		while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) {
			end--;
		}
		return text.substring(0, end) + ellipsis;
	}

	public static void text(GuiGraphics graphics, Font font, String text, float x, float y, int color, boolean bold) {
		if (text == null || text.isEmpty()) {
			return;
		}
		graphics.drawString(font, Theme.text(text, bold), Math.round(x), Math.round(y), color, false);
	}

	public static void textTruncated(GuiGraphics graphics, Font font, String text, float x, float y, float maxWidth,
			int color, boolean bold) {
		text(graphics, font, truncate(font, text, maxWidth, bold), x, y, color, bold);
	}

	public static void centered(GuiGraphics graphics, Font font, String text, float centerX, float y, int color,
			boolean bold) {
		if (text == null || text.isEmpty()) {
			return;
		}
		int width = textWidth(font, text, bold);
		text(graphics, font, text, centerX - width / 2f, y, color, bold);
	}

	public static void centeredTruncated(GuiGraphics graphics, Font font, String text, float centerX, float y,
			float maxWidth, int color, boolean bold) {
		String shown = truncate(font, text, maxWidth, bold);
		int width = textWidth(font, shown, bold);
		text(graphics, font, shown, centerX - width / 2f, y, color, bold);
	}
}
