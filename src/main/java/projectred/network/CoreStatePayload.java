package projectred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import projectred.ProjectRed;

public record CoreStatePayload(BlockPos pos, boolean powered, boolean animate) implements CustomPacketPayload {
	public static final Type<CoreStatePayload> TYPE = new Type<>(ProjectRed.id("core_state"));
	public static final StreamCodec<ByteBuf, CoreStatePayload> CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, CoreStatePayload::pos,
		ByteBufCodecs.BOOL, CoreStatePayload::powered,
		ByteBufCodecs.BOOL, CoreStatePayload::animate,
		CoreStatePayload::new
	);

	@Override
	public Type<CoreStatePayload> type() {
		return TYPE;
	}
}
