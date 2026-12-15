package projectred.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.network.CoreStatePayload;
import projectred.redstone.CarmineCoreFields;

public class CoreFieldClient {
	private static final double VISIBLE_RANGE = CarmineCoreFields.RADIUS + 64.0;
	private static final Identifier VIGNETTE = Identifier.withDefaultNamespace("textures/misc/vignette.png");

	private static final Map<BlockPos, Long> ACTIVE = new HashMap<>();
	private static final Map<BlockPos, Long> COLLAPSING = new HashMap<>();
	private static @Nullable ClientLevel activeLevel;
	private static float hazard;
	private static float previousHazard;

	public static void onCoreState(CoreStatePayload payload, Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) return;

		if (level != activeLevel) {
			ACTIVE.clear();
			COLLAPSING.clear();
			activeLevel = level;
		}

		BlockPos pos = payload.pos();
		long now = level.getGameTime();
		boolean changed;
		if (payload.powered()) {
			changed = ACTIVE.putIfAbsent(pos, payload.animate() ? now : Long.MIN_VALUE) == null;
			COLLAPSING.remove(pos);
		} else {
			changed = ACTIVE.remove(pos) != null;
		}
		if (!changed || !payload.animate() || client.player == null) return;
		if (client.player.position().distanceTo(Vec3.atCenterOf(pos)) > VISIBLE_RANGE) return;

		if (payload.powered()) {
			RedstoneEffects.coreActivated(pos);
		} else {
			COLLAPSING.put(pos, now);
			RedstoneEffects.coreDeactivated(pos);
		}
	}

	public static void tick(Minecraft client) {
		float target = targetHazard(client);
		previousHazard = hazard;
		hazard = target < 0.001F && hazard < 0.01F ? 0.0F : Mth.lerp(target > hazard ? 0.2F : 0.5F, hazard, target);

		if (client.level != activeLevel) return;

		long now = client.level.getGameTime();
		COLLAPSING.values().removeIf(start -> now - start > RedstoneEffects.COLLAPSE_TICKS);

		Vec3 camera = client.gameRenderer.mainCamera().position();
		for (BlockPos core : ACTIVE.keySet()) {
			if (!RedstoneEffects.isPlaying(core) && camera.distanceTo(Vec3.atCenterOf(core)) < VISIBLE_RANGE) {
				RedstoneEffects.field(client.level, core, camera);
			}
		}
	}

	public static void forEachShell(float time, ShellConsumer consumer) {
		if (Minecraft.getInstance().level != activeLevel) return;

		double radius = CarmineCoreFields.RADIUS;
		ACTIVE.forEach((core, start) -> {
			float age = start == Long.MIN_VALUE ? Float.MAX_VALUE : time - start;
			if (age < RedstoneEffects.GATHER_TICKS) {
				consumer.accept(core, 1.5 * age / RedstoneEffects.GATHER_TICKS, 1.5F);
			} else if (age < RedstoneEffects.GATHER_TICKS + RedstoneEffects.SHELL_TICKS) {
				float progress = (age - RedstoneEffects.GATHER_TICKS) / RedstoneEffects.SHELL_TICKS;
				float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
				consumer.accept(core, 2.0 + (radius - 2.0) * eased, 1.0F + 1.5F * (1.0F - progress));
			} else {
				consumer.accept(core, radius, 1.0F);
			}
		});
		COLLAPSING.forEach((core, start) -> {
			float progress = Math.min(1.0F, (time - start) / RedstoneEffects.COLLAPSE_TICKS);
			consumer.accept(core, radius * (1.0F - progress * progress), 1.0F + progress);
		});
	}

	public static float hazard(float partialTick) {
		return Mth.lerp(partialTick, previousHazard, hazard);
	}

	public static float @Nullable [] sway(float partialTick) {
		float strength = Mth.clamp((hazard(partialTick) - 0.6F) / 0.4F, 0.0F, 1.0F);
		if (strength <= 0.0F || activeLevel == null) return null;

		float time = activeLevel.getGameTime() + partialTick;
		float amplitude = 1.4F * strength;
		return new float[] {
			amplitude * (Mth.sin(time * 0.045F) + 0.4F * Mth.sin(time * 0.13F)),
			amplitude * 0.6F * Mth.sin(time * 0.07F + 1.3F)
		};
	}

	public static void renderVignette(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		float strength = hazard(deltaTracker.getGameTimeDeltaPartialTick(false));
		if (strength <= 0.0F) return;

		int color = ARGB.colorFromFloat(1.0F, strength * 0.35F, strength, strength);
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		graphics.blit(RenderPipelines.VIGNETTE, VIGNETTE, 0, 0, 0.0F, 0.0F, width, height, width, height, color);
	}

	public static void clear() {
		ACTIVE.clear();
		COLLAPSING.clear();
		activeLevel = null;
		hazard = 0.0F;
		previousHazard = 0.0F;
	}

	private static float targetHazard(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level != activeLevel || player.isSpectator() || CarmineCoreFields.isProtected(player)) return 0.0F;

		double nearest = Double.MAX_VALUE;
		for (BlockPos core : ACTIVE.keySet()) {
			nearest = Math.min(nearest, player.position().distanceTo(Vec3.atCenterOf(core)));
		}
		if (nearest > CarmineCoreFields.RADIUS) return 0.0F;
		if (nearest > 70.0) return (float)Mth.map(nearest, 70.0, CarmineCoreFields.RADIUS, 0.4, 0.1);
		if (nearest > 40.0) return (float)Mth.map(nearest, 40.0, 70.0, 0.7, 0.4);
		if (nearest > 15.0) return (float)Mth.map(nearest, 15.0, 40.0, 0.93, 0.7);
		return (float)Mth.map(nearest, 0.0, 15.0, 1.0, 0.93);
	}

	public interface ShellConsumer {
		void accept(BlockPos core, double radius, float strength);
	}
}
