package dev.xorclient.module.setting;

public abstract class Setting {
	private final String name;
	private Runnable changeListener = () -> {
	};

	protected Setting(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

	public void setChangeListener(Runnable changeListener) {
		this.changeListener = changeListener == null ? () -> {
		} : changeListener;
	}

	protected void onChange() {
		changeListener.run();
	}
}
