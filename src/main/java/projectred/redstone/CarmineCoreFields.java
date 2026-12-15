package projectred.redstone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import projectred.ModBlocks;
import projectred.ModEffects;
import projectred.ModItems;
import projectred.ProjectRed;
import projectred.block.CarmineCoreBlock;
import projectred.network.CoreStatePayload;
import projectred.network.CoreStrikePayload;

public class CarmineCoreFields {
	public static final double RADIUS = 100.0;
	public static final ResourceKey<DamageType> FIELD_SURGE = ResourceKey.create(Registries.DAMAGE_TYPE, ProjectRed.id("field_surge"));
	public static final ResourceKey<DamageType> BUGZAPPER = ResourceKey.create(Registries.DAMAGE_TYPE, ProjectRed.id("bugzapper"));

	private static final int SCAN_INTERVAL = 10;
	private static final float SURGE_DAMAGE = 12.0F;
	private static final double FLING_SPEED = 1.6;
	private static final double FLING_LIFT = 0.55;
	private static final int SURGE_COOLDOWN = 20;
	private static final int SICKNESS_DURATION = 100;
	private static final int SICKNESS_REFRESH = 60;
	private static final int STRIKE_INTERVAL = 50;
	private static final float STRIKE_DAMAGE = 16.0F;

	private static final AttachmentType<List<BlockPos>> ACTIVE = AttachmentRegistry.create(
		ProjectRed.id("active_carmine_cores"),
		builder -> builder.persistent(BlockPos.CODEC.listOf()).initializer(List::of)
	);

	private static final Map<UUID, Anchor> INSIDE = new HashMap<>();
	private static final Map<UUID, Long> LAST_SURGE = new HashMap<>();
	private static final Map<UUID, Long> NEXT_STRIKE = new HashMap<>();

	public static void init() {
	}

	public static void activate(ServerLevel level, BlockPos pos) {
		List<BlockPos> cores = cores(level);
		if (cores.contains(pos)) return;

		List<BlockPos> updated = new ArrayList<>(cores);
		updated.add(pos.immutable());
		level.setAttached(ACTIVE, List.copyOf(updated));
		announce(level, pos, true);
	}

