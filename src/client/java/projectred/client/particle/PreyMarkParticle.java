package projectred.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class PreyMarkParticle extends SingleQuadParticle {
	private static final int POP_IN = 4;
	private static final int FADE_OUT = 10;

	private PreyMarkParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.lifetime = 40;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.yd = 0.01;
		this.quadSize = 0.45F;
	}

	@Override
	public float getQuadSize(float partialTick) {
		float time = age + partialTick;
		float pop = time < POP_IN ? Mth.sin(time / POP_IN * (float)(Math.PI * 0.75)) * 1.35F : 1.0F;
		return quadSize * pop * (1.0F + 0.12F * Mth.sin(time * 0.6F));
	}

	@Override
	public void tick() {
		super.tick();
		alpha = Mth.clamp((lifetime - age) / (float)FADE_OUT, 0.0F, 1.0F);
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
			PreyMarkParticle mark = new PreyMarkParticle(level, x, y, z, sprites);
			mark.setColor(1.0F, 0.25F, 0.2F);
			return mark;
		}
	}
}
