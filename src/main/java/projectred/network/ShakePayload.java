package projectred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import projectred.ProjectRed;

public record ShakePayload(Vec3 pos, float strength, float range) implements CustomPacketPayload {
	public static final Type<ShakePayload> TYPE = new Type<>(ProjectRed.id("shake"));
	public static final StreamCodec<ByteBuf, ShakePayload> CODEC = StreamCodec.composite(
		Vec3.STREAM_CODEC, ShakePayload::pos,
		ByteBufCodecs.FLOAT, ShakePayload::strength,
		ByteBufCodecs.FLOAT, ShakePayload::range,
		ShakePayload::new
	);

	@Override
	public Type<ShakePayload> type() {
		return TYPE;
	}
}
