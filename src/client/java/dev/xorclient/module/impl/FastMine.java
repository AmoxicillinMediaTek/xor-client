package dev.xorclient.module.impl;

import dev.xorclient.mixin.MultiPlayerGameModeAccessor;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * Mines blocks faster by shortening the delay between breaks and boosting the break
 * speed.
 * <p>
 * The break delay is the time the client waits after a block was broken before it may
 * break the next one, vanilla waits five ticks. The speed multiplies the progress the
 * client gains every tick while a block is being broken.
 */
public final class FastMine extends Module {
	/** The break delay vanilla uses. */
	private static final int VANILLA_BREAK_DELAY = 5;

	private final NumberSetting breakDelay = new NumberSetting("Break delay", VANILLA_BREAK_DELAY, 1, 20, 1)
			.valueLabel(VANILLA_BREAK_DELAY, "5 (Minecraft)");
	private final NumberSetting speed = new NumberSetting("Speed", 1, 1, 100, 1, null, "x")
			.valueLabel(1, "1x (Minecraft)");

	private int lastCooldown;
	private float lastProgress;

	public FastMine() {
		super("FastMine", "Mines blocks faster by shortening the delay between breaks and boosting break speed.",
				ModuleTab.MISC);
		addSetting(breakDelay);
		addSetting(speed);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onEnable() {
		lastCooldown = 0;
		lastProgress = 0.0f;
	}

	@Override
	public void onDisable() {
		lastCooldown = 0;
		lastProgress = 0.0f;
	}

	@Override
	public void onTick(Minecraft client) {
		if (!isEnabled() || client == null || client.player == null || client.gameMode == null) {
			lastCooldown = 0;
			lastProgress = 0.0f;
			return;
		}
		MultiPlayerGameModeAccessor accessor = (MultiPlayerGameModeAccessor) client.gameMode;
		applyBreakDelay(accessor);
		applySpeed(accessor);
	}

	/**
	 * Vanilla sets the cooldown to five after every break, the setting replaces that
	 * value with the wanted delay.
	 */
	private void applyBreakDelay(MultiPlayerGameModeAccessor accessor) {
		int current = accessor.xorclient$getBlockBreakingCooldown();
		if (current == VANILLA_BREAK_DELAY && lastCooldown < VANILLA_BREAK_DELAY) {
			accessor.xorclient$setBlockBreakingCooldown((int) breakDelay.getValue());
		}
		lastCooldown = accessor.xorclient$getBlockBreakingCooldown();
	}

	/**
	 * Scales the progress that was gained in this tick, so the client breaks the block
	 * faster. The progress is scaled after the vanilla tick, the server still checks the
	 * break time on its own.
	 */
	private void applySpeed(MultiPlayerGameModeAccessor accessor) {
		float progress = accessor.xorclient$getBreakingProgress();
		float gained = progress - lastProgress;
		float factor = (float) speed.getValue();
		if (gained > 0.0f && factor > 1.0f) {
			float scaled = lastProgress + gained * factor;
			accessor.xorclient$setBreakingProgress(scaled);
			lastProgress = scaled;
			return;
		}
		lastProgress = progress;
	}
}
