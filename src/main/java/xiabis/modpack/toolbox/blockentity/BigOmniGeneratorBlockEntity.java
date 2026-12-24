package xiabis.modpack.toolbox.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import xiabis.modpack.toolbox.config.XmtConfig;
import xiabis.modpack.toolbox.registry.ModBlockEntities;
import xiabis.modpack.toolbox.util.GeneratorFaceMode;

/**
 * The 3x3x3 generator. It reuses the whole small-generator pipeline (fuel slots, lava tank, cards,
 * energy types, GUI) and only scales the numbers and the face roles.
 *
 * <p>Numbers are one hundred times the small generator: 409 600 FE/tick and 1 024 000 FE of buffer
 * before cards. Card bonuses stay linear, so a fully upgraded machine still multiplies on top.
 */
public class BigOmniGeneratorBlockEntity extends OmniGeneratorBlockEntity {
    /** 100x the small generator's 10 240 FE buffer. */
    public static final int BIG_CAPACITY = BASE_CAPACITY * 100;
    /** 100x the small generator's 4 096 FE/tick. */
    public static final int BIG_RATE = 4096 * 100;
    /** 100x the small generator's 1 024 000 mB lava tank. */
    public static final int BIG_TANK = TANK_CAPACITY * 100;

    public BigOmniGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BIG_OMNI_GENERATOR.get(), pos, state);
    }

    /** The 3x3x3 structure pauses whenever any of its cells is in an unloaded chunk. */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos,
            BlockState state, BigOmniGeneratorBlockEntity generator) {
        if (!level.isLoaded(pos)) {
            return;
        }
        for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (!level.isLoaded(cell)) {
                // An incomplete structure must not burn fuel or push energy.
                return;
            }
        }
        OmniGeneratorBlockEntity.serverTick(level, pos, state, generator);
    }

    @Override
    public int capacity() {
        return (int) Math.min(Integer.MAX_VALUE, (long) BIG_CAPACITY * (1L + cacheCards()));
    }

    @Override
    public int generation() {
        // The configured rate is the small generator's value; scale it by 100.
        return (int) Math.min(Integer.MAX_VALUE, (long) XmtConfig.generatorRate() * 100L * (1L + speedCards()));
    }

    @Override
    protected int tankCapacity() {
        return BIG_TANK;
    }

    /**
     * The machine exposes its three interfaces on the face opposite its facing.
     *
     * <p>Looking at that face from outside, the bottom row is energy output, item input and fluid
     * input. The whole face therefore accepts items and fluid and pushes energy, which is the only
     * way to serve three different roles on one plane; each pipe simply connects to the cell that
     * matches its type.
     */
    public void applyFacingLayout() {
        Direction facing = getBlockState().getValue(
                xiabis.modpack.toolbox.block.BigOmniGeneratorBlock.FACING);
        Direction interfaceSide = facing.getOpposite();
        for (Direction side : Direction.values()) {
            setFaceMode(side, side == interfaceSide
                    ? GeneratorFaceMode.BOTH
                    : GeneratorFaceMode.OUTPUT_ENERGY);
        }
    }

}
