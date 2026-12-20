package dev.xorclient.module.impl;

import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.mixin.MinecraftInvoker;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

public final class SpearLunge extends Module {
	private enum State {
		IDLE,
		ATTACK,
		HOLD
	}

	private final NumberSetting delay;
	private final KeybindSetting lungeKeybind;
	private State state = State.IDLE;
	private int targetSlot = -1;
	private int originalSlot = -1;
	private int ticksWaited;
	private boolean attackKeyHeld;
	private InputConstants.Key pressedKey;

	public SpearLunge() {
		super("SpearLunge",
				"Automatically swaps to your spear and attacks to lunge forward, then returns to your original slot.",
				ModuleTab.COMBAT);
		this.delay = addSetting(new NumberSetting("Delay ticks", 1.0, 1.0, 10.0, 1.0));
		this.lungeKeybind = addSetting(new KeybindSetting("Lunge Keybind", InputConstants.KEY_G, true, false));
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
				releaseAttackKey(client);
				player.getInventory().setSelectedSlot(originalSlot);
				state = State.IDLE;
			}
		}
	}

	public boolean isSwapActive() {
		return state != State.IDLE;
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
		int target = -1;
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
			if (name.contains("spear") || name.contains("trident")) {
				target = slot;
				break;
			}
		}
		int current = player.getInventory().getSelectedSlot();
		if (target != -1 && target != current) {
			startSwap(target, current);
		}
	}

	private void startSwap(int target, int original) {
		if (state != State.IDLE) {
			return;
		}
		if (isMaceSwapHolding()) {
			return;
		}
		targetSlot = target;
		originalSlot = original;
		ticksWaited = 0;
		state = State.ATTACK;
	}

	private int delayTicks() {
		return (int) Math.max(1.0, Math.round(delay.getValue()));
	}

	private boolean isMaceSwapHolding() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		MaceSwap maceSwap = manager.getModule(MaceSwap.class);
		return maceSwap != null && maceSwap.isSwapActive();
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
		state = State.IDLE;
		targetSlot = -1;
		originalSlot = -1;
		ticksWaited = 0;
	}
}
