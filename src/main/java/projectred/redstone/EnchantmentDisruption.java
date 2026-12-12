package projectred.redstone;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jspecify.annotations.Nullable;
import projectred.network.DisruptionPayload;

public class EnchantmentDisruption {
	private static final Set<ServerPlayer> DISRUPTED = ConcurrentHashMap.newKeySet();
	private static volatile @Nullable Player clientPlayer;

	public static boolean isDisrupted(@Nullable Entity entity) {
		if (entity == null) return false;
		if (entity == clientPlayer) return true;
		return entity instanceof ServerPlayer player && DISRUPTED.contains(player);
	}

	public static boolean suppresses(ItemStack stack) {
		if (stack.isEmpty()) return false;

		Player client = clientPlayer;
		if (client != null && holds(client, stack)) return true;

		for (ServerPlayer player : DISRUPTED) {
			if (holds(player, stack)) return true;
		}
		return false;
	}

	private static boolean holds(Player player, ItemStack stack) {
		Inventory inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot) == stack) return true;
		}
		return false;
	}

	public static void setClientPlayer(@Nullable Player player) {
		clientPlayer = player;
	}

	static void update(MinecraftServer server, Set<ServerPlayer> inside) {
		for (ServerPlayer left : List.copyOf(DISRUPTED)) {
			if (inside.contains(left)) continue;

			setDisrupted(left, false);
			ServerPlayer current = server.getPlayerList().getPlayer(left.getUUID());
			if (current != null && !inside.contains(current)) {
				ServerPlayNetworking.send(current, new DisruptionPayload(false));
			}
		}

		for (ServerPlayer player : inside) {
			if (DISRUPTED.contains(player)) continue;

			setDisrupted(player, true);
			ServerPlayNetworking.send(player, new DisruptionPayload(true));
		}
	}

	public static void forget(Player player) {
		DISRUPTED.remove(player);
	}

	public static void clearServer() {
		DISRUPTED.clear();
	}

	private static void setDisrupted(ServerPlayer player, boolean disrupted) {
		if (player.isRemoved()) {
			DISRUPTED.remove(player);
			return;
		}

		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			ItemStack stack = player.getItemBySlot(slot);
			EnchantmentHelper.forEachModifier(stack, slot, (attribute, modifier) -> {
				AttributeInstance instance = player.getAttributes().getInstance(attribute);
				if (instance != null) instance.removeModifier(modifier.id());
			});
			EnchantmentHelper.stopLocationBasedEffects(stack, player, slot);
		}

		if (disrupted) {
			DISRUPTED.add(player);
		} else {
			DISRUPTED.remove(player);
		}

		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.isEmpty() || stack.isBroken()) continue;

			EnchantmentHelper.forEachModifier(stack, slot, (attribute, modifier) -> {
				AttributeInstance instance = player.getAttributes().getInstance(attribute);
				if (instance != null) {
					instance.removeModifier(modifier.id());
					instance.addTransientModifier(modifier);
				}
			});
			EnchantmentHelper.runLocationChangedEffects(player.level(), stack, player, slot);
			ServerEntityEvents.EQUIPMENT_CHANGE.invoker().onChange(player, slot, ItemStack.EMPTY, stack);
		}
	}
}
