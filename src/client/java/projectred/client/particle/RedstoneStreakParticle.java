package projectred.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;

public class RedstoneStreakParticle extends SingleQuadParticle {
	private final SpriteSet sprites;

	private RedstoneStreakParticle(ClientLevel level, double x, double y, double z, double yd, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.sprites = sprites;
		this.xd = 0.0;
		this.yd = yd;
		this.zd = 0.0;
		this.friction = 0.9F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.lifetime = 10 + random.nextInt(7);
		this.quadSize = 0.28F + random.nextFloat() * 0.14F;
		setSpriteFromAge(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		setSpriteFromAge(sprites);
		alpha = 1.0F - (float)age / lifetime;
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
			double xd, double yd, double zd, RandomSource random
		) {
			RedstoneStreakParticle streak = new RedstoneStreakParticle(level, x, y, z, yd, sprites);
			streak.setColor(1.0F, 0.22F + random.nextFloat() * 0.15F, 0.12F);
			return streak;
		}
	}
}
