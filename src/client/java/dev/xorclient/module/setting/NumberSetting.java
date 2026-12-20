package dev.xorclient.module.setting;

public final class NumberSetting extends Setting {
	private final double min;
	private final double max;
	private final double step;
	private final String zeroLabel;
	private final String suffix;
	private double value;

	public NumberSetting(String name, double defaultValue, double min, double max, double step) {
		this(name, defaultValue, min, max, step, null);
	}

	public NumberSetting(String name, double defaultValue, double min, double max, double step, String zeroLabel) {
		this(name, defaultValue, min, max, step, zeroLabel, null);
	}

	public NumberSetting(String name, double defaultValue, double min, double max, double step, String zeroLabel,
			String suffix) {
		super(name);
		this.min = min;
		this.max = max;
		this.step = step;
		this.zeroLabel = zeroLabel;
		this.suffix = suffix;
		this.value = snap(defaultValue);
	}

	private double snap(double raw) {
		double clamped = raw < min ? min : (raw > max ? max : raw);
		if (step > 0.0) {
			double steps = Math.round((clamped - min) / step);
			clamped = min + steps * step;
			if (clamped < min) {
				clamped = min;
			}
			if (clamped > max) {
				clamped = max;
			}
		}
		return clamped;
	}

	public double getValue() {
		return value;
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public double getStep() {
		return step;
	}

	/**
	 * Label shown instead of the value when the value is zero, for example "Default".
	 */
	public String getZeroLabel() {
		return zeroLabel;
	}

	/**
	 * Text appended to the shown value, for example "%".
	 */
	public String getSuffix() {
		return suffix;
	}

	public void setValue(double raw) {
		double next = snap(raw);
		if (Math.abs(next - value) > 1.0E-9) {
			value = next;
			onChange();
		}
	}
}
