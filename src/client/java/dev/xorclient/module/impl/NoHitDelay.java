package dev.xorclient.module.impl;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import dev.xorclient.XorClientClient;
import dev.xorclient.mixin.MinecraftInvoker;
import dev.xorclient.module.Module;
import dev.xorclient.module.ModuleManager;
import dev.xorclient.module.ModuleTab;
import dev.xorclient.module.setting.KeybindSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Removes the invulnerability ticks between hits. The client side click delay is removed
 * everywhere, the invulnerability of the hit entities only on the integrated server.
 */
public final class NoHitDelay extends Module {
	private static final long RECENT_NANOS = 1_500_000_000L;
	private static final Map<UUID, Long> RECENT_TARGETS = new ConcurrentHashMap<>();

	public NoHitDelay() {
		super("NoHitDelay", "Removes the default invulnerability ticks between hits.", ModuleTab.COMBAT);
		addSetting(new KeybindSetting("Keybind"));
	}

	@Override
	public void onTick(Minecraft client) {
		if (!moduleEnabled() || client == null || client.level == null) {
			return;
		}
		// The client keeps a short delay after a swing that missed.
		((MinecraftInvoker) client).xorclient$setMissTime(0);
	}

	@Override
	public void onDisable() {
		RECENT_TARGETS.clear();
	}

	/**
	 * Remembers a target that was hit, so the integrated server can drop its invulnerability.
	 */
	public static void onAttack(Entity target) {
		if (!moduleEnabled() || !(target instanceof LivingEntity living)) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.getSingleplayerServer() == null) {
			return;
		}
		RECENT_TARGETS.put(living.getUUID(), System.nanoTime());
	}

	/**
	 * Drops the invulnerability of the recent targets on the integrated server.
	 */
	public static void onServerTick(MinecraftServer server) {
		if (!moduleEnabled()) {
			RECENT_TARGETS.clear();
			return;
		}
		if (RECENT_TARGETS.isEmpty()) {
			return;
		}
		long now = System.nanoTime();
		RECENT_TARGETS.entrySet().removeIf(entry -> now - entry.getValue() > RECENT_NANOS);
		if (RECENT_TARGETS.isEmpty()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		LocalPlayer local = client == null ? null : client.player;
		UUID localId = local == null ? null : local.getUUID();
		for (UUID id : RECENT_TARGETS.keySet()) {
			if (localId != null && localId.equals(id)) {
				continue;
			}
			for (Level level : server.getAllLevels()) {
				Entity entity = level.getEntity(id);
				if (entity instanceof LivingEntity living) {
					living.invulnerableTime = 0;
				}
			}
		}
	}

	private static boolean moduleEnabled() {
		ModuleManager manager = XorClientClient.getModuleManager();
		if (manager == null) {
			return false;
		}
		NoHitDelay module = manager.getModule(NoHitDelay.class);
		return module != null && module.isEnabled();
	}
}
