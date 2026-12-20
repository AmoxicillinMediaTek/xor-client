package dev.xorclient.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.ModeSetting;
import dev.xorclient.module.setting.MultiSelectSetting;
import dev.xorclient.module.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoAttack extends Module {
	public static final String TARGET_PLAYERS = "Players";
	public static final String TARGET_MOBS = "Mobs";
	public static final String TARGET_ANIMALS = "Animals";
	public static final String MODE_ATTACK_PACKET = "AttackPacket";
	public static final String MODE_ATTACK_INPUT = "AttackInput";

	private final MultiSelectSetting targets;
	private final BooleanSetting attackNonEntity;
	private final BooleanSetting useItemCooldown;
	private final BooleanSetting smartCrit;
	private final ModeSetting attackMode;
	private final BooleanSetting shieldBreaker;
	private final NumberSetting range;

	private boolean releaseAttackButton;
	private int selectedSlotBeforeShieldBreak = -1;
	private int shieldBreakerAxeSlot = -1;

	public AutoAttack() {
		super("AutoAttack",
				"Automatically attacks when your crosshair is over an enemy.",
				ModuleTab.COMBAT);
		this.targets = addSetting(new MultiSelectSetting("Targets",
				TARGET_PLAYERS, TARGET_MOBS, TARGET_ANIMALS));
		this.attackNonEntity = addSetting(new BooleanSetting("Attack non entity", false));
		this.useItemCooldown = addSetting(new BooleanSetting("Use item cooldown", true));
		this.smartCrit = addSetting(new BooleanSetting("Smart Crit", false));
		this.attackMode = addSetting(new ModeSetting("Attack mode", MODE_ATTACK_INPUT,
				MODE_ATTACK_PACKET, MODE_ATTACK_INPUT));
		this.shieldBreaker = addSetting(new BooleanSetting("Shield Breaker", false));
		this.range = addSetting(new NumberSetting("Range", 3.5, 2.0, 4.0, 0.1));
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onEnable() {
		releaseAttackButton = false;
		selectedSlotBeforeShieldBreak = -1;
		shieldBreakerAxeSlot = -1;
	}

	@Override
	public void onDisable() {
		Minecraft client = Minecraft.getInstance();
		Player player = client == null ? null : client.player;
		releaseAttack();
		restoreShieldBreakerSlot(player);
	}

	@Override
	public void onTick(Minecraft client) {
		if (releaseAttackButton) {
			KeyMapping.set(InputConstants.Type.MOUSE.getOrCreate(0), false);
			releaseAttackButton = false;
			restoreShieldBreakerSlot(client.player);
		}
		if (!isEnabled()) {
			return;
		}
		LocalPlayer player = client.player;
		if (player == null || client.level == null) {
			restoreShieldBreakerSlot(player);
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			restoreShieldBreakerSlot(player);
			return;
		}
		if (client.screen != null) {
			restoreShieldBreakerSlot(player);
			return;
		}

		Entity target = findTarget(client, player);
		if (target == null || !isValidTarget(player, target)) {
			restoreShieldBreakerSlot(player);
			return;
		}

		boolean shieldBreaking = false;
		if (shieldBreaker.isEnabled() && target instanceof LivingEntity livingTarget && livingTarget.isUsingItem()
				&& isHoldingShield(livingTarget)) {
			int axeSlot = findAxeInHotbar(player);
			if (axeSlot == -1) {
				restoreShieldBreakerSlot(player);
			} else {
				int selectedSlot = player.getInventory().getSelectedSlot();
				if (selectedSlotBeforeShieldBreak == -1) {
					selectedSlotBeforeShieldBreak = selectedSlot;
				} else if (selectedSlot != shieldBreakerAxeSlot) {
					selectedSlotBeforeShieldBreak = selectedSlot;
				}
				shieldBreakerAxeSlot = axeSlot;
				player.getInventory().setSelectedSlot(shieldBreakerAxeSlot);
				shieldBreaking = true;
			}
		} else {
			restoreShieldBreakerSlot(player);
		}

		if (smartCrit.isEnabled()) {
			// A smart crit always needs a fully charged attack.
			if (player.getAttackStrengthScale(0.5f) < 1.0f) {
				return;
			}
			// Wait while the player is still rising in the air.
			if (!player.onGround() && !player.onClimbable() && !player.isInWater()
					&& player.getDeltaMovement().y >= 0.0) {
				return;
			}
		}
		if (shieldBreaking) {
			attack(client, player, target);
			return;
		}
		if (!smartCrit.isEnabled() && useItemCooldown.isEnabled()
				&& player.getAttackStrengthScale(0.0f) < 1.0f) {
			return;
		}
		attack(client, player, target);
	}

	private Entity findTarget(Minecraft client, Player player) {
		double reach = range.getValue();
		if (MODE_ATTACK_INPUT.equals(attackMode.getMode())) {
			HitResult hit = client.hitResult;
			if (!(hit instanceof EntityHitResult entityHit)) {
				return null;
			}
			if (player.getEyePosition().distanceToSqr(entityHit.getLocation()) > reach * reach) {
				return null;
			}
			return entityHit.getEntity();
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 end = eye.add(look.scale(reach));
		AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
		EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
				entity -> !entity.isSpectator() && entity.canBeHitByProjectile(), reach * reach);
		if (entityHit == null) {
			return null;
		}
		HitResult blockHit = player.pick(reach, 1.0f, false);
		if (blockHit.getType() == HitResult.Type.BLOCK
				&& blockHit.getLocation().distanceToSqr(eye) < entityHit.getLocation().distanceToSqr(eye)) {
			return null;
		}
		return entityHit.getEntity();
	}

	private boolean isValidTarget(Player player, Entity target) {
		if (target == null || target == player) {
			return false;
		}
		if (target instanceof LivingEntity living) {
			return isValidLivingTarget(player, living);
		}
		return attackNonEntity.isEnabled() && target.isAttackable()
				&& !(target instanceof Projectile)
				&& !(target instanceof HangingEntity);
	}

	private boolean isValidLivingTarget(Player player, LivingEntity target) {
		if (!target.isAlive() || target.isSpectator()) {
			return false;
		}
		if (target.getRootVehicle() == player.getRootVehicle()) {
			return false;
		}
		if (target instanceof Player && targets.isSelected(TARGET_PLAYERS)) {
			return true;
		}
		if (target instanceof Monster && targets.isSelected(TARGET_MOBS)) {
			return true;
		}
		if ((target instanceof Animal || target instanceof WaterAnimal || target instanceof AmbientCreature)
				&& targets.isSelected(TARGET_ANIMALS)) {
			if (target instanceof TamableAnimal tamable && tamable.isOwnedBy(player)) {
				return false;
			}
			return true;
		}
		return false;
	}

	private void attack(Minecraft client, Player player, Entity target) {
		if (MODE_ATTACK_PACKET.equals(attackMode.getMode())) {
			if (client.gameMode != null) {
				client.gameMode.attack(player, target);
				player.swing(InteractionHand.MAIN_HAND);
			}
			return;
		}
		InputConstants.Key attackButton = InputConstants.Type.MOUSE.getOrCreate(0);
		KeyMapping.set(attackButton, true);
		KeyMapping.click(attackButton);
		releaseAttackButton = true;
	}

	private int findAxeInHotbar(Player player) {
		for (int i = 0; i < 9; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.getItem() instanceof AxeItem || stack.is(ItemTags.AXES)) {
				return i;
			}
		}
		return -1;
	}

	private boolean isHoldingShield(LivingEntity entity) {
		ItemStack activeItem = entity.getActiveItem();
		return activeItem.getItem() instanceof ShieldItem || activeItem.is(Items.SHIELD);
	}

	private void restoreShieldBreakerSlot(Player player) {
		if (player != null && selectedSlotBeforeShieldBreak != -1
				&& player.getInventory().getSelectedSlot() == shieldBreakerAxeSlot) {
			player.getInventory().setSelectedSlot(selectedSlotBeforeShieldBreak);
		}
		selectedSlotBeforeShieldBreak = -1;
		shieldBreakerAxeSlot = -1;
	}

	private void releaseAttack() {
		if (releaseAttackButton) {
			KeyMapping.set(InputConstants.Type.MOUSE.getOrCreate(0), false);
			releaseAttackButton = false;
		}
	}

	/**
	 * True while the shield breaker holds a swapped hotbar slot for the axe.
	 */
	public boolean isShieldBreakSwapActive() {
		return selectedSlotBeforeShieldBreak != -1;
	}
}