	public static void deactivate(ServerLevel level, BlockPos pos) {
		remove(level, pos);
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % SCAN_INTERVAL == 0) {
			for (ServerLevel level : server.getAllLevels()) {
				for (BlockPos core : cores(level)) {
					if (isStale(level, core)) {
						remove(level, core);
					}
				}
			}
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			update(server, player);
		}
	}

	public static void syncTo(ServerPlayer player) {
		for (BlockPos core : cores(player.level())) {
			ServerPlayNetworking.send(player, new CoreStatePayload(core, true, false));
		}
	}

	public static void forget(ServerPlayer player) {
		INSIDE.remove(player.getUUID());
		LAST_SURGE.remove(player.getUUID());
		NEXT_STRIKE.remove(player.getUUID());
	}

	public static void clear() {
		INSIDE.clear();
		LAST_SURGE.clear();
		NEXT_STRIKE.clear();
	}

	public static boolean isProtected(Player player) {
		return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CARMINE_SURGE_PROTECTOR);
	}

	public static int sicknessAmplifier(double distance) {
		if (distance < 25.0) return 3;
		if (distance < 50.0) return 2;
		if (distance < 75.0) return 1;
		return 0;
	}

	private static void update(MinecraftServer server, ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			forget(player);
			applySickness(player, -1);
			return;
		}

		ServerLevel level = player.level();
		BlockPos nearest = null;
		double nearestSqr = RADIUS * RADIUS;
		for (BlockPos core : cores(level)) {
			double distanceSqr = player.distanceToSqr(Vec3.atCenterOf(core));
			if (distanceSqr <= nearestSqr) {
				nearest = core;
				nearestSqr = distanceSqr;
			}
		}

		boolean shielded = isProtected(player);
		Anchor previous = nearest != null
			? INSIDE.put(player.getUUID(), new Anchor(level.dimension(), nearest))
			: INSIDE.remove(player.getUUID());

		if (nearest == null && previous != null && !shielded && !player.getAbilities().invulnerable && isActive(server, previous)) {
			surge(level, player, previous);
		}

		if (nearest != null && !player.getAbilities().invulnerable && hasGlider(player)) {
			long now = level.getGameTime();
			Long next = NEXT_STRIKE.get(player.getUUID());
			if (next == null || now > next + STRIKE_INTERVAL) {
				NEXT_STRIKE.put(player.getUUID(), now + STRIKE_INTERVAL);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5F, 1.8F);
			} else if (now >= next) {
				NEXT_STRIKE.put(player.getUUID(), now + STRIKE_INTERVAL);
				strike(level, player, nearest);
			}
		}

		applySickness(player, nearest == null || shielded ? -1 : sicknessAmplifier(Math.sqrt(nearestSqr)));
	}

	private static void surge(ServerLevel level, ServerPlayer player, Anchor anchor) {
		long now = level.getGameTime();
		Long last = LAST_SURGE.get(player.getUUID());
		if (last == null || now - last >= SURGE_COOLDOWN) {
			LAST_SURGE.put(player.getUUID(), now);
			player.hurtServer(level, damageSource(level, FIELD_SURGE), SURGE_DAMAGE);
		}

		if (!player.isAlive() || !anchor.dimension().equals(level.dimension())) return;

		Vec3 center = Vec3.atCenterOf(anchor.core());
		Vec3 back = new Vec3(center.x - player.getX(), 0.0, center.z - player.getZ());
		back = back.lengthSqr() < 1.0E-4 ? Vec3.ZERO : back.normalize().scale(FLING_SPEED);
		player.setDeltaMovement(back.x, FLING_LIFT, back.z);
		player.hurtMarked = true;
	}

	private static void strike(ServerLevel level, ServerPlayer player, BlockPos core) {
		Vec3 from = Vec3.atCenterOf(core).add(0.0, 0.6, 0.0);
		Vec3 to = player.position().add(0.0, player.getBbHeight() * 0.5, 0.0);
		CoreStrikePayload payload = new CoreStrikePayload(from, to);
		for (ServerPlayer viewer : PlayerLookup.around(level, from.add(to).scale(0.5), RADIUS + 64.0)) {
			ServerPlayNetworking.send(viewer, payload);
		}

		level.playSound(null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 4.0F, 1.4F);
		level.playSound(null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 2.0F, 0.7F);
		player.hurtServer(level, damageSource(level, BUGZAPPER), STRIKE_DAMAGE);
	}

	private static boolean hasGlider(ServerPlayer player) {
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (LivingEntity.canGlideUsing(player.getItemBySlot(slot), slot)) return true;
		}
		return false;
	}

	private static DamageSource damageSource(ServerLevel level, ResourceKey<DamageType> type) {
		return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type));
	}

	private static void applySickness(ServerPlayer player, int amplifier) {
		MobEffectInstance current = player.getEffect(ModEffects.REDSTONE_RADIATION_SICKNESS);
		if (current != null && !isFieldSickness(current)) return;

		if (amplifier < 0) {
			if (current != null) {
				player.removeEffect(ModEffects.REDSTONE_RADIATION_SICKNESS);
			}
			return;
		}

		if (current != null && current.getAmplifier() == amplifier && current.getDuration() > SICKNESS_REFRESH) return;
		player.forceAddEffect(new MobEffectInstance(ModEffects.REDSTONE_RADIATION_SICKNESS, SICKNESS_DURATION, amplifier, true, false, true), null);
	}

	private static boolean isFieldSickness(MobEffectInstance effect) {
		return effect.isAmbient() && !effect.isVisible() && !effect.isInfiniteDuration() && effect.getDuration() <= SICKNESS_DURATION;
	}

	private static boolean isActive(MinecraftServer server, Anchor anchor) {
		ServerLevel level = server.getLevel(anchor.dimension());
		return level != null && cores(level).contains(anchor.core());
	}

	private static List<BlockPos> cores(ServerLevel level) {
		return level.getAttachedOrElse(ACTIVE, List.of());
	}

	private static void remove(ServerLevel level, BlockPos pos) {
		List<BlockPos> cores = cores(level);
		if (!cores.contains(pos)) return;

		level.setAttached(ACTIVE, cores.stream().filter(core -> !core.equals(pos)).toList());
		announce(level, pos, false);
	}

	private static void announce(ServerLevel level, BlockPos pos, boolean powered) {
		CoreStatePayload payload = new CoreStatePayload(pos, powered, true);
		for (ServerPlayer player : level.players()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static boolean isStale(ServerLevel level, BlockPos core) {
		if (!level.isLoaded(core)) return false;

		BlockState state = level.getBlockState(core);
		return !state.is(ModBlocks.CARMINE_CORE) || !state.getValue(CarmineCoreBlock.POWERED);
	}

	private record Anchor(ResourceKey<Level> dimension, BlockPos core) {
	}
}
