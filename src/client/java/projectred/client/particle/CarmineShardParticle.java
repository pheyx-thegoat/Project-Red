package projectred.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class CarmineShardParticle extends SingleQuadParticle {
	private float spin;

	private CarmineShardParticle(
		ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites
	) {
		super(level, x, y, z, sprites.get(level.getRandom()));
		this.xd = xd;
		this.yd = yd;
		this.zd = zd;
		this.friction = 0.96F;
		this.gravity = 1.0F;
		this.lifetime = 20 + random.nextInt(20);
		this.quadSize = 0.08F + random.nextFloat() * 0.08F;
		this.roll = random.nextFloat() * (float)(Math.PI * 2);
		this.spin = (random.nextFloat() - 0.5F) * 0.8F;
	}

	@Override
	public void tick() {
		super.tick();
		oRoll = roll;
		roll += spin;
		if (onGround) {
			spin *= 0.5F;
		}
	}

	@Override
	public float getQuadSize(float partialTick) {
		float life = (age + partialTick) / lifetime;
		return quadSize * (1.0F - life * life * life);
	}

	@Override
	protected Layer getLayer() {
		return Layer.OPAQUE;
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
			CarmineShardParticle shard = new CarmineShardParticle(level, x, y, z, xd, yd, zd, sprites);
			if (random.nextBoolean()) {
				shard.setColor(0.85F, 0.15F, 0.13F);
			} else {
				shard.setColor(0.62F, 0.06F, 0.08F);
			}
			return shard;
		}
	}
}
