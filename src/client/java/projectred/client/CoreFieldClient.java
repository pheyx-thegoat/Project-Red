package projectred.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import projectred.network.CoreStatePayload;
import projectred.network.DisruptionPayload;
import projectred.redstone.CarmineCoreFields;
import projectred.redstone.EnchantmentDisruption;

public class CoreFieldClient {
	private static final double VISIBLE_RANGE = CarmineCoreFields.RADIUS + 64.0;

	private static final Map<BlockPos, Long> ACTIVE = new HashMap<>();
	private static final Map<BlockPos, Long> COLLAPSING = new HashMap<>();
	private static @Nullable ClientLevel activeLevel;
	private static boolean disrupted;

	public static void onCoreState(CoreStatePayload payload, Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) return;

		if (level != activeLevel) {
			ACTIVE.clear();
			COLLAPSING.clear();
			activeLevel = level;
		}

		BlockPos pos = payload.pos();
		long now = level.getGameTime();
		boolean changed;
		if (payload.powered()) {
			changed = ACTIVE.putIfAbsent(pos, payload.animate() ? now : Long.MIN_VALUE) == null;
			COLLAPSING.remove(pos);
		} else {
			changed = ACTIVE.remove(pos) != null;
		}
		if (!changed || !payload.animate() || client.player == null) return;
		if (client.player.position().distanceTo(Vec3.atCenterOf(pos)) > VISIBLE_RANGE) return;

		if (payload.powered()) {
			RedstoneEffects.coreActivated(pos);
		} else {
			COLLAPSING.put(pos, now);
			RedstoneEffects.coreDeactivated(pos);
		}
	}

	public static void onDisruption(DisruptionPayload payload) {
		disrupted = payload.disrupted();
	}

	public static void tick(Minecraft client) {
		EnchantmentDisruption.setClientPlayer(disrupted ? client.player : null);

		if (client.level != activeLevel) return;

		long now = client.level.getGameTime();
		COLLAPSING.values().removeIf(start -> now - start > RedstoneEffects.COLLAPSE_TICKS);

		Vec3 camera = client.gameRenderer.mainCamera().position();
		for (BlockPos core : ACTIVE.keySet()) {
			if (!RedstoneEffects.isPlaying(core) && camera.distanceTo(Vec3.atCenterOf(core)) < VISIBLE_RANGE) {
				RedstoneEffects.field(client.level, core, camera);
			}
		}
	}

	public static void forEachShell(float time, ShellConsumer consumer) {
		if (Minecraft.getInstance().level != activeLevel) return;

		double radius = CarmineCoreFields.RADIUS;
		ACTIVE.forEach((core, start) -> {
			float age = start == Long.MIN_VALUE ? Float.MAX_VALUE : time - start;
			if (age < RedstoneEffects.GATHER_TICKS) {
				consumer.accept(core, 1.5 * age / RedstoneEffects.GATHER_TICKS, 1.5F);
			} else if (age < RedstoneEffects.GATHER_TICKS + RedstoneEffects.SHELL_TICKS) {
				float progress = (age - RedstoneEffects.GATHER_TICKS) / RedstoneEffects.SHELL_TICKS;
				float eased = 1.0F - (1.0F - progress) * (1.0F - progress);
				consumer.accept(core, 2.0 + (radius - 2.0) * eased, 1.0F + 1.5F * (1.0F - progress));
			} else {
				consumer.accept(core, radius, 1.0F);
			}
		});
		COLLAPSING.forEach((core, start) -> {
			float progress = Math.min(1.0F, (time - start) / RedstoneEffects.COLLAPSE_TICKS);
			consumer.accept(core, radius * (1.0F - progress * progress), 1.0F + progress);
		});
	}

	public static void clear() {
		ACTIVE.clear();
		COLLAPSING.clear();
		activeLevel = null;
		disrupted = false;
		EnchantmentDisruption.setClientPlayer(null);
	}

	public interface ShellConsumer {
		void accept(BlockPos core, double radius, float strength);
	}

	public static void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipFlag flag, List<Component> lines) {
		if (!disrupted || stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()) return;

		int below = Math.min(1, lines.size());
		lines.add(below, Component.translatable("tooltip.project-red.enchantments_disrupted").withStyle(ChatFormatting.RED));
		lines.add(below + 1, Component.translatable("tooltip.project-red.enchantments_disrupted.detail").withStyle(ChatFormatting.DARK_RED));
	}
}
