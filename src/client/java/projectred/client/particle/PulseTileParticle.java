package projectred.client.particle;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;
import projectred.redstone.RedstonePulse;

public class PulseTileParticle extends SingleQuadParticle {
	public static final int TILES = 96;
	private static final int FLARE_TICKS = 8;
	private static final int MAX_STEP = 3;

	private final SpriteSet sprites;
	private final float heading;

	private PulseTileParticle(ClientLevel level, double x, double y, double z, double xd, double zd, SpriteSet sprites) {
		super(level, x, y, z, sprites.first());
		this.sprites = sprites;
		this.xd = xd;
		this.zd = zd;
		this.yd = 0.0;
		this.friction = 1.0F;
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.heading = (float)Mth.atan2(xd, zd);
		this.lifetime = (int)Math.ceil(RedstonePulse.RADIUS / Math.max(0.1, Math.sqrt(xd * xd + zd * zd)));
	}

	@Override
	public void tick() {
		super.tick();
		setSprite(sprites.get((age / 2) % 2, 1));
		followGround();
	}

	private void followGround() {
		BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
		if (!level.isLoaded(pos)) return;

		for (int step = 0; step < MAX_STEP && isSolid(pos); step++) {
			pos.move(0, 1, 0);
		}
		for (int step = 0; step < MAX_STEP && !isSolid(pos.below()); step++) {
			pos.move(0, -1, 0);
		}
		y = yo = pos.getY() + 0.06;
	}

	private boolean isSolid(BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	@Override
	public float getQuadSize(float partialTick) {
		float travelled = (age + partialTick) * (float)Math.sqrt(xd * xd + zd * zd);
		float flare = Math.max(0.0F, age + partialTick - (lifetime - FLARE_TICKS)) / FLARE_TICKS;
		return Math.max(0.2F, travelled * Mth.PI / TILES) * (1.0F + flare * 0.6F);
	}

	@Override
	public void extract(QuadParticleRenderState renderState, Camera camera, float partialTick) {
		float flare = Math.max(0.0F, age + partialTick - (lifetime - FLARE_TICKS)) / FLARE_TICKS;
		alpha = 0.85F * (1.0F - flare);

		Quaternionf rotation = new Quaternionf().rotationY(heading).rotateX((float)(-Math.PI / 2));
		extractRotatedQuad(renderState, camera, rotation, partialTick);
		rotation.rotationY(heading).rotateX((float)(Math.PI / 2));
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
			double xd, double yd, double zd, RandomSource random
		) {
			PulseTileParticle tile = new PulseTileParticle(level, x, y, z, xd, zd, sprites);
			tile.setColor(1.0F, 0.12F, 0.06F);
			return tile;
		}
	}
}
