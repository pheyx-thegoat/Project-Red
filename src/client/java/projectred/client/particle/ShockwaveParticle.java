package projectred.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

public class ShockwaveParticle extends SingleQuadParticle {
	private static final int FADE_TICKS = 4;

	private final SpriteSet sprites;
	private final float radius;
	private final boolean inward;
	private final int expandTicks;

	private ShockwaveParticle(ClientLevel level, double x, double y, double z, float radius, boolean inward, int holdUntil, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.sprites = sprites;
		this.radius = radius;
		this.inward = inward;
		this.expandTicks = 8 + Math.round(radius * 1.2F);
		this.lifetime = holdUntil > expandTicks ? holdUntil + FADE_TICKS : expandTicks;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		setSpriteFromAge(sprites);
	}

	@Override
	public float getQuadSize(float partialTick) {
		float progress = Math.min((age + partialTick) / lifetime, 1.0F);
		if (inward) return radius * (1.0F - progress * progress);

		float expansion = Math.min((age + partialTick) / expandTicks, 1.0F);
		return radius * (1.0F - (1.0F - expansion) * (1.0F - expansion));
	}

	@Override
	public void extract(QuadParticleRenderState renderState, Camera camera, float partialTick) {
		float progress = Math.min((age + partialTick) / lifetime, 1.0F);
		if (inward) {
			alpha = Math.min(1.0F, progress * 3.0F) * (1.0F - progress * progress * progress);
		} else if (lifetime > expandTicks) {
			float time = age + partialTick;
			float fade = Math.clamp((lifetime - time) / FADE_TICKS, 0.0F, 1.0F);
			alpha = fade * (0.85F + 0.15F * Mth.sin(time * 0.9F));
		} else {
			alpha = 1.0F - progress * progress;
		}

		Quaternionf rotation = new Quaternionf().rotationX((float)(-Math.PI / 2));
		extractRotatedQuad(renderState, camera, rotation, partialTick);
		rotation.rotationX((float)(Math.PI / 2));
		extractRotatedQuad(renderState, camera, rotation, partialTick);
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	protected int getLightCoords(float partialTick) {
		return LightCoordsUtil.withBlock(super.getLightCoords(partialTick), 15);
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(
			SimpleParticleType options, ClientLevel level, double x, double y, double z,
			double radius, double yd, double zd, RandomSource random
		) {
			ShockwaveParticle ring = new ShockwaveParticle(level, x, y, z, (float)radius, yd > 0.0, (int)zd, sprites);
			ring.setColor(0.91F, 0.2F, 0.16F);
			return ring;
		}
	}
}
