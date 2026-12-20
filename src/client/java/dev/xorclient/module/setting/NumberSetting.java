package dev.xorclient.module.setting;

public final class NumberSetting extends Setting {
	private final double min;
	private final double max;
	private final double step;
	private double value;

	public NumberSetting(String name, double defaultValue, double min, double max, double step) {
		super(name);
		this.min = min;
		this.max = max;
		this.step = step;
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

	public void setValue(double raw) {
		double next = snap(raw);
		if (Math.abs(next - value) > 1.0E-9) {
			value = next;
			onChange();
		}
	}
}
