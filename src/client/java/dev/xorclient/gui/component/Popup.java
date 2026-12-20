package dev.xorclient.gui.component;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared contract for dropdown-style settings widgets and their popups.
 */
public interface Popup {
	boolean isOpen();

	void setOpen(boolean open);

	boolean contains(double mx, double my);

	boolean mouseClicked(Font font, double mx, double my, int button, int screenW, int screenH);

	void renderPopup(GuiGraphics graphics, Font font, int mouseX, int mouseY, int screenW, int screenH);
}
