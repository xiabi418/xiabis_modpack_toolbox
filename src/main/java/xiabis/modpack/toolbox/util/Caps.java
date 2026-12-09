package xiabis.modpack.toolbox.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;

/**
 * 1.20.1 capability lookup helper: capabilities are exposed per block entity through a
 * {@code LazyOptional}, and there is no level-wide lookup like the NeoForge build used.
 */
public final class Caps {
    private Caps() {
    }

    /** Same lookup with the NeoForge argument order, so call sites stay readable. */
    public static <T> T get(Level level, Capability<T> capability, BlockPos pos, Direction side) {
        return at(level, pos, capability, side);
    }

    public static <T> T at(Level level, BlockPos pos, Capability<T> capability, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity == null ? null : entity.getCapability(capability, side).orElse(null);
    }
}
