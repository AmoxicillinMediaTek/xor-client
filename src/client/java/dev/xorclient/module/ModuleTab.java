package dev.xorclient.module;

import dev.xorclient.gui.Icon;

public enum ModuleTab {
	COMBAT("Combat", "Combat tools and utilities.", Icon.SWORDS),
	PLAYER("Player", "Player tools and utilities.", Icon.PERSON),
	SETTINGS("Settings", "XOR Client settings.", Icon.GEAR);

	private final String title;
	private final String subtitle;
	private final Icon icon;

	ModuleTab(String title, String subtitle, Icon icon) {
		this.title = title;
		this.subtitle = subtitle;
		this.icon = icon;
	}

	public String getTitle() {
		return title;
	}

	public String getSubtitle() {
		return subtitle;
	}

	public Icon getIcon() {
		return icon;
	}
}
