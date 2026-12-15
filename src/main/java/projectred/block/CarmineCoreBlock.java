package projectred.block;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.network.ShakePayload;
import projectred.redstone.CarmineCoreFields;

public class CarmineCoreBlock extends Block {
	public static final MapCodec<CarmineCoreBlock> CODEC = simpleCodec(CarmineCoreBlock::new);
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final DustParticleOptions IDLE_DUST = new DustParticleOptions(0x4A0A0D, 0.6F);
	private static final float SHAKE_RANGE = 200.0F;

	public CarmineCoreBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	public MapCodec<CarmineCoreBlock> codec() {
		return CODEC;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(this)) {
			updatePower(state, level, pos);
		}
	}

	@Override
	protected void neighborChanged(
		BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston
	) {
		updatePower(state, level, pos);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		shake(level, pos);
		if (state.getValue(POWERED)) {
			CarmineCoreFields.deactivate(level, pos);
		}
	}

	private static void shake(Level level, BlockPos pos) {
		if (!(level instanceof ServerLevel serverLevel)) return;

		ShakePayload payload = new ShakePayload(Vec3.atCenterOf(pos), 0.6F, SHAKE_RANGE);
		for (ServerPlayer player : PlayerLookup.around(serverLevel, payload.pos(), SHAKE_RANGE)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(POWERED) || random.nextInt(3) != 0) return;

		level.addParticle(
			IDLE_DUST,
			pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.3,
			pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 1.3,
			pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.3,
			0.0, 0.0, 0.0
		);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWERED);
	}

	private void updatePower(BlockState state, Level level, BlockPos pos) {
		if (!(level instanceof ServerLevel serverLevel)) return;

		boolean powered = level.hasNeighborSignal(pos);
		if (powered == state.getValue(POWERED)) return;

		level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
		shake(level, pos);
		if (powered) {
			CarmineCoreFields.activate(serverLevel, pos);
		} else {
			CarmineCoreFields.deactivate(serverLevel, pos);
		}
	}
}
