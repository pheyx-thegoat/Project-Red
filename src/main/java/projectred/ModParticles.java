package projectred;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public class ModParticles {
	public static final SimpleParticleType CARMINE_SPARK = register("carmine_spark");
	public static final SimpleParticleType CARMINE_SHARD = register("carmine_shard");
	public static final SimpleParticleType SHOCKWAVE = register("shockwave");
	public static final SimpleParticleType PREY_MARK = register("prey_mark");
	public static final SimpleParticleType PULSE_TILE = register("pulse_tile");
	public static final SimpleParticleType REDSTONE_SPARK = register("redstone_spark");
	public static final SimpleParticleType REDSTONE_STREAK = register("redstone_streak");
	public static final SimpleParticleType FIELD_MOTE = register("field_mote");

	private static SimpleParticleType register(String name) {
		return Registry.register(BuiltInRegistries.PARTICLE_TYPE, ProjectRed.id(name), FabricParticleTypes.simple());
	}

	public static void init() {
	}
}
