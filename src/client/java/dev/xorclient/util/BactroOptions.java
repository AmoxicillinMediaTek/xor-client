package dev.xorclient.util;

import dev.xorclient.XorClientClient;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.Bactro;

/**
 * Live view of the Bactro module options for the mixins. Every getter returns the vanilla
 * value whenever the module is missing or turned off, so the mixins stay safe.
 */
public final class BactroOptions {
	private BactroOptions() {
	}

	public static boolean boatMap() {
		Bactro module = module();
		return module != null && module.isBoatMapEnabled();
	}

	public static boolean noElderGuardian() {
		Bactro module = module();
		return module != null && module.isNoElderGuardianEnabled();
	}

	public static boolean noFog() {
		Bactro module = module();
		return module != null && module.isNoFogEnabled();
	}

	public static boolean fullbright() {
		Bactro module = module();
		return module != null && module.isFullbrightEnabled();
	}

	public static boolean noPumpkinBlur() {
		Bactro module = module();
		return module != null && module.isNoPumpkinBlurEnabled();
	}

	/**
	 * Scale of the first person held item, 1.0 means no change.
	 */
	public static float itemScale() {
		Bactro module = module();
		if (module == null) {
			return 1.0F;
		}
		return (float) (module.getItemScale() / 100.0);
	}

	/**
	 * Vertical shift of the fire overlay in blocks, 0 means no change.
	 */
	public static float fireOffset() {
		Bactro module = module();
		if (module == null) {
			return 0.0F;
		}
		return (float) (module.getLowFireOffset() / 100.0);
	}

	/**
	 * Vertical shift of the held shield in blocks, 0 means no change.
	 */
	public static float shieldOffset() {
		Bactro module = module();
		if (module == null) {
			return 0.0F;
		}
		return (float) (module.getLowShieldOffset() / 100.0);
	}

	/**
	 * Scale of the totem pop up animation, 1.0 means no change.
	 */
	public static float totemScale() {
		Bactro module = module();
		if (module == null) {
			return 1.0F;
		}
		return (float) (module.getTotemOverlaySize() / 100.0);
	}

	private static Bactro module() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return null;
		}
		Bactro module = manager.getModule(Bactro.class);
		if (module == null || !module.isEnabled()) {
			return null;
		}
		return module;
	}
}
