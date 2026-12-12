package projectred.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import projectred.ProjectRed;

public record WeaponActionPayload(int entityId, WeaponAction action, InteractionHand hand, Vec3 pos, int charge)
	implements CustomPacketPayload {
	public static final Type<WeaponActionPayload> TYPE = new Type<>(ProjectRed.id("weapon_action"));
	public static final StreamCodec<ByteBuf, WeaponActionPayload> CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, WeaponActionPayload::entityId,
		WeaponAction.STREAM_CODEC, WeaponActionPayload::action,
		InteractionHand.STREAM_CODEC, WeaponActionPayload::hand,
		Vec3.STREAM_CODEC, WeaponActionPayload::pos,
		ByteBufCodecs.VAR_INT, WeaponActionPayload::charge,
		WeaponActionPayload::new
	);

	@Override
	public Type<WeaponActionPayload> type() {
		return TYPE;
	}
}
