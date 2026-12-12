package projectred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import projectred.ProjectRed;

public record DisruptionPayload(boolean disrupted) implements CustomPacketPayload {
	public static final Type<DisruptionPayload> TYPE = new Type<>(ProjectRed.id("disruption"));
	public static final StreamCodec<ByteBuf, DisruptionPayload> CODEC = ByteBufCodecs.BOOL.map(DisruptionPayload::new, DisruptionPayload::disrupted);

	@Override
	public Type<DisruptionPayload> type() {
		return TYPE;
	}
}
