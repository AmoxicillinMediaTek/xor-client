package dev.xorclient.module.impl;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.XorClientClient;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.NumberSetting;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Times a jump at the moment of impact to reduce the knockback.
 */
public final class JumpReset extends Module {
	public static final String MODE_COUNTER = "Counter";
	public static final String MODE_EXPLOSIONS = "Explosions";
	public static final String MODE_ONLY_SPRINTING = "Only sprinting";

	private static final int COMBO_TIMEOUT_TICKS = 40;
	private static final int JUMP_COOLDOWN_TICKS = 10;

	private final ModeSetting mode;
	private final NumberSetting chance;
	private UUID lastAttacker;
	private LocalPlayer lastPlayer;
	private int hits;
	private int ticksSinceHit;
	private int ticksSinceJump = JUMP_COOLDOWN_TICKS;
	private boolean releaseNext;

	public JumpReset() {
		super("JumpReset", "Reduces knockback by timing a jump precisely at the moment of impact.",
				ModuleTab.COMBAT);
		this.mode = addSetting(new ModeSetting("Mode", MODE_COUNTER, MODE_COUNTER, MODE_EXPLOSIONS,
				MODE_ONLY_SPRINTING));
		this.chance = addSetting(new NumberSetting("Chance", 100.0, 0.0, 100.0, 1.0, null, "%"));
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onEnable() {
		resetState();
	}

	@Override
	public void onDisable() {
		restoreJumpKey(Minecraft.getInstance());
		resetState();
	}

	@Override
	public void onTick(Minecraft client) {
		ticksSinceHit++;
		ticksSinceJump++;
		if (ticksSinceHit > COMBO_TIMEOUT_TICKS) {
			hits = 0;
			lastAttacker = null;
		}
		if (client != null && client.player != lastPlayer) {
			hits = 0;
			lastAttacker = null;
			lastPlayer = client.player;
		}
		if (releaseNext) {
			releaseNext = false;
			restoreJumpKey(client);
		}
	}

	/**
	 * Handles the damage event of the local player.
	 */
	public static void onDamage(Minecraft client, ClientboundDamageEventPacket packet) {
		JumpReset module = module();
		if (module == null || !module.isEnabled() || client == null || packet == null) {
			return;
		}
		if (!client.isSameThread()) {
			return;
		}
		LocalPlayer player = client.player;
		Level level = client.level;
		if (player == null || level == null) {
			return;
		}
		if (packet.entityId() != player.getId()) {
			return;
		}
		Entity attacker = entityById(level, packet.sourceDirectId());
		if (!(attacker instanceof LivingEntity living)) {
			return;
		}
		module.handleMeleeHit(client, living.getUUID());
	}

	/**
	 * Handles an explosion that knocked the player back.
	 */
	public static void onExplosion(Minecraft client, ClientboundExplodePacket packet) {
		JumpReset module = module();
		if (module == null || !module.isEnabled() || client == null || packet == null) {
			return;
		}
		if (!client.isSameThread()) {
			return;
		}
		if (!MODE_EXPLOSIONS.equals(module.mode.getMode())) {
			return;
		}
		if (packet.playerKnockback().isEmpty()) {
			return;
		}
		module.performJump(client);
	}

	private void handleMeleeHit(Minecraft client, UUID attackerId) {
		if (!attackerId.equals(lastAttacker)) {
			lastAttacker = attackerId;
			hits = 0;
		}
		hits++;
		ticksSinceHit = 0;
		String currentMode = mode.getMode();
		if (MODE_ONLY_SPRINTING.equals(currentMode)) {
			LocalPlayer player = client.player;
			if (player != null && player.isSprinting()) {
				performJump(client);
			}
			return;
		}
		if (MODE_COUNTER.equals(currentMode) && (hits == 2 || hits == 4)) {
			performJump(client);
		}
	}

	private void performJump(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.screen != null) {
			return;
		}
		if (!player.onGround() || player.isSpectator()) {
			return;
		}
		if (player.isInWater() || player.isInLava() || player.onClimbable()) {
			return;
		}
		if (player.isPassenger() || player.isFallFlying() || player.getAbilities().flying) {
			return;
		}
		if (ticksSinceJump < JUMP_COOLDOWN_TICKS) {
			return;
		}
		int chanceValue = (int) Math.round(chance.getValue());
		if (chanceValue <= 0) {
			return;
		}
		if (ThreadLocalRandom.current().nextInt(100) >= chanceValue) {
			return;
		}
		ticksSinceJump = 0;
		client.options.keyJump.setDown(true);
		releaseNext = true;
	}

	private void restoreJumpKey(Minecraft client) {
		if (client == null || client.options == null) {
			return;
		}
		boolean down = false;
		InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(client.options.keyJump);
		if (bound != null && client.getWindow() != null) {
			down = InputConstants.isKeyDown(client.getWindow(), bound.getValue());
		}
		client.options.keyJump.setDown(down);
	}

	private void resetState() {
		lastAttacker = null;
		hits = 0;
		ticksSinceHit = 0;
		ticksSinceJump = JUMP_COOLDOWN_TICKS;
		releaseNext = false;
	}

	private static Entity entityById(Level level, int id) {
		if (id < 0) {
			return null;
		}
		return level.getEntity(id);
	}

	private static JumpReset module() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return null;
		}
		return manager.getModule(JumpReset.class);
	}
}
