package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.NumberSetting;

/**
 * Visual tweaks ported from BactroMod.
 */
public final class Bactro extends Module {
	private final BooleanSetting boatMap;
	private final BooleanSetting noElderGuardian;
	private final BooleanSetting noFog;
	private final BooleanSetting fullbright;
	private final BooleanSetting itemScaling;
	private final NumberSetting itemScale;
	private final BooleanSetting lowFire;
	private final NumberSetting lowFireOffset;
	private final BooleanSetting lowShield;
	private final NumberSetting lowShieldOffset;
	private final BooleanSetting noPumpkinBlur;
	private final BooleanSetting totemOverlay;
	private final NumberSetting totemOverlaySize;

	public Bactro() {
		super("Bactro",
				"Visual tweaks: fullbright, no fog, low fire and shield, item scaling, totem size and more.",
				ModuleTab.WORLD);
		this.boatMap = addSetting(new BooleanSetting("Boat Map", false));
		this.noElderGuardian = addSetting(new BooleanSetting("No Elder Guardian Overlay", false));
		this.noFog = addSetting(new BooleanSetting("No Fog", false));
		this.fullbright = addSetting(new BooleanSetting("Fullbright", false));
		this.itemScaling = addSetting(new BooleanSetting("Item Scaling", false));
		this.itemScale = addSetting(new NumberSetting("Item Scale", 100.0, 1.0, 100.0, 1.0, null, "%"));
		this.itemScale.setDisabledWhen(() -> !itemScaling.isEnabled());
		this.lowFire = addSetting(new BooleanSetting("Low Fire", false));
		this.lowFireOffset = addSetting(new NumberSetting("Low Fire Offset", 0.0, -100.0, 100.0, 1.0));
		this.lowFireOffset.setDisabledWhen(() -> !lowFire.isEnabled());
		this.lowShield = addSetting(new BooleanSetting("Low Shield", false));
		this.lowShieldOffset = addSetting(new NumberSetting("Low Shield Offset", 0.0, -100.0, 100.0, 1.0));
		this.lowShieldOffset.setDisabledWhen(() -> !lowShield.isEnabled());
		this.noPumpkinBlur = addSetting(new BooleanSetting("No Pumpkin Blur", false));
		this.totemOverlay = addSetting(new BooleanSetting("Totem Overlay", false));
		this.totemOverlaySize = addSetting(new NumberSetting("Totem Overlay Size", 100.0, 1.0, 100.0, 1.0, null, "%"));
		this.totemOverlaySize.setDisabledWhen(() -> !totemOverlay.isEnabled());
		addSetting(new KeybindSetting("Keybind"));
	}

	public boolean isBoatMapEnabled() {
		return boatMap.isEnabled();
	}

	public boolean isNoElderGuardianEnabled() {
		return noElderGuardian.isEnabled();
	}

	public boolean isNoFogEnabled() {
		return noFog.isEnabled();
	}

	public boolean isFullbrightEnabled() {
		return fullbright.isEnabled();
	}

	public double getItemScale() {
		return itemScale.getValue();
	}

	public double getLowFireOffset() {
		return lowFireOffset.getValue();
	}

	public double getLowShieldOffset() {
		return lowShieldOffset.getValue();
	}

	public boolean isNoPumpkinBlurEnabled() {
		return noPumpkinBlur.isEnabled();
	}

	public double getTotemOverlaySize() {
		return totemOverlaySize.getValue();
	}
}
