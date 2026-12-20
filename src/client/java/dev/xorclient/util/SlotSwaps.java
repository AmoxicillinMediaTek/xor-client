package dev.xorclient.util;

import dev.xorclient.XorClientClient;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.impl.AutoAttack;
import dev.xorclient.module.impl.KeyPearl;
import dev.xorclient.module.impl.MaceSwap;
import dev.xorclient.module.impl.SpearLunge;

/**
 * Keeps the slot swapping modules from fighting each other.
 */
public final class SlotSwaps {
	private SlotSwaps() {
	}

	/**
	 * True while another module holds a swapped hotbar slot.
	 */
	public static boolean isBusy() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		SpearLunge spearLunge = manager.getModule(SpearLunge.class);
		if (spearLunge != null && spearLunge.isSwapActive()) {
			return true;
		}
		KeyPearl keyPearl = manager.getModule(KeyPearl.class);
		if (keyPearl != null && keyPearl.isSwapActive()) {
			return true;
		}
		MaceSwap maceSwap = manager.getModule(MaceSwap.class);
		if (maceSwap != null && maceSwap.isSwapActive()) {
			return true;
		}
		AutoAttack autoAttack = manager.getModule(AutoAttack.class);
		return autoAttack != null && autoAttack.isShieldBreakSwapActive();
	}
}
