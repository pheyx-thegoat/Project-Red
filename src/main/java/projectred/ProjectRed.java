package projectred;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import projectred.item.CarmineBulkheadAxeItem;
import projectred.item.PreciseChiselItem;
import projectred.network.CoreStatePayload;
import projectred.network.CoreStrikePayload;
import projectred.network.ShakePayload;
import projectred.network.WeaponActionPayload;
import projectred.redstone.CarmineCoreFields;
import projectred.redstone.RedstonePulse;
import projectred.util.ChiselProgress;

public class ProjectRed implements ModInitializer {
	public static final String MOD_ID = "project-red";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModEffects.init();
		ModParticles.init();
		ModBlocks.init();
		ModItems.init();
		ModCreativeTabs.init();
		CarmineCoreFields.init();

		PayloadTypeRegistry.clientboundPlay().register(WeaponActionPayload.TYPE, WeaponActionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoreStatePayload.TYPE, CoreStatePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShakePayload.TYPE, ShakePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CoreStrikePayload.TYPE, CoreStrikePayload.CODEC);

		UseBlockCallback.EVENT.register(PreciseChiselItem::useOnBlock);

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ChiselProgress.tick(server);
			RedstonePulse.tick(server);
			CarmineCoreFields.tick(server);
			CarmineBulkheadAxeItem.tick(server);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ChiselProgress.clear();
			RedstonePulse.clear();
			CarmineCoreFields.clear();
			CarmineBulkheadAxeItem.clear();
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CarmineCoreFields.syncTo(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CarmineCoreFields.forget(handler.player));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> CarmineCoreFields.syncTo(player));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			CarmineCoreFields.forget(newPlayer);
			CarmineCoreFields.syncTo(newPlayer);
		});

		LOGGER.info("Loaded Project Red");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
