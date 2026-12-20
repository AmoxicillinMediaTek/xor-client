package dev.xorclient.module.impl;

import java.util.Optional;

import dev.xorclient.XorClientClient;
import dev.xorclient.gui.Icon;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import dev.xorclient.module.setting.MultiSelectSetting;
import dev.xorclient.module.setting.NumberSetting;
import dev.xorclient.util.TargetCategories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Hitbox extends Module {
	private final NumberSetting width;
	private final NumberSetting height;
	private final MultiSelectSetting targets;

	public Hitbox() {
		super("Hitbox", "Enlarges the effective hitbox of entities, making them easier to hit.",
				ModuleTab.COMBAT);
		this.width = addSetting(new NumberSetting("Width", 0.0, 0.0, 3.0, 0.1, "Default"));
		this.height = addSetting(new NumberSetting("Height", 0.0, 0.0, 3.0, 0.1, "Default"));
		this.targets = addSetting(new MultiSelectSetting("Targets",
				TargetCategories.PLAYERS, TargetCategories.MOBS, TargetCategories.ANIMALS));
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public Icon getIcon() {
		return Icon.HITBOX;
	}

	/**
	 * The hitbox the module uses for an entity. It is the vanilla box when the module is
	 * off, when the entity does not match the selected targets or when both sizes are zero.
	 */
	public static AABB effectiveBox(Entity entity) {
		AABB box = entity.getBoundingBox();
		Hitbox module = module();
		if (module == null || !module.isEnabled() || !module.matches(entity)) {
			return box;
		}
		double width = module.width.getValue();
		double height = module.height.getValue();
		if (width <= 0.0 && height <= 0.0) {
			return box;
		}
		double dx = Math.max(0.0, width - box.getXsize()) / 2.0;
		double dy = Math.max(0.0, height - box.getYsize()) / 2.0;
		return box.inflate(dx, dy, dx);
	}

	/**
	 * Replaces the crosshair target with the closest entity that the enlarged hitbox hits.
	 */
	public static void updateCrosshairTarget(float partialTick) {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.level == null || client.player == null) {
			return;
		}
		Hitbox module = module();
		if (module == null || !module.isEnabled()) {
			return;
		}
		double width = module.width.getValue();
		double height = module.height.getValue();
		if (width <= 0.0 && height <= 0.0) {
			return;
		}
		LocalPlayer player = client.player;
		double reach = player.entityInteractionRange();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 end = eye.add(look.scale(reach));
		HitResult original = client.hitResult;
		double originalDistance = original != null && original.getType() != HitResult.Type.MISS
				? original.getLocation().distanceToSqr(eye)
				: reach * reach;

		AABB search = player.getBoundingBox()
				.expandTowards(look.scale(reach))
				.inflate(1.0 + Math.max(width, height));
		Entity best = null;
		Vec3 bestPosition = null;
		double bestDistance = Double.MAX_VALUE;
		for (Entity candidate : client.level.getEntities(player, search,
				entity -> !entity.isSpectator() && entity.canBeHitByProjectile())) {
			if (!module.matches(candidate)) {
				continue;
			}
			Optional<Vec3> hit = effectiveBox(candidate).clip(eye, end);
			if (hit.isEmpty()) {
				continue;
			}
			Vec3 position = hit.get();
			double distance = position.distanceToSqr(eye);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = candidate;
				bestPosition = position;
			}
		}
		if (best != null && bestPosition != null && bestDistance < originalDistance) {
			client.hitResult = new EntityHitResult(best, bestPosition);
			client.crosshairPickEntity = best;
		}
	}

	private boolean matches(Entity entity) {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client == null ? null : client.player;
		return TargetCategories.matches(entity, player,
				targets.isSelected(TargetCategories.PLAYERS),
				targets.isSelected(TargetCategories.MOBS),
				targets.isSelected(TargetCategories.ANIMALS));
	}

	private static Hitbox module() {
		ModuleManager manager = XorClientClient.getModuleManager();
		return manager == null ? null : manager.getModule(Hitbox.class);
	}
}
