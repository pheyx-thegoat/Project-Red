package projectred;

import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import projectred.block.CarmineCoreBlock;

public class ModBlocks {
	public static final Block CARMINE_BLOCK = register(
		"carmine_block",
		Block::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_RED)
			.strength(50.0F, 3600000.0F)
			.requiresCorrectToolForDrops()
			.sound(SoundType.NETHERITE_BLOCK)
	);
	public static final Block CARMINE_CORE = register(
		"carmine_core",
		CarmineCoreBlock::new,
		BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_RED)
			.strength(50.0F, 3600000.0F)
			.requiresCorrectToolForDrops()
			.sound(SoundType.NETHERITE_BLOCK)
			.lightLevel(state -> state.getValue(CarmineCoreBlock.POWERED) ? 10 : 0)
			.pushReaction(PushReaction.BLOCK)
	);

	private static <T extends Block> T register(
		String name, Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties
	) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, ProjectRed.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
	}
}
