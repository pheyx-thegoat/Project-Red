package projectred.util;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import projectred.network.WeaponAction;
import projectred.network.WeaponActionPayload;
import projectred.redstone.RedstonePulse;

public class CarmineFx {
	public static void chargeGain(Player player, int charge) {
		send(player, WeaponAction.CHARGE, InteractionHand.MAIN_HAND, player.position(), charge);
	}

	public static void dash(Player player, InteractionHand hand, int chargeLeft) {
		send(player, WeaponAction.DASH, hand, player.position(), chargeLeft);
	}

	public static void detonation(Player player, InteractionHand hand, Vec3 center) {
		send(player, WeaponAction.DETONATE, hand, center, 0);
	}

	public static void smash(Player player, InteractionHand hand, Vec3 impact, boolean whiplash) {
		send(player, WeaponAction.SMASH, hand, impact, whiplash ? 1 : 0);
	}

	public static void whiplash(Player player, InteractionHand hand, Vec3 impact) {
		send(player, WeaponAction.WHIPLASH, hand, impact, 0);
	}

	public static void reap(Player player, LivingEntity target) {
		Vec3 hit = target.position().add(0.0, target.getBbHeight() * 0.6, 0.0);
		send(player, WeaponAction.REAP, InteractionHand.MAIN_HAND, hit, 0);
	}

	public static void prey(Player caster, InteractionHand hand, ServerPlayer target) {
		WeaponActionPayload payload = new WeaponActionPayload(caster.getId(), WeaponAction.PREY, hand, target.position(), 0);

		Set<ServerPlayer> receivers = new HashSet<>(PlayerLookup.tracking(caster));
		receivers.addAll(PlayerLookup.tracking(target));
		receivers.add(target);
		if (caster instanceof ServerPlayer self) {
			receivers.add(self);
		}

		for (ServerPlayer receiver : receivers) {
			ServerPlayNetworking.send(receiver, payload);
		}
	}

	public static void chip(Player player, InteractionHand hand, Vec3 hit, int progress) {
		send(player, WeaponAction.CHIP, hand, hit, progress);
	}

	public static void pulse(Player player, InteractionHand hand) {
		if (!(player.level() instanceof ServerLevel level)) return;

		WeaponActionPayload payload = new WeaponActionPayload(player.getId(), WeaponAction.PULSE, hand, player.position(), 0);
		for (ServerPlayer receiver : PlayerLookup.around(level, player.position(), RedstonePulse.RADIUS + 48.0)) {
			ServerPlayNetworking.send(receiver, payload);
		}
	}

	private static void send(Player player, WeaponAction action, InteractionHand hand, Vec3 pos, int charge) {
		if (!(player.level() instanceof ServerLevel level)) return;

		WeaponActionPayload payload = new WeaponActionPayload(player.getId(), action, hand, pos, charge);
		level.getChunkSource().sendToTrackingPlayersAndSelf(player, ServerPlayNetworking.createClientboundPacket(payload));
	}
}
