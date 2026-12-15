package projectred.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.ModComponents;
import projectred.ModEnchantments;
import projectred.ModParticles;
import projectred.item.CarmineLongswordItem;

public class CarmineEffects {
	private static final DustParticleOptions DUST_SMALL = new DustParticleOptions(0xB01218, 0.7F);
	private static final DustParticleOptions DUST_LARGE = new DustParticleOptions(0x6E0A0F, 2.4F);
	private static final ColorParticleOption FLASH = ColorParticleOption.create(ParticleTypes.FLASH, 0xFFE8332A);
	private static final double HELD_EFFECT_RANGE = 32.0;
	private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

	private static final List<Emitter> EMITTERS = new ArrayList<>();

	public static void chargeGain(ClientLevel level, @Nullable Entity entity, int charge) {
		if (entity == null) return;

		RandomSource random = level.getRandom();
		boolean ownView = isFirstPersonSelf(entity);
		double x = entity.getX();
		double y = entity.getY() + (ownView ? 0.4 : entity.getBbHeight() * 0.55);
		double z = entity.getZ();

		int count = 6 + charge * 4;
		double radius = (ownView ? 1.6 : 1.1) + charge * 0.2;
		for (int i = 0; i < count; i++) {
			double angle = Math.PI * 2.0 * i / count + random.nextDouble() * 0.3;
			double dx = Math.cos(angle) * radius;
			double dy = (random.nextDouble() - 0.5) * 0.8;
			double dz = Math.sin(angle) * radius;
			level.addParticle(ModParticles.CARMINE_SPARK, x + dx, y + dy, z + dz, -dx * 0.13, -dy * 0.13 + 0.02, -dz * 0.13);
		}

		for (int i = 0; i < 2 + charge; i++) {
			level.addParticle(ParticleTypes.CRIT, x, y, z, random.nextGaussian() * 0.3, random.nextGaussian() * 0.3, random.nextGaussian() * 0.3);
		}

		if (charge >= CarmineLongswordItem.MAX_CHARGE) {
			level.addParticle(ModParticles.SHOCKWAVE, x, entity.getY() + 0.05, z, 1.4, 0.0, 0.0);
			for (int i = 0; i < 8; i++) {
				level.addParticle(ParticleTypes.ENCHANTED_HIT, x, y, z, random.nextGaussian() * 0.4, random.nextDouble() * 0.4, random.nextGaussian() * 0.4);
			}
		}
	}

	public static void dash(ClientLevel level, @Nullable Entity entity) {
		if (entity == null) return;

		RandomSource random = level.getRandom();
		Vec3 look = entity.getLookAngle();
		double x = entity.getX();
		double y = entity.getY();
		double z = entity.getZ();

		if (entity.onGround()) {
			level.addParticle(ModParticles.SHOCKWAVE, x, y + 0.05, z, 1.2, 0.0, 0.0);
			for (int i = 0; i < 3; i++) {
				level.addParticle(ParticleTypes.POOF, x, y + 0.1, z, random.nextGaussian() * 0.05, 0.02, random.nextGaussian() * 0.05);
			}
		}

		double sprayHeight = isFirstPersonSelf(entity) ? 0.3 : 1.0;
		for (int i = 0; i < 8; i++) {
			level.addParticle(
				ModParticles.CARMINE_SPARK, x, y + sprayHeight, z,
				-look.x * 0.35 + random.nextGaussian() * 0.12,
				-look.y * 0.35 + random.nextGaussian() * 0.12,
				-look.z * 0.35 + random.nextGaussian() * 0.12
			);
		}

		level.addParticle(ParticleTypes.SWEEP_ATTACK, x + look.x, y + 1.1 + look.y, z + look.z, 0.0, 0.0, 0.0);
		EMITTERS.add(new DashTrail(entity));
	}

