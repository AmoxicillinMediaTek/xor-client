package dev.xorclient.module.impl;

import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public final class NoEntityInteract extends Module {
	public static final String MODE_ONLY_BLOCKS = "Only blocks";
	public static final String MODE_ONLY_PICKAXE = "Only pickaxe";
	public static final String MODE_IGNORE_SWORD = "Ignore sword";
	public static final String MODE_IGNORE_AXE = "Ignore axe";

	private final ModeSetting mode;

	public NoEntityInteract() {
		super("NoEntityInteract",
				"Prevents interaction with entities you don't want to click, like armor stands during combat.",
				ModuleTab.PLAYER);
		this.mode = addSetting(new ModeSetting("Mode", MODE_ONLY_BLOCKS,
				MODE_ONLY_BLOCKS, MODE_ONLY_PICKAXE, MODE_IGNORE_SWORD, MODE_IGNORE_AXE));
		addSetting(new KeybindSetting("Keybind", KeybindSetting.NONE));
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!isEnabled() || !world.isClientSide() || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getMainHandItem();
			boolean cancel = switch (mode.getMode()) {
				case MODE_ONLY_BLOCKS -> stack.getItem() instanceof BlockItem;
				case MODE_ONLY_PICKAXE -> stack.is(ItemTags.PICKAXES);
				case MODE_IGNORE_SWORD -> !stack.is(ItemTags.SWORDS);
				case MODE_IGNORE_AXE -> !stack.is(ItemTags.AXES);
				default -> false;
			};
			if (cancel) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}
}
