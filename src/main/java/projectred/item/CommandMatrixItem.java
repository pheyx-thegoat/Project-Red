package projectred.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import projectred.redstone.RedstonePulse;
import projectred.util.CarmineFx;

public class CommandMatrixItem extends Item {
	public static final int USES = 3;
	private static final int COOLDOWN = 30 * 20;

	public CommandMatrixItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide()) return InteractionResult.CONSUME;
		if (!(level instanceof ServerLevel serverLevel)) return InteractionResult.PASS;

		ItemStack stack = player.getItemInHand(hand);
		RedstonePulse.start(serverLevel, player.position());
		CarmineFx.pulse(player, hand);

		serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 4.0F, 0.6F);
		serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 2.0F, 1.7F);
		serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
			SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 1.0F, 0.6F);

		player.getCooldowns().addCooldown(stack, COOLDOWN);
		stack.hurtAndBreak(1, player, hand);
		return InteractionResult.SUCCESS;
	}
}
