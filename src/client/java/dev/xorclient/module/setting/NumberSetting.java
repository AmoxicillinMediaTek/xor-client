package dev.xorclient.module.setting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NumberSetting extends Setting {
	/** One value of the setting and the label that is shown for it. */
	public record ValueLabel(double value, String label) {
	}

	private final double min;
	private final double max;
	private final double step;
	private final String zeroLabel;
	private final String suffix;
	private final List<ValueLabel> valueLabels = new ArrayList<>();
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

	/**
	 * Label that is shown instead of the number for one value, for example
	 * "5 (Minecraft)". The label replaces the number and the suffix.
	 */
	public NumberSetting valueLabel(double value, String label) {
		valueLabels.add(new ValueLabel(value, label));
		return this;
	}

	/**
	 * All labels that replace the number for a certain value.
	 */
	public List<ValueLabel> getValueLabels() {
		return Collections.unmodifiableList(valueLabels);
	}

	public void setValue(double raw) {
		double next = snap(raw);
		if (Math.abs(next - value) > 1.0E-9) {
			value = next;
			onChange();
		}
	}
}
