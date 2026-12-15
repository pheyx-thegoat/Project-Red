package projectred.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import projectred.ModEffects;
import projectred.effect.RedstoneRadiationSicknessEffect;
import projectred.redstone.CarmineCoreFields;

@Mixin(LivingEntity.class)
public abstract class RadiationSicknessDamageMixin {
	@ModifyVariable(
		method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z",
		at = @At("HEAD"),
		argsOnly = true
	)
	private float projectred$radiationSickness(float damage, ServerLevel level, DamageSource source) {
		if (damage <= 0.0F || source.is(CarmineCoreFields.FIELD_SURGE)) return damage;

		MobEffectInstance sickness = ((LivingEntity)(Object)this).getEffect(ModEffects.REDSTONE_RADIATION_SICKNESS);
		if (sickness == null) return damage;

		return damage * RedstoneRadiationSicknessEffect.damageMultiplier(sickness.getAmplifier());
	}
}
