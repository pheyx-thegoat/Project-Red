package projectred.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import projectred.ModEnchantments;
import projectred.util.CarmineFx;
import projectred.util.ScreenShake;

public class CarmineBulkheadAxeItem extends AxeItem {
	public static final double SMASH_RADIUS = 4.5;
	public static final double WHIPLASH_RADIUS = 7.5;
	public static final double PULL_RADIUS = 10.0;
	public static final double SHAKE_RANGE = 50.0;
	private static final int COOLDOWN_TICKS = 100;
	private static final int LAUNCH_GRACE_TICKS = 100;
	public static final int RETURN_DELAY = 30;

	private static final List<Whiplash> RETURNS = new ArrayList<>();
	private static final List<Launch> LAUNCHES = new ArrayList<>();

	public CarmineBulkheadAxeItem(
		ToolMaterial material,
		float attackDamageBaseline,
		float attackSpeedBaseline,
		Item.Properties properties
	) {
		super(material, attackDamageBaseline, attackSpeedBaseline, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.onGround()) return InteractionResult.PASS;

		player.getCooldowns().addCooldown(context.getItemInHand(), COOLDOWN_TICKS);
		if (context.getLevel().isClientSide()) {
			ScreenShake.smash();
			return InteractionResult.CONSUME;
		}

		if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.PASS;

		smash(level, player, context.getHand(), context.getItemInHand(), context.getClickedPos().above());
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.onGround()) return InteractionResult.PASS;

		ItemStack stack = player.getItemInHand(hand);
		player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
		if (level.isClientSide()) {
			ScreenShake.smash();
			return InteractionResult.CONSUME;
		}

		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

		smash(serverLevel, player, hand, stack, player.blockPosition());
		return InteractionResult.SUCCESS;
	}

	public static void tick(MinecraftServer server) {
		RETURNS.removeIf(Whiplash::tick);
		LAUNCHES.removeIf(Launch::tick);
	}

	public static void clear() {
		RETURNS.clear();
		LAUNCHES.clear();
	}

	private void smash(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockPos impact) {
		double x = impact.getX() + 0.5;
		double y = impact.getY() + 0.15;
		double z = impact.getZ() + 0.5;
		Vec3 center = new Vec3(x, y, z);
		boolean whiplash = ModEnchantments.has(stack, ModEnchantments.WHIPLASH);
		double radius = whiplash ? WHIPLASH_RADIUS : SMASH_RADIUS;

		level.playSound(null, x, y, z, SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 1.6F, 0.9F);
		CarmineFx.smash(player, hand, center, whiplash);

		player.setDeltaMovement(player.getDeltaMovement().x, 1.8, player.getDeltaMovement().z);
		player.hurtMarked = true;
		player.resetFallDistance();
		if (player instanceof ServerPlayer serverPlayer) {
			LAUNCHES.removeIf(launch -> launch.player() == serverPlayer);
			LAUNCHES.add(new Launch(serverPlayer, level.getGameTime()));
		}

		AABB area = new AABB(x - radius, y - 1.0, z - radius, x + radius, y + 2.5, z + radius);
		for (Entity entity : level.getEntities(player, area, e -> e instanceof LivingEntity)) {
			if (!(entity instanceof LivingEntity target) || !target.isAlive()) continue;

			target.hurtServer(level, level.damageSources().playerAttack(player), 8.0F);

			Vec3 push = target.position().subtract(x, target.getY(), z);
			if (push.lengthSqr() < 0.01) {
				push = Vec3.ZERO;
			} else {
				push = push.normalize().scale(0.55);
			}

			target.setDeltaMovement(push.x, 1.15, push.z);
			target.hurtMarked = true;
		}

		if (whiplash) {
			level.playSound(null, x, y, z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 1.4F, 1.25F);
			RETURNS.add(new Whiplash(level, player, hand, center, level.getGameTime() + RETURN_DELAY));
		}
	}

	private record Launch(ServerPlayer player, long start) {
		boolean tick() {
			long airborne = player.level().getGameTime() - start;
			if (player.isRemoved() || airborne > LAUNCH_GRACE_TICKS) return true;
			if (airborne > 2 && (player.onGround() || player.isInWater())) return true;

			player.resetFallDistance();
			return false;
		}
	}

	private record Whiplash(ServerLevel level, Player user, InteractionHand hand, Vec3 center, long at) {
		boolean tick() {
			if (level.getGameTime() < at) return false;
			if (user.isRemoved() || user.level() != level) return true;

			level.playSound(null, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.75F);
			level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 0.55F);
			level.playSound(null, center.x, center.y, center.z, SoundEvents.MACE_SMASH_AIR, SoundSource.PLAYERS, 2.0F, 0.5F);
			CarmineFx.whiplash(user, hand, center);

			AABB area = new AABB(center.x - PULL_RADIUS, center.y - 4.0, center.z - PULL_RADIUS, center.x + PULL_RADIUS, center.y + 4.0, center.z + PULL_RADIUS);
			for (Entity entity : level.getEntities(user, area, e -> e instanceof LivingEntity)) {
				if (!(entity instanceof LivingEntity target) || !target.isAlive() || target instanceof Player player && player.isSpectator()) continue;

				Vec3 toCenter = new Vec3(center.x - target.getX(), 0.0, center.z - target.getZ());
				double distance = toCenter.length();
				if (distance > PULL_RADIUS || distance < 0.5) continue;

				Vec3 pull = toCenter.scale(Math.min(0.18, 2.2 / distance));
				target.setDeltaMovement(pull.x, 0.3, pull.z);
				target.hurtMarked = true;
			}
			return true;
		}
	}
}
