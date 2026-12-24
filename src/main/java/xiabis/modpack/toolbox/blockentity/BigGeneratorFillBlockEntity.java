package xiabis.modpack.toolbox.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import xiabis.modpack.toolbox.block.BigOmniGeneratorBlock;
import xiabis.modpack.toolbox.registry.ModBlockEntities;

/**
 * Marker block entity for one of the 26 fill cells.
 *
 * <p>It holds no data and never ticks. Its only job is to forward capability queries to the core so
 * the three interface cells of the structure expose the right handlers on their outer face, which is
 * what pipes and cables connect to.
 */
public class BigGeneratorFillBlockEntity extends BlockEntity {
    public BigGeneratorFillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BIG_GENERATOR_FILL.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        BlockEntity core = core();
        if (core != null) {
            // The core answers for the whole structure; the side is kept so it can decide the role.
            LazyOptional<T> result = core.getCapability(capability, side);
            if (result.isPresent()) {
                return result;
            }
        }
        return super.getCapability(capability, side);
    }

    private BlockEntity core() {
        Direction facing = getBlockState().getValue(BigGeneratorFillBlockAccess.FACING);
        BlockPos core = BigOmniGeneratorBlock.findCore(getLevel(), getBlockPos(), facing);
        return core == null ? null : getLevel().getBlockEntity(core);
    }

    /** Small helper so this class does not depend on the block class' state type directly. */
    private static final class BigGeneratorFillBlockAccess {
        static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
                xiabis.modpack.toolbox.block.BigGeneratorFillBlock.FACING;
    }
}
