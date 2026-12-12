package projectred.redstone;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import projectred.ModBlocks;
import projectred.ProjectRed;
import projectred.block.CarmineCoreBlock;
import projectred.network.CoreStatePayload;

public class CarmineCoreFields {
	public static final double RADIUS = 100.0;
	private static final int SCAN_INTERVAL = 10;

	private static final AttachmentType<List<BlockPos>> ACTIVE = AttachmentRegistry.create(
		ProjectRed.id("active_carmine_cores"),
		builder -> builder.persistent(BlockPos.CODEC.listOf()).initializer(List::of)
	);

	public static void init() {
	}

	public static void activate(ServerLevel level, BlockPos pos) {
		List<BlockPos> cores = cores(level);
		if (cores.contains(pos)) return;

		List<BlockPos> updated = new ArrayList<>(cores);
		updated.add(pos.immutable());
		level.setAttached(ACTIVE, List.copyOf(updated));
		announce(level, pos, true);
		scan(level.getServer());
	}

	public static void deactivate(ServerLevel level, BlockPos pos) {
		if (remove(level, pos)) {
			scan(level.getServer());
		}
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % SCAN_INTERVAL == 0) {
			scan(server);
		}
	}

	public static void syncTo(ServerPlayer player) {
		for (BlockPos core : cores(player.level())) {
			ServerPlayNetworking.send(player, new CoreStatePayload(core, true, false));
		}
	}

	private static List<BlockPos> cores(ServerLevel level) {
		return level.getAttachedOrElse(ACTIVE, List.of());
	}

	private static boolean remove(ServerLevel level, BlockPos pos) {
		List<BlockPos> cores = cores(level);
		if (!cores.contains(pos)) return false;

		level.setAttached(ACTIVE, cores.stream().filter(core -> !core.equals(pos)).toList());
		announce(level, pos, false);
		return true;
	}

	private static void announce(ServerLevel level, BlockPos pos, boolean powered) {
		CoreStatePayload payload = new CoreStatePayload(pos, powered, true);
		for (ServerPlayer player : level.players()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	private static void scan(MinecraftServer server) {
		Set<ServerPlayer> inside = new HashSet<>();
		for (ServerLevel level : server.getAllLevels()) {
			for (BlockPos core : cores(level)) {
				if (isStale(level, core)) {
					remove(level, core);
				}
			}

			List<BlockPos> cores = cores(level);
			if (cores.isEmpty()) continue;

			for (ServerPlayer player : level.players()) {
				for (BlockPos core : cores) {
					if (player.distanceToSqr(Vec3.atCenterOf(core)) <= RADIUS * RADIUS) {
						inside.add(player);
						break;
					}
				}
			}
		}

		EnchantmentDisruption.update(server, inside);
	}

	private static boolean isStale(ServerLevel level, BlockPos core) {
		if (!level.isLoaded(core)) return false;

		BlockState state = level.getBlockState(core);
		return !state.is(ModBlocks.CARMINE_CORE) || !state.getValue(CarmineCoreBlock.POWERED);
	}
}
