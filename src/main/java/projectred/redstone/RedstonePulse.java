package projectred.redstone;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import projectred.ProjectRed;

public class RedstonePulse {
	public static final TagKey<Block> TARGETS = TagKey.create(Registries.BLOCK, ProjectRed.id("redstone_pulse_targets"));
	public static final double RADIUS = 100.0;
	public static final double SPEED = 2.0;
	private static final int HOLD_TICKS = 10;

	private static final List<Wave> WAVES = new ArrayList<>();
	private static final Map<Level, Long2LongMap> POWERED = new HashMap<>();

	public static void start(ServerLevel level, Vec3 origin) {
		WAVES.add(new Wave(level, findTargets(level, origin)));
	}

	public static boolean powers(Level level, BlockPos pos) {
		if (level.isClientSide() || POWERED.isEmpty()) return false;

		Long2LongMap powered = POWERED.get(level);
		return powered != null && powered.containsKey(pos.asLong());
	}

	public static void tick(MinecraftServer server) {
		WAVES.removeIf(Wave::tick);

		POWERED.entrySet().removeIf(entry -> {
			ServerLevel level = (ServerLevel)entry.getKey();
			long now = level.getGameTime();
			List<BlockPos> released = new ArrayList<>();
			Iterator<Long2LongMap.Entry> iterator = entry.getValue().long2LongEntrySet().iterator();
			while (iterator.hasNext()) {
				Long2LongMap.Entry pulse = iterator.next();
				if (pulse.getLongValue() <= now) {
					released.add(BlockPos.of(pulse.getLongKey()));
					iterator.remove();
				}
			}

			for (BlockPos pos : released) {
				level.neighborChanged(pos, Blocks.REDSTONE_BLOCK, null);
			}
			return entry.getValue().isEmpty();
		});
	}

	public static void clear() {
		WAVES.clear();
		POWERED.clear();
	}

	private static List<Target> findTargets(ServerLevel level, Vec3 origin) {
		List<Target> targets = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int minChunkX = SectionPos.blockToSectionCoord(origin.x - RADIUS);
		int maxChunkX = SectionPos.blockToSectionCoord(origin.x + RADIUS);
		int minChunkZ = SectionPos.blockToSectionCoord(origin.z - RADIUS);
		int maxChunkZ = SectionPos.blockToSectionCoord(origin.z + RADIUS);

		for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
			for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
				if (chunk == null) continue;

				LevelChunkSection[] sections = chunk.getSections();
				for (int index = 0; index < sections.length; index++) {
					LevelChunkSection section = sections[index];
					if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(TARGETS))) continue;

					int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
					for (int y = 0; y < 16; y++) {
						for (int z = 0; z < 16; z++) {
							for (int x = 0; x < 16; x++) {
								if (!section.getBlockState(x, y, z).is(TARGETS)) continue;

								pos.set(SectionPos.sectionToBlockCoord(chunkX) + x, baseY + y, SectionPos.sectionToBlockCoord(chunkZ) + z);
								double distance = Math.sqrt(pos.distToCenterSqr(origin));
								if (distance <= RADIUS) {
									targets.add(new Target(pos.immutable(), distance));
								}
							}
						}
					}
				}
			}
		}

		targets.sort(Comparator.comparingDouble(Target::distance));
		return targets;
	}

	private record Target(BlockPos pos, double distance) {
	}

	private static class Wave {
		private final ServerLevel level;
		private final List<Target> targets;
		private int next;
		private int age;

		Wave(ServerLevel level, List<Target> targets) {
			this.level = level;
			this.targets = targets;
		}

		boolean tick() {
			double reach = ++age * SPEED;
			while (next < targets.size() && targets.get(next).distance() <= reach) {
				activate(targets.get(next++).pos());
			}
			return next >= targets.size() || reach >= RADIUS;
		}

		private void activate(BlockPos pos) {
			BlockState state = level.getBlockState(pos);
			if (!state.is(TARGETS)) return;

			POWERED.computeIfAbsent(level, key -> new Long2LongOpenHashMap()).put(pos.asLong(), level.getGameTime() + HOLD_TICKS);
			level.neighborChanged(pos, Blocks.REDSTONE_BLOCK, null);
		}
	}
}
