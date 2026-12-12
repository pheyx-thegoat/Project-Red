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

public class FieldMoteParticle extends SingleQuadParticle {
	public static final int LIFETIME = 20;
	private final SpriteSet sprites;
	private final float twinkle;

	private FieldMoteParticle(
		ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites
	) {
		super(level, x, y, z, sprites.get(level.getRandom()));
		this.sprites = sprites;
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.friction = 1.0F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.lifetime = LIFETIME;
		this.quadSize = 0.12F + random.nextFloat() * 0.1F;
		this.twinkle = random.nextFloat() * 10.0F;
	}

	@Override
	public void tick() {
		super.tick();
		if (random.nextInt(5) == 0) {
			setSprite(sprites.get(random));
		}
	}

	@Override
	public float getQuadSize(float partialTick) {
		float life = (age + partialTick) / lifetime;
		return quadSize * Mth.sin(Math.min(life, 1.0F) * Mth.PI) * 1.4F;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	@Override
	public void extract(QuadParticleRenderState renderState, Camera camera, float partialTick) {
		alpha = 0.65F + 0.35F * Mth.sin((age + partialTick) * 0.9F + twinkle);
		super.extract(renderState, camera, partialTick);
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
			double xd, double yd, double zd, RandomSource random
		) {
			FieldMoteParticle mote = new FieldMoteParticle(level, x, y, z, xd, yd, zd, sprites);
			float tone = random.nextFloat();
			if (tone < 0.6F) {
				mote.setColor(0.72F, 0.04F, 0.14F);
			} else if (tone < 0.9F) {
				mote.setColor(0.5F, 0.02F, 0.1F);
			} else {
				mote.setColor(1.0F, 0.42F, 0.5F);
			}
			return mote;
		}
	}
}
