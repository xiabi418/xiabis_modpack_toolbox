package xiabis.modpack.toolbox.registry;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.block.DimensionTeleportBlock;
import xiabis.modpack.toolbox.block.ReturnDimensionBlock;
import xiabis.modpack.toolbox.block.CompressedCondenserBlock;
import xiabis.modpack.toolbox.block.OmniFluidTankBlock;
import xiabis.modpack.toolbox.block.OmniGeneratorBlock;
import xiabis.modpack.toolbox.block.PolishedConcreteBlock;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(XmtMod.MOD_ID);

    public static final DeferredBlock<Block> TIME_LAYER = BLOCKS.registerBlock("time_layer", Block::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().strength(-1.0F, 3_600_000.0F)
                    .mapColor(net.minecraft.world.level.material.MapColor.NONE)
                    .noLootTable().isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).noTerrainParticles());

    public static final DeferredBlock<Block> COMPRESSED_CONDENSER = ModList.get().isLoaded("ae2")
            ? BLOCKS.registerBlock("compressed_condenser", CompressedCondenserBlock::new,
                    BlockBehaviour.Properties.of().strength(4.0F, 9.0F)
                            .requiresCorrectToolForDrops().noOcclusion()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA))
            : null;

    /** 3x3x3 generator core; the fill cells are created at placement time. */
    public static final DeferredBlock<xiabis.modpack.toolbox.block.BigOmniGeneratorBlock> BIG_OMNI_GENERATOR =
            BLOCKS.registerBlock("big_omni_generator", xiabis.modpack.toolbox.block.BigOmniGeneratorBlock::new,
                    BlockBehaviour.Properties.of().strength(4.0F, 9.0F)
                            .requiresCorrectToolForDrops().noOcclusion()
                            .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA));

    /** Invisible filler cells of the 3x3x3 generator. */
    public static final DeferredBlock<xiabis.modpack.toolbox.block.BigGeneratorFillBlock> BIG_GENERATOR_FILL =
            BLOCKS.registerBlock("big_generator_fill", xiabis.modpack.toolbox.block.BigGeneratorFillBlock::new,
                    BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F)
                            .noLootTable().noOcclusion().noCollission()
                            .mapColor(net.minecraft.world.level.material.MapColor.NONE));

    public static final DeferredBlock<OmniGeneratorBlock> OMNI_GENERATOR = BLOCKS.registerBlock("omni_generator",
            OmniGeneratorBlock::new, machineProperties());
    public static final DeferredBlock<xiabis.modpack.toolbox.block.NuclearFuelBlock> NUCLEAR_FUEL = ModList.get().isLoaded("mekanism")
            ? BLOCKS.registerBlock("nuclear_fuel_synthesizer", xiabis.modpack.toolbox.block.NuclearFuelBlock::new, machineProperties()) : null;
    public static final DeferredBlock<OmniFluidTankBlock> OMNI_FLUID_TANK = BLOCKS.registerBlock("omni_fluid_tank",
            OmniFluidTankBlock::new, machineProperties());
    public static final DeferredBlock<xiabis.modpack.toolbox.block.OmniGreenhouseBlock> OMNI_GREENHOUSE =
            BLOCKS.registerBlock("omni_greenhouse", xiabis.modpack.toolbox.block.OmniGreenhouseBlock::new, machineProperties());
    public static final DeferredBlock<xiabis.modpack.toolbox.block.OmniDiggerBlock> OMNI_DIGGER =
            BLOCKS.registerBlock("omni_digger", xiabis.modpack.toolbox.block.OmniDiggerBlock::new, machineProperties());
    public static final DeferredBlock<Block> OMNI_BATTERY = BLOCKS.registerBlock("omni_battery",
            xiabis.modpack.toolbox.block.OmniBatteryBlock::new, machineProperties());

    public static final DeferredBlock<Block> FLOOR_BUILDER = BLOCKS.registerBlock("floor_builder",
            xiabis.modpack.toolbox.block.FloorBuilderBlock::new, machineProperties());

    public static final DeferredBlock<DimensionTeleportBlock> OVERWORLD_TELEPORT = BLOCKS.registerBlock(
            "overworld_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final DeferredBlock<DimensionTeleportBlock> NETHER_TELEPORT = BLOCKS.registerBlock(
            "nether_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final DeferredBlock<DimensionTeleportBlock> END_TELEPORT = BLOCKS.registerBlock(
            "end_teleport", DimensionTeleportBlock::new, machineProperties());
    public static final DeferredBlock<ReturnDimensionBlock> RETURN_DIMENSION = BLOCKS.registerBlock(
            "return_dimension", ReturnDimensionBlock::new,
            BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F).noLootTable().noOcclusion()
                    .mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA));

    public static final Map<DyeColor, DeferredBlock<PolishedConcreteBlock>> POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);
    public static final Map<DyeColor, DeferredBlock<PolishedConcreteBlock>> GLOWING_POLISHED_CONCRETE = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = color.getName();
            POLISHED_CONCRETE.put(color, BLOCKS.registerBlock(name + "_polished_concrete",
                    properties -> new PolishedConcreteBlock(properties, color, false),
                    concreteProperties(color)));
            GLOWING_POLISHED_CONCRETE.put(color, BLOCKS.registerBlock("glowing_" + name + "_polished_concrete",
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
