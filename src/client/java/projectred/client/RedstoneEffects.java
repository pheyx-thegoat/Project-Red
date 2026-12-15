package projectred.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.ModParticles;
import projectred.client.particle.FieldMoteParticle;
import projectred.client.particle.PulseTileParticle;
import projectred.item.PreciseChiselItem;
import projectred.redstone.CarmineCoreFields;
import projectred.redstone.RedstonePulse;

public class RedstoneEffects {
	private static final DustParticleOptions REDSTONE_DUST = new DustParticleOptions(0xFF1A12, 0.7F);
	private static final DustParticleOptions REDSTONE_TRAIL = new DustParticleOptions(0xD8100C, 1.1F);
	private static final DustParticleOptions CORE_DUST = new DustParticleOptions(0x7A0A1C, 1.4F);
	private static final ColorParticleOption PULSE_FLASH = ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFF2416);
	private static final ColorParticleOption CORE_FLASH = ColorParticleOption.create(ParticleTypes.FLASH, 0xFF9A0C2A);
	private static final double NEAR = 40.0;
	static final int GATHER_TICKS = 18;
	static final int SHELL_TICKS = 40;
	static final int COLLAPSE_TICKS = 25;

	private static final List<Emitter> EMITTERS = new ArrayList<>();
	private static final Map<BlockPos, Emitter> CORE_SEQUENCES = new HashMap<>();

	public static void chip(ClientLevel level, @Nullable Entity user, Vec3 hit, int progress) {
		RandomSource random = level.getRandom();
		Vec3 out = user != null ? user.getEyePosition().subtract(hit).normalize() : new Vec3(0.0, 1.0, 0.0);
		BlockState state = level.getBlockState(BlockPos.containing(hit.subtract(out.scale(0.05))));
		if (state.isAir()) {
			state = Blocks.REDSTONE_ORE.defaultBlockState();
		}

		boolean extracted = progress >= PreciseChiselItem.HITS_TO_EXTRACT;
		BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, state);
		int count = extracted ? 18 : 6;
		for (int i = 0; i < count; i++) {
			Vec3 velocity = out.scale(0.08 + random.nextDouble() * 0.12).add(spread(random, 0.08));
			level.addParticle(crumbs, hit.x, hit.y, hit.z, velocity.x, velocity.y + 0.05, velocity.z);
		}

		for (int i = 0; i < (extracted ? 14 : 4); i++) {
			Vec3 point = hit.add(spread(random, extracted ? 0.35 : 0.12));
			level.addParticle(REDSTONE_DUST, point.x, point.y, point.z, 0.0, 0.0, 0.0);
		}

		Vec3 tip = hit.add(out.scale(0.04));
		level.addParticle(ModParticles.REDSTONE_SPARK, tip.x, tip.y, tip.z, 0.0, 0.0, 0.0);

		if (extracted) {
			for (int i = 0; i < 8; i++) {
				Vec3 velocity = out.scale(0.15).add(spread(random, 0.2));
				level.addParticle(ModParticles.REDSTONE_SPARK, tip.x, tip.y, tip.z, velocity.x, velocity.y, velocity.z);
			}
		}
	}

	public static void pulse(ClientLevel level, @Nullable Entity user, Vec3 origin) {
		RandomSource random = level.getRandom();
		boolean ownView = CarmineEffects.isFirstPersonSelf(user);
		double burstHeight = ownView ? 0.2 : 1.0;
		level.addParticle(PULSE_FLASH, origin.x, origin.y + burstHeight, origin.z, 0.0, 0.0, 0.0);

		for (int i = 0; i < 20; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			level.addParticle(
				ModParticles.REDSTONE_SPARK, origin.x + Math.cos(angle) * 0.8, origin.y + burstHeight * random.nextDouble(),
				origin.z + Math.sin(angle) * 0.8, Math.cos(angle) * 0.5, random.nextDouble() * 0.2, Math.sin(angle) * 0.5
			);
		}

		if (!ownView) {
			for (int i = 0; i < 12; i++) {
				double angle = Math.PI * 2.0 * i / 12;
				level.addParticle(
					ModParticles.REDSTONE_STREAK, origin.x + Math.cos(angle) * 2.2, origin.y + 0.2, origin.z + Math.sin(angle) * 2.2,
					0.0, 0.25 + random.nextDouble() * 0.1, 0.0
				);
			}
		}

		for (int i = 0; i < PulseTileParticle.TILES; i++) {
			double angle = Math.PI * 2.0 * i / PulseTileParticle.TILES;
			level.addAlwaysVisibleParticle(
				ModParticles.PULSE_TILE, origin.x, origin.y + 0.06, origin.z,
				Math.cos(angle) * RedstonePulse.SPEED, 0.0, Math.sin(angle) * RedstonePulse.SPEED
			);
		}

		EMITTERS.add(new MatrixWave(origin));
	}

	public static void coreActivated(BlockPos core) {
		CORE_SEQUENCES.put(core, new CoreSurge(core));
	}

	public static void coreDeactivated(BlockPos core) {
		CORE_SEQUENCES.put(core, new CoreCollapse(core));
	}

	public static boolean isPlaying(BlockPos core) {
		return CORE_SEQUENCES.containsKey(core);
	}

	public static void field(ClientLevel level, BlockPos core, Vec3 camera) {
		RandomSource random = level.getRandom();
		Vec3 center = Vec3.atCenterOf(core);
		double distance = camera.distanceTo(center);
		double radius = CarmineCoreFields.RADIUS;

		if (Math.abs(distance - radius) < NEAR) {
			for (int i = 0; i < 6; i++) {
				Vec3 point = pointNearCamera(random, center, radius, camera, NEAR * 0.8);
				Vec3 drift = spread(random, 0.02);
				level.addParticle(ModParticles.FIELD_MOTE, point.x, point.y, point.z, drift.x, drift.y, drift.z);
			}
		}

		if (distance < radius) {
			double depth = 1.0 - distance / radius;
			int motes = 1 + (int)(depth * depth * 8.0);
			for (int i = 0; i < motes; i++) {
				Vec3 point = camera.add(spread(random, 10.0 - 5.0 * depth));
				Vec3 pull = center.subtract(point).normalize().scale(0.02 + 0.12 * depth).add(spread(random, 0.02));
				level.addParticle(ModParticles.FIELD_MOTE, point.x, point.y, point.z, pull.x, pull.y, pull.z);
			}
			if (random.nextDouble() < depth * depth) {
				Vec3 point = camera.add(spread(random, 4.0));
				level.addParticle(REDSTONE_DUST, point.x, point.y, point.z, 0.0, 0.0, 0.0);
			}
		}

		if (distance < 32.0) {
			double angle = level.getGameTime() * 0.15 + random.nextDouble() * 0.4;
			for (int arm = 0; arm < 2; arm++) {
				double a = angle + arm * Math.PI;
				double x = center.x + Math.cos(a) * 1.1;
				double z = center.z + Math.sin(a) * 1.1;
				level.addParticle(ModParticles.FIELD_MOTE, x, center.y + Math.sin(a * 2.0) * 0.3, z, -Math.sin(a) * 0.06, 0.0, Math.cos(a) * 0.06);
			}
			if (random.nextInt(4) == 0) {
				Vec3 point = center.add(spread(random, 0.9));
				level.addParticle(CORE_DUST, point.x, point.y, point.z, 0.0, 0.01, 0.0);
			}
		}
	}

	public static void tick(ClientLevel level) {
		EMITTERS.removeIf(emitter -> !emitter.tick(level));
		CORE_SEQUENCES.values().removeIf(emitter -> !emitter.tick(level));
	}

	public static void clear() {
		EMITTERS.clear();
		CORE_SEQUENCES.clear();
	}

	private static void playAt(ClientLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playLocalSound(pos.x, pos.y, pos.z, sound, SoundSource.BLOCKS, volume, pitch, false);
	}

	private static Vec3 spread(RandomSource random, double scale) {
		return new Vec3(random.nextGaussian() * scale, random.nextGaussian() * scale, random.nextGaussian() * scale);
	}

	private static Vec3 pointNearCamera(RandomSource random, Vec3 center, double radius, Vec3 camera, double reach) {
		Vec3 axis = camera.subtract(center);
		axis = axis.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 1.0, 0.0) : axis.normalize();
		double chord = reach / (2.0 * radius);
		double cosMax = chord >= 1.0 ? -1.0 : 1.0 - 2.0 * chord * chord;

		double cos = 1.0 - random.nextDouble() * (1.0 - cosMax);
		double sin = Math.sqrt(Math.max(0.0, 1.0 - cos * cos));
		double phi = random.nextDouble() * Math.PI * 2.0;
		Vec3 u = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
		Vec3 v = axis.cross(u);
		Vec3 direction = axis.scale(cos).add(u.scale(sin * Math.cos(phi))).add(v.scale(sin * Math.sin(phi)));
		return center.add(direction.scale(radius));
	}

	private static void shell(ClientLevel level, Vec3 center, double radius, double speed, int count) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
		RandomSource random = level.getRandom();
		for (int i = 0; i < count; i++) {
			Vec3 point = pointNearCamera(random, center, radius, camera, NEAR);
			Vec3 velocity = point.subtract(center).normalize().scale(speed);
			level.addAlwaysVisibleParticle(ModParticles.FIELD_MOTE, point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
		}
	}

	private static void burst(ClientLevel level, Vec3 center, ColorParticleOption flash, int motes, double speed) {
		RandomSource random = level.getRandom();
		level.addParticle(flash, center.x, center.y, center.z, 0.0, 0.0, 0.0);
		level.addParticle(ModParticles.SHOCKWAVE, center.x, center.y - 0.45, center.z, 5.0, 0.0, 0.0);
		for (int i = 0; i < motes; i++) {
			Vec3 velocity = spread(random, 1.0).normalize().scale(speed * (0.6 + random.nextDouble() * 0.6));
			level.addParticle(ModParticles.FIELD_MOTE, center.x, center.y, center.z, velocity.x, velocity.y, velocity.z);
		}
		for (int i = 0; i < 12; i++) {
			Vec3 point = center.add(spread(random, 1.2));
			level.addParticle(CORE_DUST, point.x, point.y, point.z, 0.0, 0.02, 0.0);
		}
	}

	private static class MatrixWave implements Emitter {
		private final Vec3 origin;
		private final int lifetime = (int)Math.ceil(RedstonePulse.RADIUS / RedstonePulse.SPEED);
		private boolean passedCamera;
		private int age;

		MatrixWave(Vec3 origin) {
			this.origin = origin;
		}

		@Override
		public boolean tick(ClientLevel level) {
			age++;
			double radius = age * RedstonePulse.SPEED;
			Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
			RandomSource random = level.getRandom();

			for (int i = 0; i < PulseTileParticle.TILES; i++) {
				double angle = Math.PI * 2.0 * (i + random.nextDouble()) / PulseTileParticle.TILES;
				double x = origin.x + Math.cos(angle) * radius;
				double z = origin.z + Math.sin(angle) * radius;
				if (Mth.lengthSquared(x - camera.x, z - camera.z) > NEAR * NEAR) continue;

				double y = surface(level, x, origin.y, z);
				float roll = random.nextFloat();
				if (roll < 0.06F) {
					level.addParticle(ModParticles.REDSTONE_STREAK, x, y, z, 0.0, 0.2 + random.nextDouble() * 0.15, 0.0);
				} else if (roll < 0.14F) {
					level.addParticle(ModParticles.REDSTONE_SPARK, x, y + 0.2, z, 0.0, 0.08, 0.0);
				} else if (roll < 0.34F) {
					level.addParticle(REDSTONE_TRAIL, x, y + 0.1, z, 0.0, 0.0, 0.0);
				}
			}

			double cameraDistance = Math.sqrt(Mth.lengthSquared(camera.x - origin.x, camera.z - origin.z));
			if (!passedCamera && radius >= cameraDistance) {
				passedCamera = true;
				if (age > 2) {
					playAt(level, camera, SoundEvents.BEACON_POWER_SELECT, 0.5F, 1.8F);
				}
			}

			if (age < lifetime) return true;

			for (int i = 0; i < PulseTileParticle.TILES; i++) {
				double angle = Math.PI * 2.0 * i / PulseTileParticle.TILES;
				double x = origin.x + Math.cos(angle) * RedstonePulse.RADIUS;
				double z = origin.z + Math.sin(angle) * RedstonePulse.RADIUS;
				if (Mth.lengthSquared(x - camera.x, z - camera.z) > NEAR * NEAR) continue;

				double y = surface(level, x, origin.y, z);
				level.addParticle(ModParticles.REDSTONE_SPARK, x, y + 0.3, z, 0.0, 0.1, 0.0);
				level.addParticle(ModParticles.REDSTONE_STREAK, x, y, z, 0.0, 0.3, 0.0);
			}
			return false;
		}

		private static double surface(ClientLevel level, double x, double guess, double z) {
			BlockPos.MutableBlockPos pos = BlockPos.containing(x, guess, z).mutable();
			for (int i = 0; i < 6 && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); i++) {
				pos.move(0, 1, 0);
			}
			for (int i = 0; i < 6 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) {
				pos.move(0, -1, 0);
			}
			return pos.getY() + 0.05;
		}
	}

	private static class CoreSurge implements Emitter {
		private final Vec3 center;
		private int age;

		CoreSurge(BlockPos core) {
			this.center = Vec3.atCenterOf(core);
		}

		@Override
		public boolean tick(ClientLevel level) {
			RandomSource random = level.getRandom();
			if (age == 0) {
				playAt(level, center, SoundEvents.BEACON_ACTIVATE, 1.5F, 0.6F);
				playAt(level, center, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 0.7F);
			}

			if (age < GATHER_TICKS - 4) {
				for (int i = 0; i < 5; i++) {
					Vec3 start = center.add(spread(random, 1.0).normalize().scale(2.5 + random.nextDouble() * 1.5));
					Vec3 velocity = center.subtract(start).scale(1.0 / FieldMoteParticle.LIFETIME);
					level.addParticle(ModParticles.FIELD_MOTE, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
				}
			}

			if (age == GATHER_TICKS) {
				burst(level, center, CORE_FLASH, 40, 0.8);
				playAt(level, center, SoundEvents.CONDUIT_ACTIVATE, 2.0F, 0.6F);
				playAt(level, center, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 0.6F);
			}

			if (age > GATHER_TICKS) {
				float progress = (float)(age - GATHER_TICKS) / SHELL_TICKS;
				float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
				double radius = 2.0 + (CarmineCoreFields.RADIUS - 2.0) * eased;
				double speed = (CarmineCoreFields.RADIUS - 2.0) * 2.0 * (1.0F - progress) / SHELL_TICKS;
				shell(level, center, radius, speed, 24);

				Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
				if (progress < 0.6F && camera.distanceTo(center) < radius) {
					for (int i = 0; i < 3; i++) {
						Vec3 point = camera.add(random.nextGaussian() * 12.0, random.nextGaussian() * 3.0, random.nextGaussian() * 12.0);
						level.addParticle(CORE_DUST, point.x, point.y, point.z, 0.0, -0.01, 0.0);
					}
				}
			}

			return ++age <= GATHER_TICKS + SHELL_TICKS;
		}
	}

	private static class CoreCollapse implements Emitter {
		private final Vec3 center;
		private int age;

		CoreCollapse(BlockPos core) {
			this.center = Vec3.atCenterOf(core);
		}

		@Override
		public boolean tick(ClientLevel level) {
			RandomSource random = level.getRandom();
			if (age == 0) {
				playAt(level, center, SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.6F);
			}

			if (age < COLLAPSE_TICKS) {
				float progress = (float)age / COLLAPSE_TICKS;
				double radius = CarmineCoreFields.RADIUS * (1.0F - progress * progress);
				double speed = -CarmineCoreFields.RADIUS * 2.0 * progress / COLLAPSE_TICKS;
				shell(level, center, radius, speed, 20);

				if (age >= COLLAPSE_TICKS - FieldMoteParticle.LIFETIME) {
					for (int i = 0; i < 4; i++) {
						Vec3 start = center.add(spread(random, 1.0).normalize().scale(3.0 + random.nextDouble() * 2.0));
						Vec3 velocity = center.subtract(start).scale(1.0 / FieldMoteParticle.LIFETIME);
						level.addParticle(ModParticles.FIELD_MOTE, start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
					}
				}
			}

			if (age == COLLAPSE_TICKS) {
				burst(level, center, CORE_FLASH, 24, 0.5);
				for (int i = 0; i < 6; i++) {
					Vec3 point = center.add(spread(random, 0.5));
					level.addParticle(ParticleTypes.LARGE_SMOKE, point.x, point.y + 0.4, point.z, 0.0, 0.05, 0.0);
				}
				playAt(level, center, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.2F, 0.8F);
				playAt(level, center, SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.6F);
			}

			return ++age <= COLLAPSE_TICKS;
		}
	}
}