	public static void detonation(ClientLevel level, Vec3 center) {
		RandomSource random = level.getRandom();
		double ground = center.y - 0.6;

		level.addParticle(FLASH, center.x, center.y, center.z, 0.0, 0.0, 0.0);
		level.addParticle(ModParticles.SHOCKWAVE, center.x, ground + 0.05, center.z, 8.5, 0.0, 0.0);
		level.addParticle(ModParticles.SHOCKWAVE, center.x, ground + 0.1, center.z, 5.0, 0.0, 0.0);

		int sparks = 64;
		for (int i = 0; i < sparks; i++) {
			double dy = 1.0 - 2.0 * (i + 0.5) / sparks;
			double ring = Math.sqrt(1.0 - dy * dy);
			double angle = i * GOLDEN_ANGLE;
			double speed = 0.9 + random.nextDouble() * 0.5;
			level.addParticle(
				ModParticles.CARMINE_SPARK, center.x, center.y, center.z,
				Math.cos(angle) * ring * speed, dy * speed, Math.sin(angle) * ring * speed
			);
		}

		for (int i = 0; i < 24; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double out = 0.3 + random.nextDouble() * 0.4;
			level.addParticle(
				ModParticles.CARMINE_SHARD, center.x, center.y, center.z,
				Math.cos(angle) * out, 0.4 + random.nextDouble() * 0.5, Math.sin(angle) * out
			);
		}

		for (int i = 0; i < 30; i++) {
			Vec3 offset = randomInSphere(random, 4.0);
			level.addParticle(DUST_LARGE, center.x + offset.x, center.y + offset.y, center.z + offset.z, 0.0, 0.05, 0.0);
		}

		for (int i = 0; i < 16; i++) {
			Vec3 offset = randomInSphere(random, 5.0);
			level.addParticle(
				ParticleTypes.LARGE_SMOKE, center.x + offset.x, ground + 0.5 + Math.abs(offset.y), center.z + offset.z,
				0.0, 0.02 + random.nextDouble() * 0.04, 0.0
			);
		}
	}

	public static void smash(ClientLevel level, Vec3 impact, double radius, int holdUntil) {
		RandomSource random = level.getRandom();
		double surface = Math.floor(impact.y) + 0.05;
		BlockState ground = level.getBlockState(BlockPos.containing(impact.x, surface - 0.5, impact.z));

		level.addParticle(ModParticles.SHOCKWAVE, impact.x, surface, impact.z, radius, 0.0, holdUntil);
		level.addParticle(ParticleTypes.EXPLOSION, impact.x, surface + 0.3, impact.z, 0.0, 0.0, 0.0);

		if (ground.getRenderShape() != RenderShape.INVISIBLE) {
			BlockParticleOption pillar = new BlockParticleOption(ParticleTypes.DUST_PILLAR, ground);
			for (int i = 0; i < (int)(radius * 6.0); i++) {
				double angle = random.nextDouble() * Math.PI * 2.0;
				double distance = 0.6 + random.nextDouble() * (radius - 0.6);
				level.addParticle(
					pillar, impact.x + Math.cos(angle) * distance, surface + 0.1, impact.z + Math.sin(angle) * distance,
					0.0, 0.3 + random.nextDouble() * 0.3, 0.0
				);
			}
		}

		for (int i = 0; i < 18; i++) {
			double angle = Math.PI * 2.0 * i / 18 + random.nextDouble() * 0.2;
			double speed = (0.35 + random.nextDouble() * 0.25) * radius / 4.5;
			level.addParticle(
				ModParticles.CARMINE_SPARK, impact.x, surface + 0.2, impact.z,
				Math.cos(angle) * speed, 0.05 + random.nextDouble() * 0.1, Math.sin(angle) * speed
			);
		}

		for (int i = 0; i < 14; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double out = 0.15 + random.nextDouble() * 0.2;
			level.addParticle(
				ModParticles.CARMINE_SHARD, impact.x, surface + 0.3, impact.z,
				Math.cos(angle) * out, 0.35 + random.nextDouble() * 0.35, Math.sin(angle) * out
			);
		}

		for (int i = 0; i < 8; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			level.addParticle(
				ParticleTypes.CLOUD, impact.x + Math.cos(angle) * (radius - 0.5), surface + 0.2, impact.z + Math.sin(angle) * (radius - 0.5),
				0.0, 0.02, 0.0
			);
		}
	}

