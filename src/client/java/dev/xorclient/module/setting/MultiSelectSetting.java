package dev.xorclient.module.setting;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class MultiSelectSetting extends Setting {
	private final List<String> options;
	private final Set<String> selected = new LinkedHashSet<>();

	public MultiSelectSetting(String name, String... options) {
		super(name);
		this.options = List.of(options);
		this.selected.addAll(this.options);
	}

	public List<String> getOptions() {
		return options;
	}

	public Set<String> getSelected() {
		return Collections.unmodifiableSet(selected);
	}

	public boolean isSelected(String option) {
		return selected.contains(option);
	}

	/**
	 * Keeps only names that are valid options; unknown names are ignored.
	 */
	public void setSelectedNames(Collection<String> names) {
		Set<String> next = new LinkedHashSet<>();
		if (names != null) {
			for (String option : options) {
				if (names.contains(option)) {
					next.add(option);
				}
			}
		}
		if (!next.equals(selected)) {
			selected.clear();
			selected.addAll(next);
			onChange();
		}
	}

	public void toggle(String option) {
		if (!options.contains(option)) {
			return;
		}
		if (!selected.remove(option)) {
			selected.add(option);
		}
		onChange();
	}
}
