package projectred.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import projectred.redstone.EnchantmentDisruption;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
	@Shadow
	@Final
	protected ServerPlayer player;

	@ModifyExpressionValue(
		method = "destroyBlock",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copy()Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack projectred$dropWithoutEnchantments(ItemStack tool) {
		if (EnchantmentDisruption.isDisrupted(player)) {
			tool.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		}
		return tool;
	}
}
