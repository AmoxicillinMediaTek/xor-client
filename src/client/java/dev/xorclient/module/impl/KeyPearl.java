package dev.xorclient.module.impl;

import dev.xorclient.gui.Icon;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.util.SlotSwaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class KeyPearl extends Module {
	public static final String MODE_LEGIT = "Legit";
	public static final String MODE_SILENT = "Silent";

	private enum State {
		IDLE,
		ATTACK,
		HOLD
	}

	private final ModeSetting mode;
	private final NumberSetting delay;
	private final KeybindSetting throwKeybind;
	private State state = State.IDLE;
	private int originalSlot = -1;
	private int pearlSlot = -1;
	private int ticksWaited;

	public KeyPearl() {
		super("KeyPearl", "Throws an ender pearl with a key press and returns to your original slot.",
				ModuleTab.COMBAT);
		this.mode = addSetting(new ModeSetting("Mode", MODE_LEGIT, MODE_LEGIT, MODE_SILENT));
		this.delay = addSetting(new NumberSetting("Delay ticks", 1.0, 1.0, 10.0, 1.0));
		this.delay.setDisabledWhen(() -> MODE_SILENT.equals(mode.getMode()));
		this.throwKeybind = addSetting(new KeybindSetting("Throw Keybind", KeybindSetting.NONE, true, false));
		this.throwKeybind.setOnPress(this::throwPearl);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.PEARL;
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
			player.getInventory().setSelectedSlot(pearlSlot);
			usePearl(client, player);
			state = State.HOLD;
			ticksWaited = 0;
		} else if (state == State.HOLD) {
			ticksWaited++;
			if (ticksWaited >= delayTicks()) {
				if (player.getInventory().getSelectedSlot() == pearlSlot) {
					player.getInventory().setSelectedSlot(originalSlot);
				}
				state = State.IDLE;
			}
		}
	}

	public boolean isSwapActive() {
		return state != State.IDLE;
	}

	private void throwPearl() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.player == null || client.level == null || client.screen != null) {
			return;
		}
		LocalPlayer player = client.player;
		int slot = findPearlSlot(player);
		if (slot == -1) {
			return;
		}
		ItemStack stack = player.getInventory().getItem(slot);
		if (player.getCooldowns().isOnCooldown(stack)) {
			return;
		}
		if (SlotSwaps.isBusy()) {
			return;
		}
		int current = player.getInventory().getSelectedSlot();
		if (MODE_SILENT.equals(mode.getMode())) {
			player.getInventory().setSelectedSlot(slot);
			usePearl(client, player);
			player.getInventory().setSelectedSlot(current);
			if (client.getConnection() != null) {
				client.getConnection().send(new ServerboundSetCarriedItemPacket(current));
			}
			return;
		}
		if (slot == current) {
			usePearl(client, player);
			return;
		}
		startThrow(slot, current);
	}

	private void startThrow(int pearlSlot, int originalSlot) {
		if (state != State.IDLE) {
			return;
		}
		this.pearlSlot = pearlSlot;
		this.originalSlot = originalSlot;
		ticksWaited = 0;
		state = State.ATTACK;
	}

	private int findPearlSlot(LocalPlayer player) {
		for (int slot = 0; slot < 9; slot++) {
			if (player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
				return slot;
			}
		}
		return -1;
	}

	private void usePearl(Minecraft client, LocalPlayer player) {
		if (client.gameMode == null) {
			return;
		}
		client.gameMode.interact(player, InteractionHand.MAIN_HAND);
		player.swing(InteractionHand.MAIN_HAND);
	}

	private int delayTicks() {
		return (int) Math.max(1.0, Math.round(delay.getValue()));
	}

	private void reset() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client == null ? null : client.player;
		if (player != null && state != State.IDLE && pearlSlot != -1
				&& player.getInventory().getSelectedSlot() == pearlSlot) {
			player.getInventory().setSelectedSlot(originalSlot);
		}
		state = State.IDLE;
		pearlSlot = -1;
		originalSlot = -1;
		ticksWaited = 0;
	}
}
