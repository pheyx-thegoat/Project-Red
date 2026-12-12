package projectred.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class FieldShellRenderer {
	private static final int RINGS = 24;
	private static final int SECTORS = 48;
	private static final int MERIDIANS = 16;
	private static final int PARALLELS = 7;
	private static final double VIEW_RANGE = 256.0;

	private static final float RED = 1.0F;
	private static final float GREEN = 0.12F;
	private static final float BLUE = 0.15F;
	private static final float FILL = 0.13F;
	private static final float RIM = 0.55F;
	private static final float BAND = 0.5F;
	private static final float SWEEP = 0.6F;

	public static void render(LevelRenderContext context) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) return;

		Vec3 camera = client.gameRenderer.mainCamera().position();
		float time = client.level.getGameTime() + client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		CoreFieldClient.forEachShell(time, (core, radius, strength) -> {
			Vec3 center = Vec3.atCenterOf(core);
			if (radius < 0.05 || camera.distanceTo(center) > radius + VIEW_RANGE) return;

			PoseStack poseStack = context.poseStack();
			poseStack.pushPose();
			poseStack.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
			Shell shell = new Shell(camera.subtract(center).toVector3f(), (float)radius, strength, time);
			context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugQuads(), shell::draw);
			poseStack.popPose();
		});
	}

	private record Shell(Vector3f eye, float radius, float strength, float time) {
		void draw(PoseStack.Pose pose, VertexConsumer buffer) {
			for (int ring = 0; ring < RINGS; ring++) {
				float theta0 = Mth.PI * ring / RINGS;
				float theta1 = Mth.PI * (ring + 1) / RINGS;
				for (int sector = 0; sector < SECTORS; sector++) {
					float phi0 = Mth.TWO_PI * sector / SECTORS;
					float phi1 = Mth.TWO_PI * (sector + 1) / SECTORS;
					quad(pose, buffer, FILL, theta0, phi0, theta0, phi1, theta1, phi1, theta1, phi0);
				}
			}

			float halfWidth = Math.max(0.25F, radius * 0.007F) / radius;
			float drift = time * 0.0015F;
			for (int meridian = 0; meridian < MERIDIANS; meridian++) {
				float phi = Mth.TWO_PI * meridian / MERIDIANS + drift;
				for (int ring = 0; ring < RINGS; ring++) {
					float theta0 = Mth.PI * ring / RINGS;
					float theta1 = Mth.PI * (ring + 1) / RINGS;
					float spread0 = halfWidth / Math.max(0.1F, Mth.sin(theta0));
					float spread1 = halfWidth / Math.max(0.1F, Mth.sin(theta1));
					quad(pose, buffer, BAND, theta0, phi - spread0, theta0, phi + spread0, theta1, phi + spread1, theta1, phi - spread1);
				}
			}
			for (int parallel = 1; parallel <= PARALLELS; parallel++) {
				latitude(pose, buffer, BAND, Mth.PI * parallel / (PARALLELS + 1), halfWidth);
			}

			float sweep = (time * 0.006F) % 1.0F;
			latitude(pose, buffer, SWEEP, Mth.PI * (0.05F + 0.9F * sweep), halfWidth * 3.0F);
		}

		private void latitude(PoseStack.Pose pose, VertexConsumer buffer, float alpha, float theta, float halfWidth) {
			for (int sector = 0; sector < SECTORS; sector++) {
				float phi0 = Mth.TWO_PI * sector / SECTORS;
				float phi1 = Mth.TWO_PI * (sector + 1) / SECTORS;
				quad(pose, buffer, alpha, theta - halfWidth, phi0, theta - halfWidth, phi1, theta + halfWidth, phi1, theta + halfWidth, phi0);
			}
		}

		private void quad(
			PoseStack.Pose pose, VertexConsumer buffer, float alpha,
			float theta0, float phi0, float theta1, float phi1, float theta2, float phi2, float theta3, float phi3
		) {
			vertex(pose, buffer, alpha, theta0, phi0);
			vertex(pose, buffer, alpha, theta1, phi1);
			vertex(pose, buffer, alpha, theta2, phi2);
			vertex(pose, buffer, alpha, theta3, phi3);
		}

		private void vertex(PoseStack.Pose pose, VertexConsumer buffer, float alpha, float theta, float phi) {
			float sin = Mth.sin(theta);
			float nx = sin * Mth.cos(phi);
			float ny = Mth.cos(theta);
			float nz = sin * Mth.sin(phi);
			float x = nx * radius;
			float y = ny * radius;
			float z = nz * radius;

			float vx = x - eye.x;
			float vy = y - eye.y;
			float vz = z - eye.z;
			float facing = Math.abs(nx * vx + ny * vy + nz * vz) / Math.max(1.0E-4F, Mth.sqrt(vx * vx + vy * vy + vz * vz));
			float rim = 1.0F - facing;
			float shimmer = 0.025F * Mth.sin(time * 0.08F + theta * 9.0F + phi * 4.0F);
			float a = Mth.clamp(strength * (alpha + RIM * rim * rim + shimmer), 0.0F, 0.9F);
			buffer.addVertex(pose, x, y, z).setColor(RED, GREEN, BLUE, a);
		}
	}
}
