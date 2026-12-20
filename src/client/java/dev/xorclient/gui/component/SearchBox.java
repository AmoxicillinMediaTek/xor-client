package dev.xorclient.gui.component;

import dev.xorclient.gui.Draw;
import dev.xorclient.gui.Icon;
import dev.xorclient.gui.Icons;
import dev.xorclient.gui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class SearchBox {
	private float x;
	private float y;
	private float w;
	private float h;
	private float radius = 7f;
	private String query;

	public SearchBox(String initialQuery) {
		this.query = initialQuery == null ? "" : initialQuery;
	}

	public void setBounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public String getQuery() {
		return query;
	}

	public void setQuery(String query) {
		this.query = query == null ? "" : query;
	}

	public void append(String text) {
		if (text == null || text.isEmpty()) {
			return;
		}
		if (query.length() + text.length() > 64) {
			return;
		}
		query = query + text;
	}

	public void deleteLastChar() {
		if (query.isEmpty()) {
			return;
		}
		int codePoint = query.codePointBefore(query.length());
		int remove = Character.charCount(codePoint);
		query = query.substring(0, query.length() - remove);
	}

	public boolean contains(double mx, double my) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public void render(GuiGraphics graphics, Font font, double mouseX, double mouseY) {
		if (w <= 0f || h <= 0f) {
			return;
		}
		boolean hovered = contains(mouseX, mouseY);
		int borderColor = hovered ? Theme.ACCENT_BORDER : Theme.FIELD_BORDER;
		int fillColor = hovered ? Theme.FIELD_HOVER : Theme.FIELD;
		Draw.roundedBorder(graphics, x, y, w, h, radius, 1f, borderColor, fillColor);

		float pad = Math.max(5f, h * 0.26f);
		float iconSize = Math.min(h * 0.52f, 14f);
		float iconCx = x + pad + iconSize / 2f;
		Icons.draw(graphics, Icon.SEARCH, iconCx, y + h / 2f, iconSize, Theme.TEXT_MUTED);

		float textX = x + pad + iconSize + h * 0.14f;
		float maxWidth = Math.max(4f, x + w - pad - textX);
		int lineHeight = Theme.lineHeight(font);
		float textY = Theme.centeredTextY(y, h, lineHeight);
		if (query.isEmpty()) {
			Draw.textTruncated(graphics, font, "Search...", textX, textY, maxWidth, Theme.TEXT_MUTED);
		} else {
			String shown = Draw.truncate(font, query, maxWidth);
			Draw.text(graphics, font, shown, textX, textY, Theme.TEXT);
			if ((System.currentTimeMillis() / 530L) % 2L == 0L) {
				float caretX = textX + Draw.textWidth(font, shown) + 1f;
				if (caretX <= x + w - pad + 2f) {
					int top = Math.round(y + h * 0.26f);
					int bottom = Math.round(y + h * 0.74f);
					if (bottom > top) {
						graphics.fill(Math.round(caretX), top, Math.round(caretX) + 1, bottom, Theme.ACCENT);
					}
				}
			}
		}
	}
}
