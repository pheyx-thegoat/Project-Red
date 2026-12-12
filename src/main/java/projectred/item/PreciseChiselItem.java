package projectred.item;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import projectred.ModItems;
import projectred.util.CarmineFx;
import projectred.util.ChiselProgress;

public class PreciseChiselItem extends Item {
	public static final int HITS_TO_EXTRACT = 5;
	private static final int COOLDOWN = 3 * 20;
	private static final Map<Block, Block> REMAINS = Map.of(
		Blocks.REDSTONE_ORE, Blocks.STONE,
		Blocks.DEEPSLATE_REDSTONE_ORE, Blocks.DEEPSLATE
	);

	public PreciseChiselItem(Item.Properties properties) {
		super(properties);
	}

	public static InteractionResult useOnBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(ModItems.PRECISE_CHISEL) || player.isSpectator()) return InteractionResult.PASS;

		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		Block remains = REMAINS.get(state.getBlock());
		if (remains == null) return InteractionResult.PASS;

		if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.CONSUME;

		int hits = ChiselProgress.chip(serverLevel, pos, state.getBlock());
		SoundType sound = state.getSoundType();
		if (hits >= HITS_TO_EXTRACT) {
			level.setBlockAndUpdate(pos, remains.defaultBlockState());
			Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModItems.REDSTONE_CHUNK));
			level.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
			level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
		} else {
			level.setBlockAndUpdate(pos, state.setValue(RedStoneOreBlock.LIT, true));
			level.playSound(null, pos, sound.getHitSound(), SoundSource.BLOCKS, 1.0F, 1.4F + hits * 0.1F);
			level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.BLOCKS, 0.6F, 1.5F + hits * 0.1F);
		}

		player.getCooldowns().addCooldown(stack, COOLDOWN);
		CarmineFx.chip(player, hand, hit.getLocation(), hits);
		return InteractionResult.SUCCESS;
	}
}
