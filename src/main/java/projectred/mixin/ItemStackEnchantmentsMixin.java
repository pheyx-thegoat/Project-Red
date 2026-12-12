package projectred.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import projectred.redstone.EnchantmentDisruption;

@Mixin(ItemStack.class)
public abstract class ItemStackEnchantmentsMixin {
	@Inject(method = "getEnchantments", at = @At("HEAD"), cancellable = true)
	private void projectred$hideWhileDisrupted(CallbackInfoReturnable<ItemEnchantments> cir) {
		if (EnchantmentDisruption.suppresses((ItemStack)(Object)this)) {
			cir.setReturnValue(ItemEnchantments.EMPTY);
		}
	}
}
