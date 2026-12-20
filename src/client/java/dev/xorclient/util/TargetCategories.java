package dev.xorclient.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;

/**
 * Shared classification of the entities a module is allowed to target.
 */
public final class TargetCategories {
	public static final String PLAYERS = "Players";
	public static final String MOBS = "Mobs";
	public static final String ANIMALS = "Animals";

	private TargetCategories() {
	}

	/**
	 * Players are every other player, never the local one.
	 */
	public static boolean isPlayer(Entity entity, Player localPlayer) {
		return entity instanceof Player && entity != localPlayer;
	}

	/**
	 * Mobs are every hostile creature. Slimes, magma cubes, ghasts, phantoms, shulkers and
	 * the ender dragon are mobs too, they just are not part of the Monster class.
	 */
	public static boolean isMob(Entity entity) {
		return entity instanceof Monster || entity instanceof Slime || entity instanceof Enemy;
	}

	/**
	 * Animals are passive creatures, except the ones the local player tamed.
	 */
	public static boolean isAnimal(Entity entity, Player localPlayer) {
		if (!(entity instanceof Animal || entity instanceof WaterAnimal || entity instanceof AmbientCreature)) {
			return false;
		}
		if (entity instanceof TamableAnimal tamable && localPlayer != null && tamable.isOwnedBy(localPlayer)) {
			return false;
		}
		return true;
	}

	/**
	 * True when the entity belongs to at least one of the selected categories.
	 */
	public static boolean matches(Entity entity, Player localPlayer, boolean players, boolean mobs, boolean animals) {
		if (entity == null) {
			return false;
		}
		if (players && isPlayer(entity, localPlayer)) {
			return true;
		}
		if (mobs && isMob(entity)) {
			return true;
		}
		if (animals && isAnimal(entity, localPlayer)) {
			return true;
		}
		return false;
	}
}
