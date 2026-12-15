package projectred.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.ModParticles;
import projectred.ProjectRed;
import projectred.client.animation.WeaponAnimations;
import projectred.client.particle.CarmineShardParticle;
import projectred.client.particle.CarmineSparkParticle;
import projectred.client.particle.FieldMoteParticle;
import projectred.client.particle.PreyMarkParticle;
import projectred.client.particle.PulseTileParticle;
import projectred.client.particle.RedstoneSparkParticle;
import projectred.client.particle.RedstoneStreakParticle;
import projectred.client.particle.ShockwaveParticle;
import projectred.item.CarmineBulkheadAxeItem;
import projectred.network.CoreStatePayload;
import projectred.network.CoreStrikePayload;
import projectred.network.ShakePayload;
import projectred.network.WeaponActionPayload;
import projectred.util.ScreenShake;

public class ProjectRedClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ScreenShake.install(ClientShake::detonate, ClientShake::smash);

		ParticleProviderRegistry particles = ParticleProviderRegistry.getInstance();
		particles.register(ModParticles.CARMINE_SPARK, CarmineSparkParticle.Provider::new);
		particles.register(ModParticles.CARMINE_SHARD, CarmineShardParticle.Provider::new);
		particles.register(ModParticles.SHOCKWAVE, ShockwaveParticle.Provider::new);
		particles.register(ModParticles.PREY_MARK, PreyMarkParticle.Provider::new);
		particles.register(ModParticles.PULSE_TILE, PulseTileParticle.Provider::new);
		particles.register(ModParticles.REDSTONE_SPARK, RedstoneSparkParticle.Provider::new);
		particles.register(ModParticles.REDSTONE_STREAK, RedstoneStreakParticle.Provider::new);
		particles.register(ModParticles.FIELD_MOTE, FieldMoteParticle.Provider::new);

		ClientPlayNetworking.registerGlobalReceiver(
			WeaponActionPayload.TYPE, (payload, context) -> onWeaponAction(payload, context.client())
		);
		ClientPlayNetworking.registerGlobalReceiver(
			CoreStatePayload.TYPE, (payload, context) -> CoreFieldClient.onCoreState(payload, context.client())
		);
		ClientPlayNetworking.registerGlobalReceiver(ShakePayload.TYPE, (payload, context) -> onShake(payload, context.client()));
		ClientPlayNetworking.registerGlobalReceiver(CoreStrikePayload.TYPE, (payload, context) -> CoreLightning.onStrike(payload, context.client()));
		LevelRenderEvents.COLLECT_SUBMITS.register(FieldShellRenderer::render);
		LevelRenderEvents.COLLECT_SUBMITS.register(CoreLightning::render);
		HudElementRegistry.addFirst(ProjectRed.id("field_vignette"), CoreFieldClient::renderVignette);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null || client.isPaused()) return;

			WeaponAnimations.tick(client.level);
			CarmineEffects.tick(client.level);
			RedstoneEffects.tick(client.level);
			CoreFieldClient.tick(client);
			CoreLightning.tick(client.level);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			WeaponAnimations.clear();
			CarmineEffects.clear();
			RedstoneEffects.clear();
			CoreFieldClient.clear();
			CoreLightning.clear();
		});
	}

	private static void onWeaponAction(WeaponActionPayload payload, Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) return;

		Entity entity = level.getEntity(payload.entityId());
		if (entity != null) {
			WeaponAnimations.play(entity, payload.action(), payload.hand());
		}

		switch (payload.action()) {
			case CHARGE -> CarmineEffects.chargeGain(level, entity, payload.charge());
			case DASH -> CarmineEffects.dash(level, entity);
			case DETONATE -> {
				CarmineEffects.detonation(level, payload.pos());
				shakeNearby(client, entity, payload.pos(), 1.0F, 16.0, ClientShake.DETONATION_MILLIS);
			}
			case SMASH -> {
				boolean whiplash = payload.charge() == 1;
				CarmineEffects.smash(
					level, payload.pos(),
					whiplash ? CarmineBulkheadAxeItem.WHIPLASH_RADIUS : CarmineBulkheadAxeItem.SMASH_RADIUS,
					whiplash ? CarmineBulkheadAxeItem.RETURN_DELAY : 0
				);
				shakeNearby(client, entity, payload.pos(), 0.55F, CarmineBulkheadAxeItem.SHAKE_RANGE, ClientShake.SMASH_MILLIS);
			}
			case WHIPLASH -> {
				CarmineEffects.whiplash(level, payload.pos(), CarmineBulkheadAxeItem.PULL_RADIUS);
				shakeNearby(client, entity, payload.pos(), 0.4F, CarmineBulkheadAxeItem.SHAKE_RANGE, ClientShake.SMASH_MILLIS);
			}
			case REAP -> CarmineEffects.reap(level, entity, payload.pos());
			case PREY -> CarmineEffects.prey(level, entity, payload.pos());
			case CHIP -> RedstoneEffects.chip(level, entity, payload.pos(), payload.charge());
			case PULSE -> {
				RedstoneEffects.pulse(level, entity, payload.pos());
				shakeNearby(client, entity, payload.pos(), 0.35F, 12.0, ClientShake.SMASH_MILLIS);
			}
		}
	}

	private static void onShake(ShakePayload payload, Minecraft client) {
		if (client.player == null) return;

		double distance = client.player.position().distanceTo(payload.pos());
		if (distance < payload.range()) {
			ClientShake.trigger(payload.strength() * (float)(1.0 - distance / payload.range()), ClientShake.SMASH_MILLIS);
		}
	}

	private static void shakeNearby(Minecraft client, @Nullable Entity source, Vec3 pos, float strength, double range, long millis) {
		LocalPlayer player = client.player;
		if (player == null || player == source) return;

		double distance = player.position().distanceTo(pos);
		if (distance < range) {
			ClientShake.trigger(strength * 0.6F * (float)(1.0 - distance / range), millis);
		}
	}
}
