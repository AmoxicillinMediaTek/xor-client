package dev.xorclient.module.setting;

/**
 * A settings row that shows a pill button on the right side of the row.
 * Clicking the button runs the callback. Button settings are never written to
 * the config file, they only trigger an action.
 */
public class ButtonSetting extends Setting {
	private final String label;
	private Runnable action;

	public ButtonSetting(String name, String label) {
		super(name);
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public void setAction(Runnable action) {
		this.action = action;
	}

	public Runnable getAction() {
		return action;
	}

	/**
	 * Runs the callback, unless the setting is currently disabled.
	 */
	public void click() {
		if (isDisabled() || action == null) {
			return;
		}
		action.run();
	}
}
