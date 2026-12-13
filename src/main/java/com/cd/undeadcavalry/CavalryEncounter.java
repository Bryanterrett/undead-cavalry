package com.cd.undeadcavalry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CavalryEncounter {
	public static final String RIDER_TAG_PREFIX = "undead-cavalry.encounter.";
	public static final int RIDER_HEALTH = 30;
	public static final int COMMANDER_HEALTH = 40;
	public static final int BOW_ESCORT_COUNT = 3;
	public static final int SPEAR_ESCORT_COUNT = 2;
	public static final int ESCORT_COUNT = BOW_ESCORT_COUNT + SPEAR_ESCORT_COUNT;
	private static final int MAX_HEALTH = COMMANDER_HEALTH + ESCORT_COUNT * RIDER_HEALTH;
	private static final int PROTECTED_HIT_COOLDOWN_TICKS = 8;
	private static final int KING_TRAIL_COLOR = 0xF5B81C;
	private static final int ESCORT_TRAIL_COLOR = 0xD9D4C7;

	private static final Map<ServerLevel, Map<UUID, CavalryEncounter>> LEVELS = new HashMap<>();

	private final Set<Skeleton> riders = new HashSet<>();
	private final Map<UUID, Float> health = new HashMap<>();
	private final ServerBossEvent bar;
	private final float maxHealth;
	private boolean wasProtected;
	private long lastProtectedFeedbackTick = Long.MIN_VALUE;

	private CavalryEncounter(UUID id, float maxHealth) {
		this.maxHealth = maxHealth;
		bar = new ServerBossEvent(id, Component.literal("Undead Cavalry"),
				BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
	}

	public static boolean isRider(Entity entity) {
		return entity instanceof Skeleton && (Commander.isCommander(entity) || encounterId(entity) != null);
	}

	public static boolean isProtected(Skeleton king) {
		if (!(king.level() instanceof ServerLevel level)) return false;
		CavalryEncounter group = findEncounter(level, king);
		return group != null && group.hasLivingEscorts(king.getUUID());
	}

	public static void onProtectedHit(ServerLevel level, Skeleton king, DamageSource source) {
		CavalryEncounter group = findEncounter(level, king);
		if (group == null) return;
		Entity direct = source.getDirectEntity();
		if (!(direct instanceof LivingEntity) && !(direct instanceof Projectile) && !(source.getEntity() instanceof Player)) {
			return;
		}
		long now = level.getGameTime();
		if (now - group.lastProtectedFeedbackTick < PROTECTED_HIT_COOLDOWN_TICKS) {
			return;
		}
		group.lastProtectedFeedbackTick = now;

		RandomSource random = level.getRandom();
		level.playSound(null, king.getX(), king.getY(), king.getZ(),
				SoundEvents.SHIELD_BLOCK.value(), king.getSoundSource(), 1.0F, 0.85F + random.nextFloat() * 0.2F);
		king.gameEvent(GameEvent.ENTITY_ACTION);

		List<Skeleton> escorts = group.livingLoadedEscorts();
		if (escorts.isEmpty()) return;

		int perEscort = Math.max(4, 16 / escorts.size());
		for (Skeleton escort : escorts) {
			emitTrails(level, king, escort, perEscort, KING_TRAIL_COLOR, random);
			emitTrails(level, escort, king, Math.max(2, perEscort / 2), ESCORT_TRAIL_COLOR, random);
		}
	}

	private static void emitTrails(ServerLevel level, Skeleton from, Skeleton to, int count, int color, RandomSource random) {
		AABB fromBox = from.getBoundingBox();
		AABB toBox = to.getBoundingBox();
		for (int i = 0; i < count; i++) {
			Vec3 start = randomPointIn(fromBox, random);
			Vec3 target = randomPointIn(toBox, random);
			TrailParticleOption particle = new TrailParticleOption(target, color, random.nextInt(25) + 10);
			level.sendParticles(particle, true, true, start.x, start.y, start.z, 1, 0, 0, 0, 0);
		}
	}

	private static Vec3 randomPointIn(AABB box, RandomSource random) {
		return new Vec3(
				box.minX + random.nextDouble() * box.getXsize(),
				box.minY + random.nextDouble() * box.getYsize(),
				box.minZ + random.nextDouble() * box.getZsize());
	}

	private static CavalryEncounter findEncounter(ServerLevel level, Skeleton rider) {
		var groups = LEVELS.get(level);
		if (groups == null) return null;
		UUID groupId = encounterId(rider);
		return groups.get(groupId == null ? rider.getUUID() : groupId);
	}

	private boolean hasLivingEscorts(UUID kingId) {
		Set<UUID> loadedIds = new HashSet<>();
		for (Skeleton rider : riders) {
			loadedIds.add(rider.getUUID());
			if (!Commander.isCommander(rider) && rider.isAlive()) {
				return true;
			}
		}
		for (UUID uuid : health.keySet()) {
			if (!uuid.equals(kingId) && !loadedIds.contains(uuid)) {
				return true;
			}
		}
		return false;
	}

	private List<Skeleton> livingLoadedEscorts() {
		List<Skeleton> result = new ArrayList<>();
		for (Skeleton rider : riders) {
			if (!Commander.isCommander(rider) && rider.isAlive()) {
				result.add(rider);
			}
		}
		return result;
	}

	private static UUID encounterId(Entity entity) {
		for (String tag : entity.entityTags()) {
			if (tag.startsWith(RIDER_TAG_PREFIX)) {
				try {
					return UUID.fromString(tag.substring(RIDER_TAG_PREFIX.length()));
				} catch (IllegalArgumentException ignored) {
					// Entity tags can be edited by operators.
				}
			}
		}
		return null;
	}

	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof Skeleton rider)) return;
			UUID groupId = encounterId(rider);
			if (groupId == null && !Commander.isCommander(rider)) return;
			UUID id = groupId == null ? rider.getUUID() : groupId;
			float total = groupId == null ? rider.getMaxHealth() : MAX_HEALTH;
			CavalryEncounter group = LEVELS.computeIfAbsent(level, key -> new HashMap<>())
					.computeIfAbsent(id, key -> new CavalryEncounter(key, total));
			group.riders.add(rider);
			if (rider.isAlive()) {
				group.health.put(rider.getUUID(), rider.getHealth());
				if (!Commander.isCommander(rider)) {
					group.wasProtected = true;
				}
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			var groups = LEVELS.get(level);
			if (!(entity instanceof Skeleton rider) || groups == null) return;
			UUID id = encounterId(rider);
			var group = groups.get(id == null ? rider.getUUID() : id);
			if (group == null) return;
			group.riders.remove(rider);
			if (!rider.isAlive() || rider.getRemovalReason() == Entity.RemovalReason.DISCARDED) {
				group.health.remove(rider.getUUID());
			}
			if (group.riders.isEmpty()) {
				group.bar.removeAllPlayers();
				groups.remove(id == null ? rider.getUUID() : id);
				if (groups.isEmpty()) LEVELS.remove(level);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			var groups = LEVELS.get(level);
			if (groups != null) groups.values().forEach(group -> group.updateBar(level));
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> LEVELS.clear());
	}

	private void updateBar(ServerLevel level) {
		Set<ServerPlayer> viewers = new HashSet<>();
		Skeleton livingKing = null;
		for (Skeleton rider : riders) {
			if (rider.isAlive()) {
				health.put(rider.getUUID(), rider.getHealth());
				viewers.addAll(PlayerLookup.tracking(rider));
				if (Commander.isCommander(rider)) {
					livingKing = rider;
				}
			} else {
				health.remove(rider.getUUID());
			}
		}
		if (livingKing != null) {
			boolean protectedNow = hasLivingEscorts(livingKing.getUUID());
			if (wasProtected && !protectedNow) {
				level.playSound(null, livingKing.getX(), livingKing.getY(), livingKing.getZ(),
						SoundEvents.SHIELD_BREAK.value(), livingKing.getSoundSource(), 1.2F, 0.9F);
				level.playSound(null, livingKing.getX(), livingKing.getY(), livingKing.getZ(),
						SoundEvents.BEACON_DEACTIVATE, livingKing.getSoundSource(), 1.0F, 1.1F);
				level.sendParticles(ParticleTypes.ENCHANT, livingKing.getX(), livingKing.getY() + 1.1, livingKing.getZ(),
						24, 0.45, 0.7, 0.45, 0.15);
			}
			wasProtected = protectedNow;
		}
		bar.setProgress(Math.min(1, (float) health.values().stream().mapToDouble(Float::doubleValue).sum() / maxHealth));
		for (ServerPlayer player : Set.copyOf(bar.getPlayers())) {
			if (!viewers.contains(player)) bar.removePlayer(player);
		}
		viewers.forEach(bar::addPlayer);
	}
}
