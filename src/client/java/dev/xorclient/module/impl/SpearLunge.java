package dev.xorclient.module.impl;

import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.mixin.MinecraftInvoker;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.util.SlotSwaps;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class SpearLunge extends Module {
	private enum State {
		IDLE,
		ATTACK,
		HOLD
	}

	private final NumberSetting delay;
	private final BooleanSetting leftClickMode;
	private final KeybindSetting lungeKeybind;
	private State state = State.IDLE;
	private int targetSlot = -1;
	private int originalSlot = -1;
	private int ticksWaited;
	private boolean fromClick;
	private boolean attackKeyHeld;
	private InputConstants.Key pressedKey;

	public SpearLunge() {
		super("SpearLunge",
				"Automatically swaps to your spear and attacks to lunge forward, then returns to your original slot.",
				ModuleTab.COMBAT);
		this.delay = addSetting(new NumberSetting("Delay ticks", 1.0, 1.0, 10.0, 1.0));
		this.leftClickMode = addSetting(new BooleanSetting("Lunge with left click", false));
		this.lungeKeybind = addSetting(new KeybindSetting("Lunge Keybind", InputConstants.KEY_G, true, false));
		this.lungeKeybind.setDisabledWhen(() -> leftClickMode.isEnabled());
		this.lungeKeybind.setOnPress(this::triggerLunge);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.SPEAR;
	}

	@Override
	public void onEnable() {
		reset();
	}

	@Override
	public void onDisable() {
		reset();
	}

	@Override
	public void onTick(Minecraft client) {
		if (state == State.IDLE) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			reset();
			return;
		}
		if (state == State.ATTACK) {
			player.getInventory().setSelectedSlot(targetSlot);
			pressAttackKey(client);
			((MinecraftInvoker) client).xorclient$doAttack();
			state = State.HOLD;
			ticksWaited = 0;
		} else if (state == State.HOLD) {
			ticksWaited++;
			if (ticksWaited >= delayTicks()) {
				if (fromClick) {
					if (player.getInventory().getSelectedSlot() == targetSlot) {
						player.getInventory().setSelectedSlot(originalSlot);
					}
				} else {
					releaseAttackKey(client);
					player.getInventory().setSelectedSlot(originalSlot);
				}
				fromClick = false;
				state = State.IDLE;
			}
		}
	}

	public boolean isSwapActive() {
		return state != State.IDLE;
	}

	/**
	 * Called by the mixin when the player attacks, so the lunge can ride on the left click.
	 */
	public static void onUserAttack(Minecraft client) {
		if (client == null) {
			return;
		}
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return;
		}
		SpearLunge spearLunge = manager.getModule(SpearLunge.class);
		if (spearLunge == null) {
			return;
		}
		spearLunge.handleUserAttack(client);
	}

	private void handleUserAttack(Minecraft client) {
		if (!isEnabled() || !leftClickMode.isEnabled()) {
			return;
		}
		if (state != State.IDLE) {
			return;
		}
		if (client.player == null || client.screen != null) {
			return;
		}
		int spearSlot = findSpearSlot(client.player);
		if (spearSlot == -1) {
			return;
		}
		int current = client.player.getInventory().getSelectedSlot();
		if (spearSlot == current) {
			return;
		}
		if (SlotSwaps.isBusy()) {
			return;
		}
		originalSlot = current;
		targetSlot = spearSlot;
		client.player.getInventory().setSelectedSlot(spearSlot);
		fromClick = true;
		ticksWaited = 0;
		state = State.HOLD;
	}

	/**
	 * Swaps to the spear and starts the lunge. Bound to the lunge keybind.
	 */
	private void triggerLunge() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.level == null) {
			return;
		}
		LocalPlayer player = client.player;
		int target = findSpearSlot(player);
		int current = player.getInventory().getSelectedSlot();
		if (target != -1 && target != current) {
			startSwap(target, current);
		}
	}

	private void startSwap(int target, int original) {
		if (state != State.IDLE) {
			return;
		}
		if (SlotSwaps.isBusy()) {
			return;
		}
		targetSlot = target;
		originalSlot = original;
		ticksWaited = 0;
		state = State.ATTACK;
	}

	/**
	 * Finds the first spear or trident in the hotbar.
	 */
	public static int findSpearSlot(Player player) {
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
			if (name.contains("spear") || name.contains("trident")) {
				return slot;
			}
		}
		return -1;
	}

	private int delayTicks() {
		return (int) Math.max(1.0, Math.round(delay.getValue()));
	}

	private void pressAttackKey(Minecraft client) {
		InputConstants.Key attackKey = KeyBindingHelper.getBoundKeyOf(client.options.keyAttack);
		if (attackKey != null) {
			pressedKey = attackKey;
			KeyMapping.set(attackKey, true);
		}
		client.options.keyAttack.setDown(true);
		attackKeyHeld = true;
	}

	private void releaseAttackKey(Minecraft client) {
		if (pressedKey != null) {
			KeyMapping.set(pressedKey, false);
			pressedKey = null;
		}
		client.options.keyAttack.setDown(false);
		attackKeyHeld = false;
	}

	private void reset() {
		Minecraft client = Minecraft.getInstance();
		if (client != null) {
			if (attackKeyHeld) {
				releaseAttackKey(client);
			}
			LocalPlayer player = client.player;
			if (player != null && state != State.IDLE && targetSlot != -1
					&& player.getInventory().getSelectedSlot() == targetSlot) {
				player.getInventory().setSelectedSlot(originalSlot);
			}
		}
		fromClick = false;
		state = State.IDLE;
		targetSlot = -1;
		originalSlot = -1;
		ticksWaited = 0;
	}
}
