package projectred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import projectred.ProjectRed;

public record CoreStrikePayload(Vec3 from, Vec3 to) implements CustomPacketPayload {
	public static final Type<CoreStrikePayload> TYPE = new Type<>(ProjectRed.id("core_strike"));
	public static final StreamCodec<ByteBuf, CoreStrikePayload> CODEC = StreamCodec.composite(
		Vec3.STREAM_CODEC, CoreStrikePayload::from,
		Vec3.STREAM_CODEC, CoreStrikePayload::to,
		CoreStrikePayload::new
	);

	@Override
	public Type<CoreStrikePayload> type() {
		return TYPE;
	}
}
