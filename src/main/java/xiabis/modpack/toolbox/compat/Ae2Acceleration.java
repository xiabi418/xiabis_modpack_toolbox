package xiabis.modpack.toolbox.compat;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.ModList;

/**
 * Time-wand support for AE2 machines.
 *
 * <p>AE2 does not drive its machines from a {@code BlockEntityTicker}. Each machine implements
 * {@code IGridTickable} and AE2's grid calls {@code tickingRequest(node, ticksSinceLastCall)}, so
 * re-running the block entity ticker does nothing. This class calls that method directly, which is
 * exactly what the grid would do, just more often.
 *
 * <p>Everything is reflective so AE2 stays an optional dependency.
 */
public final class Ae2Acceleration {
    private static final String GRID_TICKABLE = "appeng.api.networking.ticking.IGridTickable";
    private static final String AE_BASE_ENTITY_BLOCK = "appeng.blockentity.AEBaseBlockEntity";

    private static Class<?> gridTickableClass;
    private static Method tickingRequest;
    private static Method getMainNode;
    private static Method getNode;
    private static boolean resolved;

    /**
     * Advances an AE2 machine by {@code times} grid ticks.
     *
     * @return true when the block entity was an AE2 machine and was advanced
     */
    public static boolean accelerate(ServerLevel level, BlockPos pos, BlockEntity blockEntity, int times) {
        if (!resolve()) {
            return false;
        }
        if (!gridTickableClass.isInstance(blockEntity)) {
            return false;
        }
        try {
            Object node = nodeOf(blockEntity);
            // A machine that is not connected to a grid has no node; there is nothing to advance.
            if (node == null) {
                return false;
            }
            for (int i = 0; i < times; i++) {
                tickingRequest.invoke(blockEntity, node, 1);
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return false;
        }
    }

    /** True when the block entity is an AE2 grid tickable, i.e. the wand can speed it up. */
    public static boolean isAccelerable(BlockEntity blockEntity) {
        return resolve() && gridTickableClass.isInstance(blockEntity);
    }

    private static Object nodeOf(BlockEntity blockEntity) throws ReflectiveOperationException {
        // AEBaseBlockEntity exposes getMainNode(); IManagedGridNode hands out the IGridNode.
        if (getMainNode == null) {
            getMainNode = blockEntity.getClass().getMethod("getMainNode");
        }
        Object managed = getMainNode.invoke(blockEntity);
        if (managed == null) {
            return null;
        }
        if (getNode == null) {
            getNode = managed.getClass().getMethod("getNode");
        }
        return getNode.invoke(managed);
    }

    private static boolean resolve() {
        if (resolved) {
            return gridTickableClass != null;
        }
        resolved = true;
        if (!ModList.get().isLoaded("ae2")) {
            return false;
        }
        try {
            gridTickableClass = Class.forName(GRID_TICKABLE);
            tickingRequest = gridTickableClass.getMethod("tickingRequest",
                    Class.forName("appeng.api.networking.IGridNode"), int.class);
            Class.forName(AE_BASE_ENTITY_BLOCK);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            gridTickableClass = null;
            tickingRequest = null;
        }
        return gridTickableClass != null;
    }

    private Ae2Acceleration() {
    }
}
