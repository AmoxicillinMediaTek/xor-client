package dev.xorclient.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Display names, levels and maximum levels of the enchantments the game knows.
 * <p>
 * When a world is loaded the enchantments come from the dynamic registry of that
 * world, so modded enchantments are included as well. Without a world (in the main
 * menu) the built-in list of vanilla enchantments is used instead.
 */
public final class EnchantmentNames {
	private EnchantmentNames() {
	}

	/** One enchantment: its id, its display name and the highest level it can reach. */
	public record Info(String id, String name, int maxLevel) {
	}

	/** The vanilla enchantments and their maximum level, used when no world is loaded. */
	private static final String[][] VANILLA = {
		{"aqua_affinity", "1"},
		{"bane_of_arthropods", "5"},
		{"binding_curse", "1"},
		{"blast_protection", "4"},
		{"breach", "4"},
		{"channeling", "1"},
		{"density", "5"},
		{"depth_strider", "3"},
		{"efficiency", "5"},
		{"feather_falling", "4"},
		{"fire_aspect", "2"},
		{"fire_protection", "4"},
		{"flame", "1"},
		{"fortune", "3"},
		{"frost_walker", "2"},
		{"impaling", "5"},
		{"infinity", "1"},
		{"knockback", "2"},
		{"looting", "3"},
		{"loyalty", "3"},
		{"luck_of_the_sea", "3"},
		{"lunge", "3"},
		{"lure", "3"},
		{"mending", "1"},
		{"multishot", "1"},
		{"piercing", "4"},
		{"power", "5"},
		{"projectile_protection", "4"},
		{"protection", "4"},
		{"punch", "2"},
		{"quick_charge", "3"},
		{"respiration", "3"},
		{"riptide", "3"},
		{"sharpness", "5"},
		{"silk_touch", "1"},
		{"smite", "5"},
		{"soul_speed", "3"},
		{"sweeping_edge", "3"},
		{"swift_sneak", "3"},
		{"thorns", "3"},
		{"unbreaking", "3"},
		{"vanishing_curse", "1"},
		{"wind_burst", "3"}
	};

	/**
	 * The name of an enchantment, for example "Sharpness".
	 */
	public static String displayName(String id) {
		if (id == null || id.isEmpty()) {
			return "";
		}
		int colon = id.indexOf(':');
		if (colon <= 0 || colon >= id.length() - 1) {
			return id;
		}
		String namespace = id.substring(0, colon);
		String path = id.substring(colon + 1);
		return Component.translatable("enchantment." + namespace + "." + path).getString();
	}

	/**
	 * The level of an enchantment as a roman numeral, for example "V".
	 */
	public static String romanLevel(int level) {
		if (level < 1) {
			return String.valueOf(level);
		}
		return Component.translatable("enchantment.level." + level).getString();
	}

	/**
	 * Every known enchantment, sorted by its display name.
	 */
	public static List<Info> all() {
		List<Info> result = new ArrayList<>();
		ClientLevel level = clientLevel();
		if (level != null) {
			try {
				Registry<Enchantment> registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				for (Holder<Enchantment> holder : registry.listElements().toList()) {
					String id = holder.getRegisteredName();
					if (id == null || id.isEmpty()) {
						continue;
					}
					int maxLevel = holder.value().getMaxLevel();
					result.add(new Info(id, displayName(id), Math.max(1, maxLevel)));
				}
			} catch (RuntimeException exception) {
				result.clear();
			}
		}
		if (result.isEmpty()) {
			for (String[] entry : VANILLA) {
				String id = "minecraft:" + entry[0];
				result.add(new Info(id, displayName(id), Integer.parseInt(entry[1])));
			}
		}
		result.sort(Comparator.comparing((Info info) -> info.name().toLowerCase(Locale.ROOT))
				.thenComparing(info -> info.id()));
		return result;
	}

	private static ClientLevel clientLevel() {
		Minecraft client = Minecraft.getInstance();
		return client == null ? null : client.level;
	}
}
