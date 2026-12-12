package projectred.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class CarmineSparkParticle extends SingleQuadParticle {
	private final SpriteSet sprites;

	private CarmineSparkParticle(
		ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites
	) {
		super(level, x, y, z, sprites.first());
		this.sprites = sprites;
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.friction = 0.86F;
		this.gravity = 0.35F;
		this.lifetime = 8 + random.nextInt(10);
		this.quadSize *= 0.9F + random.nextFloat() * 0.6F;
		setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		setSpriteFromAge(sprites);
	}

	@Override
	protected Layer getLayer() {
		return Layer.OPAQUE;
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
			CarmineSparkParticle spark = new CarmineSparkParticle(level, x, y, z, xd, yd, zd, sprites);
			float tone = random.nextFloat();
			if (tone < 0.5F) {
				spark.setColor(0.91F, 0.2F, 0.16F);
			} else if (tone < 0.8F) {
				spark.setColor(1.0F, 0.54F, 0.36F);
			} else {
				spark.setColor(0.69F, 0.07F, 0.09F);
			}
			return spark;
		}
	}
}
