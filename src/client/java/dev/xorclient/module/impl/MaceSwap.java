package dev.xorclient.module.impl;

import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.BooleanSetting;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.util.SlotSwaps;
import dev.xorclient.util.TargetCategories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MaceSwap extends Module {
	private static final int HOLD_TICKS = 5;
	private static final double DEFAULT_SPEAR_REACH = 4.5;

	private enum State {
		IDLE,
		HOLD,
		STEP_SPEAR,
		STEP_MACE
	}

	private final BooleanSetting maceExtend;
	private State state = State.IDLE;
	private int originalSlot = -1;
	private int maceSlot = -1;
	private int ticks;
	private int chainSlot = -1;
	private int chainSpearSlot = -1;
	private int chainMaceSlot = -1;
	private int chainTargetId = -1;
	private double chainReach = DEFAULT_SPEAR_REACH;

	public MaceSwap() {
		super("MaceSwap",
				"Automatically swaps to your mace when you hit an enemy, then returns to your original slot.",
				ModuleTab.COMBAT);
		this.maceExtend = addSetting(new BooleanSetting("Mace Extend", false));
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.MACE;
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
		Inventory inventory = player.getInventory();
		if (state == State.STEP_SPEAR || state == State.STEP_MACE) {
			if (inventory.getSelectedSlot() != chainSlot) {
				// The player changed the slot by hand, abort without touching it.
				abortChain();
				return;
			}
			if (state == State.STEP_SPEAR) {
				inventory.setSelectedSlot(chainSpearSlot);
				chainSlot = chainSpearSlot;
				state = State.STEP_MACE;
				return;
			}
			Entity target = client.level.getEntity(chainTargetId);
			if (target == null || !target.isAlive() || !isInReach(player, target)) {
				restoreSlot();
				return;
			}
			inventory.setSelectedSlot(chainMaceSlot);
			chainSlot = chainMaceSlot;
			maceSlot = chainMaceSlot;
			if (client.gameMode != null) {
				client.gameMode.attack(player, target);
				player.swing(InteractionHand.MAIN_HAND);
			}
			state = State.HOLD;
			ticks = 0;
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
		if (state != State.IDLE) {
			// The extend chain is running, do not swap again.
			return;
		}
		if (SlotSwaps.isBusy()) {
			return;
		}
		boolean falling = isFalling(player);
		int slot = findMaceSlot(player, falling);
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

	/**
	 * Handles a click on an enemy that is out of reach while falling.
	 *
	 * @return true when the click was handled and the vanilla attack must be skipped.
	 */
	public static boolean onUserAttack(Minecraft client) {
		if (client == null) {
			return false;
		}
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		MaceSwap maceSwap = manager.getModule(MaceSwap.class);
		if (maceSwap == null) {
			return false;
		}
		return maceSwap.handleUserAttack(client);
	}

	public boolean isSwapActive() {
		return state != State.IDLE;
	}

	private boolean handleUserAttack(Minecraft client) {
		if (!isEnabled() || !maceExtend.isEnabled() || state != State.IDLE) {
			return false;
		}
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.screen != null) {
			return false;
		}
		if (!isFalling(player)) {
			return false;
		}
		if (SlotSwaps.isBusy()) {
			return false;
		}
		if (client.hitResult instanceof EntityHitResult) {
			// The crosshair already has an entity, the normal swap rules handle that hit.
			return false;
		}
		int spearSlot = SpearLunge.findSpearSlot(player);
		if (spearSlot == -1) {
			return false;
		}
		int maceSlot = findMaceSlot(player, true);
		if (maceSlot == -1) {
			return false;
		}
		double reach = spearReach(player.getInventory().getItem(spearSlot));
		Entity target = findTarget(player, reach);
		if (target == null) {
			return false;
		}
		double vanillaReach = player.entityInteractionRange();
		if (target.distanceToSqr(player.getEyePosition()) <= vanillaReach * vanillaReach) {
			return false;
		}
		int anySlot = findAnyItemSlot(player, spearSlot, maceSlot);
		if (anySlot == -1) {
			return false;
		}
		originalSlot = player.getInventory().getSelectedSlot();
		chainTargetId = target.getId();
		chainReach = reach;
		chainSpearSlot = spearSlot;
		chainMaceSlot = maceSlot;
		chainSlot = anySlot;
		player.getInventory().setSelectedSlot(anySlot);
		state = State.STEP_SPEAR;
		return true;
	}

	private boolean isFalling(Player player) {
		return !player.onGround() && player.fallDistance > 1.5 && !player.isFallFlying();
	}

	private boolean isInReach(Player player, Entity target) {
		double reach = chainReach + 0.5;
		return target.distanceToSqr(player.getEyePosition()) <= reach * reach;
	}

	/**
	 * While falling the Density mace is used, on the ground only a Breach mace counts.
	 */
	private int findMaceSlot(Player player, boolean falling) {
		Inventory inventory = player.getInventory();
		ResourceKey<Enchantment> wanted = falling ? Enchantments.DENSITY : Enchantments.BREACH;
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
		return falling ? firstMace : -1;
	}

	private boolean hasEnchantment(ItemStack stack, ResourceKey<Enchantment> enchantment) {
		for (Holder<Enchantment> holder : stack.getEnchantments().keySet()) {
			if (holder.is(enchantment)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * A hotbar slot that is neither the spear nor the mace, used to look harmless.
	 */
	private int findAnyItemSlot(LocalPlayer player, int spearSlot, int maceSlot) {
		Inventory inventory = player.getInventory();
		int selected = inventory.getSelectedSlot();
		if (selected != spearSlot && selected != maceSlot) {
			return selected;
		}
		for (int slot = 0; slot < 9; slot++) {
			if (slot != spearSlot && slot != maceSlot) {
				return slot;
			}
		}
		return -1;
	}

	private double spearReach(ItemStack spear) {
		if (spear == null || spear.isEmpty()) {
			return DEFAULT_SPEAR_REACH;
		}
		Object value = spear.get(DataComponents.ATTACK_RANGE);
		if (value instanceof Number number) {
			return number.doubleValue();
		}
		return DEFAULT_SPEAR_REACH;
	}

	private Entity findTarget(Player player, double reach) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 end = eye.add(look.scale(reach));
		AABB box = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box,
				entity -> !entity.isSpectator() && entity.canBeHitByProjectile(), reach * reach);
		if (hit == null) {
			return null;
		}
		HitResult blockHit = player.pick(reach, 1.0f, false);
		if (blockHit.getType() == HitResult.Type.BLOCK
				&& blockHit.getLocation().distanceToSqr(eye) < hit.getLocation().distanceToSqr(eye)) {
			return null;
		}
		Entity entity = hit.getEntity();
		if (!TargetCategories.matches(entity, player, true, true, true)) {
			return null;
		}
		return entity;
	}

	private void restoreSlot() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client == null ? null : client.player;
		if (player != null && maceSlot != -1 && player.getInventory().getSelectedSlot() == maceSlot) {
			player.getInventory().setSelectedSlot(originalSlot);
		}
		state = State.IDLE;
		originalSlot = -1;
		maceSlot = -1;
		ticks = 0;
		chainSlot = -1;
		chainSpearSlot = -1;
		chainMaceSlot = -1;
		chainTargetId = -1;
	}

	private void abortChain() {
		state = State.IDLE;
		originalSlot = -1;
		maceSlot = -1;
		ticks = 0;
		chainSlot = -1;
		chainSpearSlot = -1;
		chainMaceSlot = -1;
		chainTargetId = -1;
	}

	private void reset() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client == null ? null : client.player;
		if (player != null && state != State.IDLE) {
			int selected = player.getInventory().getSelectedSlot();
			if (selected == chainSlot || selected == chainSpearSlot || selected == chainMaceSlot
					|| selected == maceSlot) {
				player.getInventory().setSelectedSlot(originalSlot);
			}
		}
		state = State.IDLE;
		originalSlot = -1;
		maceSlot = -1;
		ticks = 0;
		chainSlot = -1;
		chainSpearSlot = -1;
		chainMaceSlot = -1;
		chainTargetId = -1;
	}
}
