package dev.xorclient.module.setting;

import java.util.function.BooleanSupplier;

public abstract class Setting {
	private final String name;
	private Runnable changeListener = () -> {
	};
	private BooleanSupplier disabledWhen;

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

	/**
	 * Optional condition that greys the setting out and blocks every interaction with it.
	 * It is evaluated every frame.
	 */
	public void setDisabledWhen(BooleanSupplier disabledWhen) {
		this.disabledWhen = disabledWhen;
	}

	public boolean isDisabled() {
		return disabledWhen != null && disabledWhen.getAsBoolean();
	}

	protected void onChange() {
		changeListener.run();
	}
}
