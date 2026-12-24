package xiabis.modpack.toolbox.registry;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.function.Function;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.item.AdvancedTotemItem;
import xiabis.modpack.toolbox.item.MagicPoisonBottleItem;
import xiabis.modpack.toolbox.item.OmniFluidTankBlockItem;
import xiabis.modpack.toolbox.item.OmniToolItem;
import xiabis.modpack.toolbox.item.OmniWeaponItem;
import xiabis.modpack.toolbox.item.InfiniteCellItem;
import xiabis.modpack.toolbox.item.TimeWandItem;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, XmtMod.MOD_ID);

    private static <T extends Item> RegistryObject<T> registerItem(String name,
            Function<Item.Properties, T> factory, Item.Properties properties) {
        return ITEMS.register(name, () -> factory.apply(properties));
    }

    private static RegistryObject<BlockItem> registerSimpleBlockItem(
            net.minecraftforge.registries.RegistryObject<? extends net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, XmtMod.MOD_ID);

    public static final RegistryObject<Item> OMNI_TOOL = registerItem("omni_tool", OmniToolItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .durability(OmniToolItem.DURABILITY)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    public static final RegistryObject<Item> OMNI_WEAPON = registerItem("omni_weapon", OmniWeaponItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .durability(OmniWeaponItem.DURABILITY)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    public static final RegistryObject<Item> OMNI_ARMOR = registerItem("omni_armor",
            xiabis.modpack.toolbox.item.OmniArmorItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .durability(xiabis.modpack.toolbox.item.OmniArmorItem.DURABILITY)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    public static final RegistryObject<Item> TIME_WAND = registerItem("time_wand", TimeWandItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    public static final RegistryObject<BlockItem> COMPRESSED_CONDENSER_ITEM = ModList.get().isLoaded("ae2")
            ? registerSimpleBlockItem(ModBlocks.COMPRESSED_CONDENSER) : null;

    public static final RegistryObject<BlockItem> OMNI_GENERATOR_ITEM = registerSimpleBlockItem(ModBlocks.OMNI_GENERATOR);
    public static final RegistryObject<BlockItem> NUCLEAR_FUEL_ITEM = ModList.get().isLoaded("mekanism")
            ? ITEMS.register("nuclear_fuel_synthesizer",
                    () -> new BlockItem(ModBlocks.NUCLEAR_FUEL.get(), new Item.Properties().stacksTo(1))) : null;

    public static final RegistryObject<BlockItem> OMNI_FLUID_TANK_ITEM = registerItem("omni_fluid_tank",
            properties -> new OmniFluidTankBlockItem(ModBlocks.OMNI_FLUID_TANK.get(), properties), new Item.Properties());

    /** Block item of the giant battery box. */
    public static final RegistryObject<BlockItem> OMNI_BATTERY_ITEM = registerItem("omni_battery",
            properties -> new xiabis.modpack.toolbox.item.OmniBatteryBlockItem(ModBlocks.OMNI_BATTERY.get(), properties),
            new Item.Properties());

    /** Block item of the omni greenhouse. */
    public static final RegistryObject<BlockItem> OMNI_DIGGER_ITEM = registerSimpleBlockItem(ModBlocks.OMNI_DIGGER);
    public static final RegistryObject<BlockItem> OMNI_GREENHOUSE_ITEM = registerSimpleBlockItem(ModBlocks.OMNI_GREENHOUSE);

    public static final RegistryObject<BlockItem> OVERWORLD_TELEPORT_ITEM = registerSimpleBlockItem(ModBlocks.OVERWORLD_TELEPORT);
    public static final RegistryObject<BlockItem> FLOOR_BUILDER_ITEM = registerSimpleBlockItem(ModBlocks.FLOOR_BUILDER);
    public static final RegistryObject<BlockItem> NETHER_TELEPORT_ITEM = registerSimpleBlockItem(ModBlocks.NETHER_TELEPORT);
    public static final RegistryObject<BlockItem> END_TELEPORT_ITEM = registerSimpleBlockItem(ModBlocks.END_TELEPORT);

    public static final Map<DyeColor, RegistryObject<BlockItem>> POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, RegistryObject<BlockItem>> GLOWING_POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            POLISHED_CONCRETE.put(color, registerSimpleBlockItem(ModBlocks.POLISHED_CONCRETE.get(color)));
            GLOWING_POLISHED_CONCRETE.put(color, registerSimpleBlockItem(ModBlocks.GLOWING_POLISHED_CONCRETE.get(color)));
        }
    }

    /** Upgrade card that doubles the generator's internal energy buffer per card. */
    /** Smithing template that makes any item unbreakable; the item itself is kept. */
    /** Places the 3x3x3 generator. */
    public static final RegistryObject<Item> BIG_OMNI_GENERATOR_ITEM = registerItem("big_omni_generator",
            properties -> new net.minecraft.world.item.BlockItem(
                    xiabis.modpack.toolbox.registry.ModBlocks.BIG_OMNI_GENERATOR.get(), properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static final RegistryObject<Item> TENACITY_UPGRADE_SMITHING_TEMPLATE =
            registerItem("tenacity_upgrade_smithing_template", Item::new,
                    new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final RegistryObject<Item> INFINITE_STORAGE_COMPONENT = ModList.get().isLoaded("ae2")
            ? registerItem("infinite_storage_component", Item::new, new Item.Properties().stacksTo(64).rarity(Rarity.EPIC)) : null;
    public static final RegistryObject<Item> INFINITY_BUILD_MATERIALS_CELL = ModList.get().isLoaded("ae2")
            ? registerItem("infinity_build_materials_cell",
                    properties -> new InfiniteCellItem(InfiniteCellItem.Kind.BUILD_MATERIALS, properties),
                    new Item.Properties().rarity(Rarity.EPIC)) : null;
    public static final RegistryObject<Item> INFINITY_FLUID_CELL = ModList.get().isLoaded("ae2")
            ? registerItem("infinity_fluid_cell",
                    properties -> new InfiniteCellItem(InfiniteCellItem.Kind.FLUIDS, properties),
                    new Item.Properties().rarity(Rarity.EPIC)) : null;

    public static final RegistryObject<Item> ENERGY_CARD = registerItem("energy_card", Item::new,
            new Item.Properties().stacksTo(64).rarity(Rarity.RARE));

    /** Upgrade card that doubles the generator's generation and output rate per card. */
    public static final RegistryObject<Item> SPEED_CARD = registerItem("speed_card", Item::new,
            new Item.Properties().stacksTo(64).rarity(Rarity.RARE));

    public static final RegistryObject<Item> ADVANCED_TOTEM_OF_UNDYING = registerItem(
            "advanced_totem_of_undying", AdvancedTotemItem::new,
            new Item.Properties().stacksTo(1).durability(AdvancedTotemItem.durability()).rarity(Rarity.EPIC));

    public static final RegistryObject<Item> MAGIC_POISON_BOTTLE = registerItem("magic_poison_bottle",
            MagicPoisonBottleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    /**
     * The 24 hour flight potion item, or an empty stack when Apothic Attributes (and therefore the
     * "flying" effect) is not installed.
     */
    public static ItemStack flightPotion() {
        if (!ModPotions.hasFlightEffect()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(net.minecraft.world.item.Items.POTION);
        net.minecraft.world.item.alchemy.PotionUtils.setPotion(stack, ModPotions.FLIGHT.get());
        return stack;
    }

    public static final int FLIGHT_POTION_DURATION_TICKS = ModPotions.FLIGHT_DURATION_TICKS;

    public static final RegistryObject<CreativeModeTab> TAB =
            CREATIVE_TABS.register("toolbox", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.xiabis_modpack_toolbox.toolbox"))
                    .icon(() -> new ItemStack(OMNI_TOOL.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(OMNI_TOOL.get());
                        output.accept(OMNI_WEAPON.get());
                        output.accept(OMNI_ARMOR.get());
                        output.accept(TIME_WAND.get());
                        output.accept(MAGIC_POISON_BOTTLE.get());
                        output.accept(ADVANCED_TOTEM_OF_UNDYING.get());
                        output.accept(OMNI_GENERATOR_ITEM.get());
                        if (NUCLEAR_FUEL_ITEM != null) output.accept(NUCLEAR_FUEL_ITEM.get());
                        output.accept(OMNI_FLUID_TANK_ITEM.get());
                        output.accept(ENERGY_CARD.get());
                        output.accept(SPEED_CARD.get());
                        output.accept(OMNI_BATTERY_ITEM.get());
                        output.accept(OMNI_GREENHOUSE_ITEM.get());
                         output.accept(OMNI_DIGGER_ITEM.get());
                        output.accept(OVERWORLD_TELEPORT_ITEM.get());
                         output.accept(FLOOR_BUILDER_ITEM.get());
                        output.accept(NETHER_TELEPORT_ITEM.get());
                        output.accept(END_TELEPORT_ITEM.get());
                        if (COMPRESSED_CONDENSER_ITEM != null) {
                            output.accept(COMPRESSED_CONDENSER_ITEM.get());
                        }

                        output.accept(BIG_OMNI_GENERATOR_ITEM.get());
                        output.accept(TENACITY_UPGRADE_SMITHING_TEMPLATE.get());

                        if (INFINITE_STORAGE_COMPONENT != null) {
                            output.accept(INFINITE_STORAGE_COMPONENT.get());
                            output.accept(INFINITY_BUILD_MATERIALS_CELL.get());
                            output.accept(INFINITY_FLUID_CELL.get());
                        }

                        ItemStack bigBackpack = xiabis.modpack.toolbox.util.StorageUpgradeSupport.creativeBackpack();
                        if (!bigBackpack.isEmpty()) {
                            output.accept(bigBackpack);
                        }
                        ItemStack bigBarrel = xiabis.modpack.toolbox.util.StorageUpgradeSupport.creativeBarrel();
                        if (!bigBarrel.isEmpty()) {
                            output.accept(bigBarrel);
                        }
                        ItemStack flightPotion = flightPotion();
                        if (!flightPotion.isEmpty()) {
                            output.accept(flightPotion);
                        }
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> BUILDING_TAB =
            CREATIVE_TABS.register("building", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.xiabis_modpack_toolbox.building"))
                    .icon(() -> new ItemStack(GLOWING_POLISHED_CONCRETE.get(DyeColor.WHITE).get()))
                    .displayItems((parameters, output) -> {
                        for (DyeColor color : DyeColor.values()) {
                            output.accept(POLISHED_CONCRETE.get(color).get());
                            output.accept(GLOWING_POLISHED_CONCRETE.get(color).get());
                        }
                    })
                    .build());

    private ModItems() {
    }
}
