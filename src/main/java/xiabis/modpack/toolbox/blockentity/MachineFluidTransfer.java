package xiabis.modpack.toolbox.blockentity;

import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;

final class MachineFluidTransfer {
    private MachineFluidTransfer() { }

    static void pull(IFluidHandler source, FluidTank target, Fluid fluid) {
        int space = target.getCapacity() - target.getFluidAmount();
        if (space <= 0) return;
        FluidStack offer = source.drain(new FluidStack(fluid, space), FluidAction.SIMULATE);
        if (offer.isEmpty() || offer.getFluid() != fluid) return;
        int accepted = target.fill(offer, FluidAction.SIMULATE);
        if (accepted > 0) {
            FluidStack drained = source.drain(xiabis.modpack.toolbox.util.Stacks.withAmount(offer, accepted), FluidAction.EXECUTE);
            target.fill(drained, FluidAction.EXECUTE);
        }
    }
}
