package projectred.network;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

public enum WeaponAction {
	CHARGE,
	DASH,
	DETONATE,
	SMASH,
	REAP,
	PREY,
	CHIP,
	PULSE,
	WHIPLASH;

	private static final IntFunction<WeaponAction> BY_ID = ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
	public static final StreamCodec<ByteBuf, WeaponAction> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);
}
