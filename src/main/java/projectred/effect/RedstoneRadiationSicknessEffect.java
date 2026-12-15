package projectred.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class RedstoneRadiationSicknessEffect extends MobEffect {
	private static final float DAMAGE_PER_LEVEL = 0.125F;
	private static final float MAX_DAMAGE_BONUS = 0.5F;

	public RedstoneRadiationSicknessEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	public static float damageMultiplier(int amplifier) {
		return 1.0F + Math.min(MAX_DAMAGE_BONUS, DAMAGE_PER_LEVEL * (amplifier + 1));
	}
}
