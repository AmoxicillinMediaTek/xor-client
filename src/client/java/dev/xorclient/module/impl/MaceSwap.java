package dev.xorclient.module.impl;

import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public final class MaceSwap extends Module {
	public static final String MODE_BREACH = "Breach";
	public static final String MODE_DENSITY = "Density";

	private static final int HOLD_TICKS = 5;

	private enum State {
		IDLE,
		HOLD
	}

	private final ModeSetting maceMode;
	private State state = State.IDLE;
	private int originalSlot = -1;
	private int maceSlot = -1;
	private int ticks;

	public MaceSwap() {
		super("MaceSwap",
				"Automatically swaps to your mace when you hit an enemy, then returns to your original slot.",
				ModuleTab.COMBAT);
		this.maceMode = addSetting(new ModeSetting("Mace Mode", MODE_BREACH, MODE_BREACH, MODE_DENSITY));
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.MACE;
	}

	@Override
	public void onEnable() {
		state = State.IDLE;
		originalSlot = -1;
		maceSlot = -1;
		ticks = 0;
	}

	@Override
	public void onDisable() {
		restoreSlot();
	}

	@Override
	public void onTick(Minecraft client) {
		if (state == State.IDLE) {
			return;
		}
		if (client.player == null || client.level == null) {
			restoreSlot();
			return;
		}
		ticks++;
		if (ticks >= HOLD_TICKS) {
			restoreSlot();
		}
	}

	/**
	 * Called right before the vanilla attack so the mace slot is sent before the attack packet.
	 */
	public void onAttack(Player player, Entity target) {
		if (!isEnabled()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.level == null || client.player == null || !client.level.isClientSide()) {
			return;
		}
		if (player != client.player) {
			return;
		}
		if (!(target instanceof LivingEntity living) || !living.isAlive()) {
			return;
		}
		if (state == State.HOLD) {
			ticks = 0;
			return;
		}
		if (isOtherModuleSwapping()) {
			return;
		}
		if (!canSmash(player)) {
			return;
		}
		int slot = findMaceSlot(player);
		if (slot == -1) {
			return;
		}
		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		if (selected == slot) {
			return;
		}
		originalSlot = selected;
		maceSlot = slot;
		ticks = 0;
		inventory.setSelectedSlot(slot);
		state = State.HOLD;
	}

	public boolean isSwapActive() {
		return state != State.IDLE;
	}

	private boolean canSmash(Player player) {
		return player.fallDistance > 1.5 && !player.isFallFlying();
	}

	private int findMaceSlot(Player player) {
		Inventory inventory = player.getInventory();
		ResourceKey<Enchantment> wanted = MODE_DENSITY.equals(maceMode.getMode())
				? Enchantments.DENSITY
				: Enchantments.BREACH;
		int firstMace = -1;
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (!stack.is(Items.MACE)) {
				continue;
			}
			if (firstMace == -1) {
				firstMace = slot;
			}
			if (hasEnchantment(stack, wanted)) {
				return slot;
			}
		}
		return firstMace;
	}

	private boolean hasEnchantment(ItemStack stack, ResourceKey<Enchantment> enchantment) {
		for (Holder<Enchantment> holder : stack.getEnchantments().keySet()) {
			if (holder.is(enchantment)) {
				return true;
			}
		}
		return false;
	}

	private boolean isOtherModuleSwapping() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		SpearLunge spearLunge = manager.getModule(SpearLunge.class);
		if (spearLunge != null && spearLunge.isSwapActive()) {
			return true;
		}
		AutoAttack autoAttack = manager.getModule(AutoAttack.class);
		return autoAttack != null && autoAttack.isShieldBreakSwapActive();
	}

	private void restoreSlot() {
		if (state == State.HOLD && maceSlot != -1) {
			Minecraft client = Minecraft.getInstance();
			Player player = client == null ? null : client.player;
			if (player != null && player.getInventory().getSelectedSlot() == maceSlot) {
				player.getInventory().setSelectedSlot(originalSlot);
			}
		}
		state = State.IDLE;
		originalSlot = -1;
		maceSlot = -1;
		ticks = 0;
	}
}
