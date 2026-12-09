package xiabis.modpack.toolbox.compat.mekanism;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import xiabis.modpack.toolbox.registry.ModBlockEntities;

/** Loaded only after Mekanism has been detected. */
public final class NuclearFuelCapabilities {
    private NuclearFuelCapabilities() { }
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(ForgeCapabilities.ItemHandler.BLOCK, ModBlockEntities.NUCLEAR_FUEL.get(), (machine, side) -> machine.itemHandler(side));
        event.registerBlockEntity(ForgeCapabilities.FluidHandler.BLOCK, ModBlockEntities.NUCLEAR_FUEL.get(), (machine, side) -> machine.fluidHandler(side));
        event.registerBlockEntity(ForgeCapabilities.EnergyStorage.BLOCK, ModBlockEntities.NUCLEAR_FUEL.get(), (machine, side) -> machine.energyHandler(side));
        event.registerBlockEntity(mekanism.common.capabilities.ForgeCapabilities.CHEMICAL.block(), ModBlockEntities.NUCLEAR_FUEL.get(), (machine, side) -> machine.chemicalHandler(side));
    }
}
