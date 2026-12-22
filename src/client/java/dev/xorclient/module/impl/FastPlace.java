package dev.xorclient.module.impl;

import dev.xorclient.mixin.MinecraftInvoker;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.BlockItem;

/**
 * Places blocks faster by removing the delay between placements.
 * <p>
 * Vanilla waits four ticks between two right click uses. Only blocks are affected,
 * every other item keeps the vanilla delay.
 */
public final class FastPlace extends Module {
	public FastPlace() {
		super("FastPlace", "Places blocks faster by removing the delay between placements.", ModuleTab.MISC);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onTick(Minecraft client) {
		if (!isEnabled() || client == null || client.player == null || client.screen != null) {
			return;
		}
		LocalPlayer player = client.player;
		if (!holdsBlock(player)) {
			return;
		}
		((MinecraftInvoker) client).xorclient$setItemUseCooldown(0);
	}

	/**
	 * True when the player holds a block in one of the two hands.
	 */
	private static boolean holdsBlock(LocalPlayer player) {
		return player.getMainHandItem().getItem() instanceof BlockItem
				|| player.getOffhandItem().getItem() instanceof BlockItem;
	}
}
