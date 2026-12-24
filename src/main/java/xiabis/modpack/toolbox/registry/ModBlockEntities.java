package xiabis.modpack.toolbox.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import xiabis.modpack.toolbox.XmtMod;
import net.neoforged.fml.ModList;
import xiabis.modpack.toolbox.blockentity.CompressedCondenserBlockEntity;
import xiabis.modpack.toolbox.blockentity.OmniGeneratorBlockEntity;
import xiabis.modpack.toolbox.blockentity.OmniFluidTankBlockEntity;
import xiabis.modpack.toolbox.blockentity.ReturnDimensionBlockEntity;
import xiabis.modpack.toolbox.blockentity.OmniGreenhouseBlockEntity;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, XmtMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity>> NUCLEAR_FUEL = ModList.get().isLoaded("mekanism")
            ? BLOCK_ENTITIES.register("nuclear_fuel_synthesizer", () -> BlockEntityType.Builder.of(
                    xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity::new, ModBlocks.NUCLEAR_FUEL.get()).build(null)) : null;

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompressedCondenserBlockEntity>> COMPRESSED_CONDENSER = ModList.get().isLoaded("ae2")
            ? BLOCK_ENTITIES.register("compressed_condenser", () -> BlockEntityType.Builder.of(
                    CompressedCondenserBlockEntity::new, ModBlocks.COMPRESSED_CONDENSER.get()).build(null))
            : null;

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<xiabis.modpack.toolbox.blockentity.BigGeneratorFillBlockEntity>> BIG_GENERATOR_FILL =
            BLOCK_ENTITIES.register("big_generator_fill", () -> BlockEntityType.Builder
                    .of(xiabis.modpack.toolbox.blockentity.BigGeneratorFillBlockEntity::new,
                            ModBlocks.BIG_GENERATOR_FILL.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<xiabis.modpack.toolbox.blockentity.BigOmniGeneratorBlockEntity>> BIG_OMNI_GENERATOR =
            BLOCK_ENTITIES.register("big_omni_generator", () -> BlockEntityType.Builder
                    .of(xiabis.modpack.toolbox.blockentity.BigOmniGeneratorBlockEntity::new,
                            ModBlocks.BIG_OMNI_GENERATOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OmniGeneratorBlockEntity>> OMNI_GENERATOR =
            BLOCK_ENTITIES.register("omni_generator", () -> BlockEntityType.Builder
                    .of(OmniGeneratorBlockEntity::new, ModBlocks.OMNI_GENERATOR.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<xiabis.modpack.toolbox.blockentity.OmniBatteryBlockEntity>> OMNI_BATTERY =
            BLOCK_ENTITIES.register("omni_battery", () -> BlockEntityType.Builder.of(
                    xiabis.modpack.toolbox.blockentity.OmniBatteryBlockEntity::new,
                    ModBlocks.OMNI_BATTERY.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OmniFluidTankBlockEntity>> OMNI_FLUID_TANK =
            BLOCK_ENTITIES.register("omni_fluid_tank", () -> BlockEntityType.Builder.of(
                    OmniFluidTankBlockEntity::new, ModBlocks.OMNI_FLUID_TANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReturnDimensionBlockEntity>> RETURN_DIMENSION =
            BLOCK_ENTITIES.register("return_dimension", () -> BlockEntityType.Builder.of(
                    ReturnDimensionBlockEntity::new, ModBlocks.RETURN_DIMENSION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<xiabis.modpack.toolbox.blockentity.OmniDiggerBlockEntity>> OMNI_DIGGER =
            BLOCK_ENTITIES.register("omni_digger", () -> BlockEntityType.Builder.of(
                    xiabis.modpack.toolbox.blockentity.OmniDiggerBlockEntity::new, ModBlocks.OMNI_DIGGER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OmniGreenhouseBlockEntity>> OMNI_GREENHOUSE =
            BLOCK_ENTITIES.register("omni_greenhouse", () -> BlockEntityType.Builder.of(
                    xiabis.modpack.toolbox.blockentity.OmniGreenhouseBlockEntity::new,
                    ModBlocks.OMNI_GREENHOUSE.get()).build(null));

    private ModBlockEntities() {
    }
}
