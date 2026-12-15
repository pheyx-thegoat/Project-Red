package projectred;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import projectred.effect.RedstoneRadiationSicknessEffect;

public class ModEffects {
	public static final Holder<MobEffect> REDSTONE_RADIATION_SICKNESS = Registry.registerForHolder(
		BuiltInRegistries.MOB_EFFECT,
		ProjectRed.id("redstone_radiation_sickness"),
		new RedstoneRadiationSicknessEffect(MobEffectCategory.HARMFUL, 0xB81E1E)
			.addAttributeModifier(
				Attributes.MOVEMENT_SPEED,
				ProjectRed.id("effect.redstone_radiation_sickness.slowness"),
				-0.15,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
			)
			.addAttributeModifier(
				Attributes.ATTACK_DAMAGE,
				ProjectRed.id("effect.redstone_radiation_sickness.weakness"),
				-0.125,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
			)
	);

	public static void init() {
	}
}
