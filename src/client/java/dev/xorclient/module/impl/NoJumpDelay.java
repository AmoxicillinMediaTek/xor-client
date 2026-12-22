package dev.xorclient.module.impl;

import dev.xorclient.mixin.LivingEntityAccessor;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;

/**
 * Removes the jump delay while there is a block above your head.
 * <p>
 * Vanilla makes the player wait ten ticks between two jumps while the jump key is
 * held. That delay only makes sense in open space, under a low ceiling the player
 * can jump again right away.
 */
public final class NoJumpDelay extends Module {
	/** The height of one jump. */
	private static final double JUMP_HEIGHT = 1.25;

	public NoJumpDelay() {
		super("NoJumpDelay", "Removes the jump delay while there is a block above your head.", ModuleTab.PLAYER);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onTick(Minecraft client) {
		if (!isEnabled() || client == null || client.level == null || client.player == null) {
			return;
		}
		LocalPlayer player = client.player;
		if (!hasBlockAbove(client, player)) {
			return;
		}
		((LivingEntityAccessor) player).xorclient$setJumpingCooldown(0);
	}

	/**
	 * True when a block blocks the space above the player.
	 */
	private static boolean hasBlockAbove(Minecraft client, LocalPlayer player) {
		AABB box = player.getBoundingBox();
		AABB above = new AABB(box.minX, box.maxY, box.minZ, box.maxX, box.maxY + JUMP_HEIGHT, box.maxZ);
		return client.level.getBlockCollisions(player, above).iterator().hasNext();
	}
}
