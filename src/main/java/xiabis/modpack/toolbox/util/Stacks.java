package xiabis.modpack.toolbox.util;

import net.minecraftforge.fluids.FluidStack;

/** 1.20.1 stacks mutate their amount, so copying is the caller's job. */
public final class Stacks {
    private Stacks() {
    }

    public static FluidStack withAmount(FluidStack stack, int amount) {
        FluidStack copy = stack.copy();
        copy.setAmount(amount);
        return copy;
    }
}
