package projectred.util;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import projectred.item.PreciseChiselItem;

public class ChiselProgress {
	private static final int ABANDON_TICKS = 5 * 60 * 20;
	private static final int RESEND_TICKS = 200;

	private static final Map<ServerLevel, Map<BlockPos, Chip>> CHIPS = new HashMap<>();
	private static int nextBreakerId = -1;

	public static int chip(ServerLevel level, BlockPos pos, Block block) {
		Map<BlockPos, Chip> chips = CHIPS.computeIfAbsent(level, key -> new HashMap<>());
		Chip chip = chips.get(pos);
		if (chip == null || chip.block != block) {
			if (chip != null) chip.clearCrack(level);
			chip = new Chip(pos.immutable(), block, nextBreakerId--);
			chips.put(chip.pos, chip);
		}

		chip.hits++;
		chip.lastHit = level.getGameTime();
		if (chip.hits >= PreciseChiselItem.HITS_TO_EXTRACT) {
			chips.remove(chip.pos);
			chip.clearCrack(level);
		} else {
			chip.sendCrack(level);
		}
		return chip.hits;
	}

	public static void tick(MinecraftServer server) {
		CHIPS.entrySet().removeIf(entry -> {
			ServerLevel level = entry.getKey();
			long now = level.getGameTime();
			Iterator<Chip> iterator = entry.getValue().values().iterator();
			while (iterator.hasNext()) {
				Chip chip = iterator.next();
				boolean gone = !level.isLoaded(chip.pos) || !level.getBlockState(chip.pos).is(chip.block);
				if (gone || now - chip.lastHit > ABANDON_TICKS) {
					chip.clearCrack(level);
					iterator.remove();
				} else if ((now - chip.lastHit) % RESEND_TICKS == 0 && now != chip.lastHit) {
					chip.sendCrack(level);
				}
			}
			return entry.getValue().isEmpty();
		});
	}

	public static void clear() {
		CHIPS.clear();
	}

	private static class Chip {
		final BlockPos pos;
		final Block block;
		final int breakerId;
		int hits;
		long lastHit;

		Chip(BlockPos pos, Block block, int breakerId) {
			this.pos = pos;
			this.block = block;
			this.breakerId = breakerId;
		}

		void sendCrack(ServerLevel level) {
			level.destroyBlockProgress(breakerId, pos, hits * 10 / PreciseChiselItem.HITS_TO_EXTRACT);
		}

		void clearCrack(ServerLevel level) {
			level.destroyBlockProgress(breakerId, pos, -1);
		}
	}
}
