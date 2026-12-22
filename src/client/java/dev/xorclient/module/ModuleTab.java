package dev.xorclient.module;

import dev.xorclient.gui.Icon;

public enum ModuleTab {
	COMBAT("combat", "Combat", "Combat tools and utilities.", Icon.SWORDS),
	PLAYER("player", "Player", "Player tools and utilities.", Icon.PERSON),
	WORLD("world", "World", "World tools and utilities.", Icon.GLOBE),
	MISC("misc", "Misc", "Misc tools and utilities.", Icon.DOTS),
	SETTINGS("settings", "Settings", "XOR Client settings.", Icon.GEAR);

	private final String id;
	private final String title;
	private final String subtitle;
	private final Icon icon;

	ModuleTab(String id, String title, String subtitle, Icon icon) {
		this.id = id;
		this.title = title;
		this.subtitle = subtitle;
		this.icon = icon;
	}

	public String getId() {
		return id;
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