	public static void whiplash(ClientLevel level, Vec3 impact, double radius) {
		RandomSource random = level.getRandom();
		double surface = Math.floor(impact.y) + 0.05;
		level.addParticle(ModParticles.SHOCKWAVE, impact.x, surface + 0.05, impact.z, radius, 1.0, 0.0);

		for (int i = 0; i < 36; i++) {
			double angle = Math.PI * 2.0 * i / 36 + random.nextDouble() * 0.15;
			double distance = radius * (0.85 + random.nextDouble() * 0.15);
			double speed = distance / 9.0;
			level.addParticle(
				ModParticles.CARMINE_SPARK, impact.x + Math.cos(angle) * distance, surface + 0.3, impact.z + Math.sin(angle) * distance,
				-Math.cos(angle) * speed, 0.02, -Math.sin(angle) * speed
			);
		}

		for (int i = 0; i < 12; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = radius * (0.5 + random.nextDouble() * 0.5);
			level.addParticle(
				ParticleTypes.CLOUD, impact.x + Math.cos(angle) * distance, surface + 0.2, impact.z + Math.sin(angle) * distance,
				-Math.cos(angle) * 0.4, 0.0, -Math.sin(angle) * 0.4
			);
		}
	}

	public static void reap(ClientLevel level, @Nullable Entity attacker, Vec3 hit) {
		if (attacker == null) return;

		RandomSource random = level.getRandom();
		Vec3 toAttacker = attacker.position().add(0.0, attacker.getBbHeight() * 0.6, 0.0).subtract(hit);
		double distance = toAttacker.length();
		if (distance < 0.01) return;

		Vec3 back = toAttacker.scale(1.0 / distance);
		Vec3 across = new Vec3(-back.z, 0.0, back.x);
		across = across.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : across.normalize();

		for (int i = 0; i <= 12; i++) {
			double t = Math.PI * i / 12;
			Vec3 point = hit.add(across.scale(Math.cos(t) * 0.9)).subtract(back.scale(Math.sin(t) * 0.5)).add(0.0, Math.sin(t) * 0.2, 0.0);
			level.addParticle(ModParticles.CARMINE_SPARK, point.x, point.y, point.z, back.x * 0.04, 0.02, back.z * 0.04);
		}

		double pull = Math.min(distance, 6.0) * 0.13;
		for (int i = 0; i < 8; i++) {
			double speed = pull * (0.6 + random.nextDouble() * 0.6);
			level.addParticle(
				ModParticles.CARMINE_SPARK,
				hit.x + random.nextGaussian() * 0.15, hit.y + random.nextGaussian() * 0.15, hit.z + random.nextGaussian() * 0.15,
				back.x * speed, back.y * speed + 0.03, back.z * speed
			);
		}
	}

	public static void prey(ClientLevel level, @Nullable Entity caster, Vec3 target) {
		if (caster == null) {
			markTarget(level, target);
			return;
		}

		RandomSource random = level.getRandom();
		level.addParticle(ModParticles.SHOCKWAVE, caster.getX(), caster.getY() + 0.05, caster.getZ(), 1.8, 0.0, 0.0);

		for (int i = 0; i < 16; i++) {
			double angle = i * 0.8;
			double height = i / 16.0 * 2.0;
			level.addParticle(
				ModParticles.CARMINE_SPARK,
				caster.getX() + Math.cos(angle) * 0.6, caster.getY() + height, caster.getZ() + Math.sin(angle) * 0.6,
				-Math.sin(angle) * 0.05, 0.12 + random.nextDouble() * 0.05, Math.cos(angle) * 0.05
			);
		}

		EMITTERS.add(new PreySeeker(caster.getEyePosition(), target));
	}

	public static void tick(ClientLevel level) {
		EMITTERS.removeIf(emitter -> !emitter.tick(level));

		Entity camera = Minecraft.getInstance().getCameraEntity();
		if (camera == null) return;

		for (Player player : level.players()) {
			if (player.isSpectator() || player.isInvisible()) continue;
			if (player.distanceToSqr(camera) > HELD_EFFECT_RANGE * HELD_EFFECT_RANGE) continue;

			heldEffects(level, player);
		}
	}

	public static void clear() {
		EMITTERS.clear();
	}

	private static void heldEffects(ClientLevel level, Player player) {
		RandomSource random = level.getRandom();

		ItemStack sword = player.getMainHandItem();
		if (!(sword.getItem() instanceof CarmineLongswordItem)) return;

		int charge = sword.getOrDefault(ModComponents.CHARGE, 0);
		if (charge > 0 && random.nextFloat() < charge * 0.08F && !isFirstPersonSelf(player)) {
			Vec3 hand = weaponHand(player);
			level.addParticle(
				ModParticles.CARMINE_SPARK,
				hand.x + random.nextGaussian() * 0.1, hand.y + random.nextDouble() * 0.6, hand.z + random.nextGaussian() * 0.1,
				0.0, 0.04, 0.0
			);
		}

		if (charge >= CarmineLongswordItem.MAX_CHARGE
			&& player.tickCount % 30 == 0
			&& ModEnchantments.has(sword, ModEnchantments.DETONATION)) {
			level.addParticle(ModParticles.SHOCKWAVE, player.getX(), player.getY() + 0.05, player.getZ(), 0.9, 0.0, 0.0);
		}
	}

