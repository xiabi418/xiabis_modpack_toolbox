package xiabis.modpack.toolbox.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import xiabis.modpack.toolbox.block.BigOmniGeneratorBlock;
import xiabis.modpack.toolbox.registry.ModBlockEntities;

/**
 * Marker block entity for one of the 26 fill cells.
 *
 * <p>It holds no data and never ticks. Its only job is to expose the core's capabilities on its own
 * cell, so pipes and cables can connect to the three interface cells of the structure rather than
 * only to the middle one.
 */
public class BigGeneratorFillBlockEntity extends BlockEntity {
    public BigGeneratorFillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BIG_GENERATOR_FILL.get(), pos, state);
    }

    /** The core that owns this cell, or null when the structure is incomplete. */
    public BigOmniGeneratorBlockEntity core() {
        if (getLevel() == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(
                xiabis.modpack.toolbox.block.BigGeneratorFillBlock.FACING);
        BlockPos core = BigOmniGeneratorBlock.findCore(getLevel(), getBlockPos(), facing);
        if (core == null) {
            return null;
        }
        return getLevel().getBlockEntity(core) instanceof BigOmniGeneratorBlockEntity found ? found : null;
    }
}
