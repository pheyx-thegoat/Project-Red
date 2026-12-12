package projectred.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import projectred.redstone.RedstonePulse;

@Mixin(Level.class)
public abstract class LevelSignalMixin implements SignalGetter {
	@Override
	public int getSignal(BlockPos pos, Direction direction) {
		if (RedstonePulse.powers((Level)(Object)this, pos.relative(direction.getOpposite()))) return 15;

		BlockState state = getBlockState(pos);
		int signal = state.getSignal(this, pos, direction);
		return state.isRedstoneConductor(this, pos) ? Math.max(signal, getDirectSignalTo(pos)) : signal;
	}
}
