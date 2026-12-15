package projectred.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import projectred.ModParticles;
import projectred.network.CoreStrikePayload;

public class CoreLightning {
	private static final int LIFETIME = 14;
	private static final int SEGMENTS = 14;
	private static final float[][] LAYERS = {
		{0.16F, 1.0F, 0.85F, 0.8F, 1.0F},
		{0.45F, 1.0F, 0.18F, 0.12F, 0.8F},
		{1.2F, 1.0F, 0.05F, 0.05F, 0.3F}
	};

	private static final ColorParticleOption FLASH = ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFF2416);

	private static final List<Strike> STRIKES = new ArrayList<>();

	public static void onStrike(CoreStrikePayload payload, Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) return;

		STRIKES.add(new Strike(payload.from(), payload.to(), level.getRandom().nextLong(), level.getGameTime()));

		RandomSource random = level.getRandom();
		Vec3 hit = payload.to();
		level.addParticle(FLASH, hit.x, hit.y, hit.z, 0.0, 0.0, 0.0);
		for (int i = 0; i < 16; i++) {
			level.addParticle(
				ModParticles.CARMINE_SPARK, hit.x, hit.y, hit.z,
				random.nextGaussian() * 0.25, random.nextGaussian() * 0.25 + 0.1, random.nextGaussian() * 0.25
			);
		}
		level.setSkyFlashTime(2);
	}

	public static void tick(ClientLevel level) {
		long now = level.getGameTime();
		STRIKES.removeIf(strike -> now - strike.start() > LIFETIME);
	}

	public static void clear() {
		STRIKES.clear();
	}

	public static void render(LevelRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || STRIKES.isEmpty()) return;

		Vec3 camera = client.gameRenderer.mainCamera().position();
		float time = client.level.getGameTime() + client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (Strike strike : STRIKES) {
			float age = time - strike.start();
			if (age < 0.0F || age > LIFETIME) continue;

			PoseStack poseStack = context.poseStack();
			poseStack.pushPose();
			poseStack.translate(strike.from().x - camera.x, strike.from().y - camera.y, strike.from().z - camera.z);
			Vec3 eye = camera.subtract(strike.from());
			float fade = (1.0F - age / LIFETIME) * (((int)age & 1) == 0 ? 1.0F : 0.7F);
			context.submitNodeCollector().submitCustomGeometry(
				poseStack, RenderTypes.debugQuads(), (pose, buffer) -> strike.draw(pose, buffer, eye, fade, (int)age / 2)
			);
			poseStack.popPose();
		}
	}

	private record Strike(Vec3 from, Vec3 to, long seed, long start) {
		void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 eye, float fade, int flicker) {
			Vec3 span = to.subtract(from);
			RandomSource random = RandomSource.create(seed + flicker * 31L);
			List<Vec3> points = bolt(random, Vec3.ZERO, span, SEGMENTS, Math.min(2.5, span.length() * 0.06));
			drawPath(pose, buffer, points, eye, fade);

			for (int branch = 0; branch < 3; branch++) {
				int index = 2 + random.nextInt(SEGMENTS - 4);
				Vec3 start = points.get(index);
				Vec3 end = start.add(
					random.nextGaussian() * 2.5, random.nextGaussian() * 2.5, random.nextGaussian() * 2.5
				);
				drawPath(pose, buffer, bolt(random, start, end, 4, 0.6), eye, fade * 0.6F);
			}
		}

		private static List<Vec3> bolt(RandomSource random, Vec3 start, Vec3 end, int segments, double jitter) {
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i <= segments; i++) {
				double t = (double)i / segments;
				Vec3 point = start.lerp(end, t);
				if (i > 0 && i < segments) {
					double spread = jitter * Math.sin(Math.PI * t);
					point = point.add(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread);
				}
				points.add(point);
			}
			return points;
		}

		private static void drawPath(PoseStack.Pose pose, VertexConsumer buffer, List<Vec3> points, Vec3 eye, float fade) {
			for (float[] layer : LAYERS) {
				float alpha = Mth.clamp(layer[4] * fade, 0.0F, 1.0F);
				for (int i = 0; i < points.size() - 1; i++) {
					Vec3 a = points.get(i);
					Vec3 b = points.get(i + 1);
					Vec3 side = b.subtract(a).cross(eye.subtract(a.add(b).scale(0.5)));
					if (side.lengthSqr() < 1.0E-8) continue;

					side = side.normalize().scale(layer[0]);
					vertex(pose, buffer, a.subtract(side), layer, alpha);
					vertex(pose, buffer, a.add(side), layer, alpha);
					vertex(pose, buffer, b.add(side), layer, alpha);
					vertex(pose, buffer, b.subtract(side), layer, alpha);
				}
			}
		}

		private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 point, float[] layer, float alpha) {
			buffer.addVertex(pose, (float)point.x, (float)point.y, (float)point.z).setColor(layer[1], layer[2], layer[3], alpha);
		}
	}
}
