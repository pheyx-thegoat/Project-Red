package projectred.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class RedstoneSparkParticle extends SingleQuadParticle {
	private final SpriteSet sprites;

	private RedstoneSparkParticle(
		ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites
	) {
		super(level, x, y, z, sprites.get(level.getRandom()));
		this.sprites = sprites;
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.friction = 0.7F;
		this.gravity = 0.0F;
		this.lifetime = 4 + random.nextInt(5);
		this.quadSize *= 1.2F + random.nextFloat() * 0.8F;
		this.roll = random.nextFloat() * (float)(Math.PI * 2.0);
		this.oRoll = roll;
	}

	@Override
	public void tick() {
		super.tick();
		if (age % 2 == 0) {
			setSprite(sprites.get(random));
			oRoll = roll = random.nextFloat() * (float)(Math.PI * 2.0);
		}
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
			RedstoneSparkParticle spark = new RedstoneSparkParticle(level, x, y, z, xd, yd, zd, sprites);
			if (random.nextInt(4) == 0) {
				spark.setColor(1.0F, 0.75F, 0.7F);
			} else {
				spark.setColor(1.0F, 0.1F, 0.05F);
			}
			return spark;
		}
	}
}
