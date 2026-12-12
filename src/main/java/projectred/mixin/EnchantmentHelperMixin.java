package projectred.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import projectred.redstone.EnchantmentDisruption;

@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@WrapOperation(
		method = {
			"runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
			"hasTag"
		},
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"
		)
	)
	private static Object projectred$hideFromStack(
		ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original
	) {
		Object enchantments = original.call(stack, type, fallback);
		return enchantments != fallback && EnchantmentDisruption.suppresses(stack) ? fallback : enchantments;
	}

	@WrapOperation(
		method = "getItemEnchantmentLevel",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemInstance;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"
		)
	)
	private static Object projectred$hideFromLevel(
		ItemInstance item, DataComponentType<?> type, Object fallback, Operation<Object> original
	) {
		Object enchantments = original.call(item, type, fallback);
		return enchantments != fallback && item instanceof ItemStack stack && EnchantmentDisruption.suppresses(stack)
			? fallback
			: enchantments;
	}

	@WrapOperation(
		method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"
		)
	)
	private static @Nullable Object projectred$hideFromOwner(
		ItemStack stack, DataComponentType<?> type, Operation<Object> original, @Local(argsOnly = true) LivingEntity owner
	) {
		return EnchantmentDisruption.isDisrupted(owner) ? null : original.call(stack, type);
	}

	@WrapOperation(
		method = "getRandomItemWith",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"
		)
	)
	private static Object projectred$hideFromWearer(
		ItemStack stack, DataComponentType<?> type, Object fallback, Operation<Object> original, @Local(argsOnly = true) LivingEntity wearer
	) {
		return EnchantmentDisruption.isDisrupted(wearer) ? ItemEnchantments.EMPTY : original.call(stack, type, fallback);
	}

	@Inject(
		method = {"modifyDamage", "modifyFallBasedDamage", "modifyArmorEffectiveness", "modifyKnockback"},
		at = @At("HEAD"),
		cancellable = true
	)
	private static void projectred$skipAttacker(
		ServerLevel level, ItemStack stack, Entity victim, DamageSource source, float value, CallbackInfoReturnable<Float> cir
	) {
		if (EnchantmentDisruption.isDisrupted(source.getEntity())) {
			cir.setReturnValue(value);
		}
	}

	@Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
	private static void projectred$skipShooter(
		ServerLevel level, ItemStack weapon, @Nullable LivingEntity owner, Entity entity, @Nullable EquipmentSlot slot,
		Vec3 hitLocation, BlockState hitBlock, Consumer<Item> onBreak, CallbackInfo ci
	) {
		if (EnchantmentDisruption.isDisrupted(owner)) {
			ci.cancel();
		}
	}

	@Inject(method = "getTridentReturnToOwnerAcceleration", at = @At("HEAD"), cancellable = true)
	private static void projectred$skipLoyalty(ServerLevel level, ItemStack weapon, Entity trident, CallbackInfoReturnable<Integer> cir) {
		if (trident instanceof Projectile projectile && EnchantmentDisruption.isDisrupted(projectile.getOwner())) {
			cir.setReturnValue(0);
		}
	}
}
