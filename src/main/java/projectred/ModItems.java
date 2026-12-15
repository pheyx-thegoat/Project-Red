package projectred;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import projectred.item.CarmineBulkheadAxeItem;
import projectred.item.CarmineLongswordItem;
import projectred.item.CarmineScytheItem;
import projectred.item.CommandMatrixItem;
import projectred.item.PreciseChiselItem;

public class ModItems {
	private static final ArmorMaterial CARMINE_ARMOR = new ArmorMaterial(
		40,
		Map.of(ArmorType.HELMET, 3),
		15,
		SoundEvents.ARMOR_EQUIP_NETHERITE,
		3.0F,
		0.1F,
		TagKey.create(Registries.ITEM, ProjectRed.id("repairs_carmine_armor")),
		ResourceKey.create(EquipmentAssets.ROOT_ID, ProjectRed.id("carmine_surge_protector"))
	);

	public static final Item CARMINE_INGOT = register("carmine_ingot", Item::new, new Item.Properties());
	public static final Item CARMINE_NUGGET = register("carmine_nugget", Item::new, new Item.Properties());

	public static final Item CARMINE_BLOCK = blockItem("carmine_block", ModBlocks.CARMINE_BLOCK, new Item.Properties());
	public static final Item CARMINE_CORE = blockItem("carmine_core", ModBlocks.CARMINE_CORE, new Item.Properties().rarity(Rarity.RARE));
	public static final Item REDSTONE_CHUNK = register("redstone_chunk", Item::new, new Item.Properties());

	public static final Item CARMINE_LONGSWORD = register(
		"carmine_longsword",
		CarmineLongswordItem::new,
		new Item.Properties()
			.sword(ToolMaterial.NETHERITE, 3.0F, -2.4F)
			.component(DataComponents.ATTACK_RANGE, new AttackRange(0.0F, 4.0F, 0.0F, 6.0F, 0.3F, 1.0F))
			.fireResistant()
			.rarity(Rarity.RARE)
	);
	public static final Item CARMINE_BULKHEAD_AXE = register(
		"carmine_leviathan_axe",
		p -> new CarmineBulkheadAxeItem(ToolMaterial.NETHERITE, 5.0F, -3.0F, p),
		new Item.Properties()
			.fireResistant()
			.rarity(Rarity.RARE)
	);
	public static final Item CARMINE_SCYTHE = register(
		"carmine_scythe",
		CarmineScytheItem::new,
		new Item.Properties()
			.sword(ToolMaterial.NETHERITE, 5.0F, -2.7F)
			.component(DataComponents.SWING_ANIMATION, new SwingAnimation(SwingAnimationType.WHACK, 8))
			.fireResistant()
			.rarity(Rarity.RARE)
	);

	public static final Item CARMINE_SURGE_PROTECTOR = register(
		"carmine_surge_protector",
		Item::new,
		new Item.Properties().humanoidArmor(CARMINE_ARMOR, ArmorType.HELMET).fireResistant().rarity(Rarity.RARE)
	);

	public static final Item PRECISE_CHISEL = register("precise_chisel", PreciseChiselItem::new, new Item.Properties().stacksTo(1));
	public static final Item REMOTE_REDSTONE_COMMAND_MATRIX = register(
		"remote_redstone_command_matrix",
		CommandMatrixItem::new,
		new Item.Properties().durability(CommandMatrixItem.USES).rarity(Rarity.RARE)
	);

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ProjectRed.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	private static Item blockItem(String name, Block block, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ProjectRed.id(name));
		return Registry.register(
			BuiltInRegistries.ITEM,
			key,
			new BlockItem(block, properties.setId(key).useBlockDescriptionPrefix())
		);
	}

	public static void init() {
	}
}
