package xiabis.modpack.toolbox.registry;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.function.Function;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.block.DimensionTeleportBlock;
import xiabis.modpack.toolbox.block.ReturnDimensionBlock;
import xiabis.modpack.toolbox.block.CompressedCondenserBlock;
import xiabis.modpack.toolbox.block.OmniFluidTankBlock;
import xiabis.modpack.toolbox.block.OmniGeneratorBlock;
import xiabis.modpack.toolbox.block.PolishedConcreteBlock;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, XmtMod.MOD_ID);

    private static <T extends Block> RegistryObject<T> registerBlock(String name,
            Function<BlockBehaviour.Properties, T> factory, BlockBehaviour.Properties properties) {
        return BLOCKS.register(name, () -> factory.apply(properties));
    }

    public static final RegistryObject<Block> TIME_LAYER = registerBlock("time_layer", Block::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().strength(-1.0F, 3_600_000.0F)
                    .noLootTable().isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    // Purely a technical barrier; it must stay invisible on maps.
                    .mapColor(net.minecraft.world.level.material.MapColor.NONE));

    public static final RegistryObject<Block> COMPRESSED_CONDENSER = ModList.get().isLoaded("ae2")
            ? registerBlock("compressed_condenser", CompressedCondenserBlock::new,
                    BlockBehaviour.Properties.of().strength(4.0F, 9.0F)
                            .requiresCorrectToolForDrops().noOcclusion()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA))
            : null;

    /** 3x3x3 generator core; the fill cells are created at placement time. */
    public static final RegistryObject<xiabis.modpack.toolbox.block.BigOmniGeneratorBlock> BIG_OMNI_GENERATOR =
            registerBlock("big_omni_generator", xiabis.modpack.toolbox.block.BigOmniGeneratorBlock::new,
                    BlockBehaviour.Properties.of().strength(4.0F, 9.0F)
                            .requiresCorrectToolForDrops().noOcclusion()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA));

    /** Invisible filler cells of the 3x3x3 generator. */
    public static final RegistryObject<xiabis.modpack.toolbox.block.BigGeneratorFillBlock> BIG_GENERATOR_FILL =
            registerBlock("big_generator_fill", xiabis.modpack.toolbox.block.BigGeneratorFillBlock::new,
                    BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F)
                            .noLootTable().noOcclusion().noCollission()
                            .mapColor(net.minecraft.world.level.material.MapColor.NONE));

    public static final RegistryObject<OmniGeneratorBlock> OMNI_GENERATOR = registerBlock("omni_generator",
            OmniGeneratorBlock::new, machineProperties());
    public static final RegistryObject<xiabis.modpack.toolbox.block.NuclearFuelBlock> NUCLEAR_FUEL = ModList.get().isLoaded("mekanism")
            ? registerBlock("nuclear_fuel_synthesizer", xiabis.modpack.toolbox.block.NuclearFuelBlock::new, machineProperties()) : null;
    public static final RegistryObject<OmniFluidTankBlock> OMNI_FLUID_TANK = registerBlock("omni_fluid_tank",
            OmniFluidTankBlock::new, machineProperties());
    public static final RegistryObject<xiabis.modpack.toolbox.block.OmniGreenhouseBlock> OMNI_GREENHOUSE =
            registerBlock("omni_greenhouse", xiabis.modpack.toolbox.block.OmniGreenhouseBlock::new, machineProperties());
    public static final RegistryObject<xiabis.modpack.toolbox.block.OmniDiggerBlock> OMNI_DIGGER =
            registerBlock("omni_digger", xiabis.modpack.toolbox.block.OmniDiggerBlock::new, machineProperties());
    public static final RegistryObject<Block> OMNI_BATTERY = registerBlock("omni_battery",
            xiabis.modpack.toolbox.block.OmniBatteryBlock::new, machineProperties());

    public static final RegistryObject<Block> FLOOR_BUILDER = registerBlock("floor_builder",
            xiabis.modpack.toolbox.block.FloorBuilderBlock::new, machineProperties());

    public static final RegistryObject<DimensionTeleportBlock> OVERWORLD_TELEPORT = registerBlock(
            "overworld_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final RegistryObject<DimensionTeleportBlock> NETHER_TELEPORT = registerBlock(
            "nether_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final RegistryObject<DimensionTeleportBlock> END_TELEPORT = registerBlock(
            "end_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final RegistryObject<ReturnDimensionBlock> RETURN_DIMENSION = registerBlock(
            "return_dimension", ReturnDimensionBlock::new,
            BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F).noLootTable().noOcclusion()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA));

    public static final Map<DyeColor, RegistryObject<PolishedConcreteBlock>> POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, RegistryObject<PolishedConcreteBlock>> GLOWING_POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = color.getName();
            POLISHED_CONCRETE.put(color, registerBlock(name + "_polished_concrete",
                    properties -> new PolishedConcreteBlock(properties, color, false),
                    concreteProperties(color)));
            GLOWING_POLISHED_CONCRETE.put(color, registerBlock("glowing_" + name + "_polished_concrete",
                    properties -> new PolishedConcreteBlock(properties, color, true),
                    concreteProperties(color)));
        }
    }

    /** Machines and functional blocks share one map colour so they stand out on a map. */
    private static BlockBehaviour.Properties machineProperties() {
        return BlockBehaviour.Properties.of().strength(4.0F, 9.0F)
                .requiresCorrectToolForDrops().noOcclusion()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA);
    }

    /**
     * Vanilla concrete's map colour, so a polished block shows the same tint on maps and minimap
     * mods as the concrete it is made from. Without an explicit map colour the block falls back to
     * {@code MapColor.NONE}, which renders as transparent.
     */
    private static BlockBehaviour.Properties concreteProperties(DyeColor color) {
        return BlockBehaviour.Properties.of().strength(1.8F, 6.0F)
                .requiresCorrectToolForDrops().mapColor(color.getMapColor());
    }

    private ModBlocks() {
    }
}