	private static void markTarget(ClientLevel level, Vec3 target) {
		RandomSource random = level.getRandom();
		level.addParticle(ModParticles.PREY_MARK, target.x, target.y + 2.4, target.z, 0.0, 0.0, 0.0);
		level.addParticle(ModParticles.SHOCKWAVE, target.x, target.y + 0.05, target.z, 1.6, 0.0, 0.0);
		for (int i = 0; i < 12; i++) {
			level.addParticle(
				ModParticles.CARMINE_SPARK, target.x, target.y + 1.1, target.z,
				random.nextGaussian() * 0.2, random.nextDouble() * 0.25, random.nextGaussian() * 0.2
			);
		}
	}

	static boolean isFirstPersonSelf(@Nullable Entity entity) {
		Minecraft minecraft = Minecraft.getInstance();
		return entity != null && entity == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
	}

	private static Vec3 weaponHand(Player player) {
		float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
		double side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0;
		double rightX = -Mth.cos(yaw) * side;
		double rightZ = -Mth.sin(yaw) * side;
		double forwardX = -Mth.sin(yaw);
		double forwardZ = Mth.cos(yaw);
		return new Vec3(
			player.getX() + rightX * 0.4 + forwardX * 0.3,
			player.getY() + 0.9,
			player.getZ() + rightZ * 0.4 + forwardZ * 0.3
		);
	}

	private static Vec3 randomInSphere(RandomSource random, double radius) {
		Vec3 point;
		do {
			point = new Vec3(random.nextDouble() * 2.0 - 1.0, random.nextDouble() * 2.0 - 1.0, random.nextDouble() * 2.0 - 1.0);
		} while (point.lengthSqr() > 1.0);
		return point.scale(radius);
	}

	private static class DashTrail implements Emitter {
		private final Entity entity;
		private int ticksLeft = 7;

		DashTrail(Entity entity) {
			this.entity = entity;
		}

		@Override
		public boolean tick(ClientLevel level) {
			if (entity.isRemoved() || ticksLeft-- <= 0) return false;

			RandomSource random = level.getRandom();
			boolean ownView = isFirstPersonSelf(entity);
			double height = ownView ? 0.5 : 1.2;
			for (int i = 0; i < 2; i++) {
				level.addParticle(
					ModParticles.CARMINE_SPARK,
					entity.getX() + random.nextGaussian() * 0.2, entity.getY() + 0.1 + random.nextDouble() * height, entity.getZ() + random.nextGaussian() * 0.2,
					0.0, 0.0, 0.0
				);
			}
			level.addParticle(DUST_SMALL, entity.getX(), entity.getY() + (ownView ? 0.3 : 0.9), entity.getZ(), 0.0, 0.0, 0.0);
			return true;
		}
	}

	private static class PreySeeker implements Emitter {
		private static final double SPACING = 0.5;
		private final Vec3 from;
		private final Vec3 target;
		private final Vec3 direction;
		private final double length;
		private final double speed;
		private double travelled;

		PreySeeker(Vec3 from, Vec3 target) {
			Vec3 path = target.add(0.0, 1.0, 0.0).subtract(from);
			this.from = from;
			this.target = target;
			this.length = path.length();
			this.direction = length > 0.0 ? path.scale(1.0 / length) : Vec3.ZERO;
			this.speed = Math.max(1.5, length / 10.0);
		}

		@Override
		public boolean tick(ClientLevel level) {
			double next = Math.min(length, travelled + speed);
			for (double d = travelled; d < next; d += SPACING) {
				Vec3 point = from.add(direction.scale(d));
				level.addParticle(ModParticles.CARMINE_SPARK, point.x, point.y, point.z, 0.0, 0.01, 0.0);
			}

			travelled = next;
			if (travelled < length) return true;

			markTarget(level, target);
			return false;
		}
	}
}
