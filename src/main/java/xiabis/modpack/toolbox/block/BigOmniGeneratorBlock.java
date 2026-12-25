package xiabis.modpack.toolbox.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import xiabis.modpack.toolbox.blockentity.BigOmniGeneratorBlockEntity;
import xiabis.modpack.toolbox.registry.ModBlockEntities;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModItems;

/**
 * The core of the 3x3x3 generator.
 *
 * <p>Placing it expands the structure: the core sits in the middle cell and the other 26 cells are
 * filled with {@link BigGeneratorFillBlock}. The model is drawn once, on the core, so the machine
 * looks like one big block while occupying 27 cells.
 *
 * <p>Facing is the direction the machine's front points to. The interface side is the opposite one:
 * with the default north facing, the three cells on the south face of the bottom layer are the
 * energy output, item input and fluid input, left to right when looking at that face.
 */
public class BigOmniGeneratorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Radius of the structure; 1 means 3x3x3. */
    public static final int RADIUS = 1;

    public BigOmniGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static final com.mojang.serialization.MapCodec<BigOmniGeneratorBlock> CODEC =
            simpleCodec(BigOmniGeneratorBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BigOmniGeneratorBlockEntity(pos, state);
    }

    /**
     * Placement expands the structure. The core goes in the middle cell, so the block the player
     * clicked becomes the centre and the other cells are checked and filled around it.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) {
            return;
        }
        Direction facing = state.getValue(FACING);
        // Validate the whole volume before touching it, so a failed placement changes nothing.
        if (!canExpand(level, pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (placer instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("block.xiabis_modpack_toolbox.big_omni_generator.no_space"), true);
                if (!player.getAbilities().instabuild) {
                    player.getInventory().add(new ItemStack(ModItems.BIG_OMNI_GENERATOR_ITEM.get()));
                }
            }
            return;
        }
        for (BlockPos cell : BlockPos.betweenClosed(minCell(pos), maxCell(pos))) {
            if (cell.equals(pos)) {
                continue;
            }
            // Never overwrite solid ground under the machine.
            if (!level.getBlockState(cell).canBeReplaced()) {
                continue;
            }
            level.setBlock(cell, ModBlocks.BIG_GENERATOR_FILL.get().defaultBlockState()
                    .setValue(BigGeneratorFillBlock.FACING, facing), Block.UPDATE_ALL);
        }
        // The core owns the face configuration; apply it once the structure exists.
        if (level.getBlockEntity(pos) instanceof BigOmniGeneratorBlockEntity generator) {
            generator.applyFacingLayout();
        }
    }

    /** True when every cell of the 3x3x3 volume is replaceable and inside loaded chunks. */
    /** Lowest corner of the structure; the core is the centre cell, matching the model. */
    public static BlockPos minCell(BlockPos core) {
        return core.offset(-RADIUS, -RADIUS, -RADIUS);
    }

    /** Highest corner of the structure. */
    public static BlockPos maxCell(BlockPos core) {
        return core.offset(RADIUS, RADIUS, RADIUS);
    }

    public static boolean canExpand(Level level, BlockPos core) {
        for (BlockPos cell : BlockPos.betweenClosed(minCell(core), maxCell(core))) {
            if (cell.equals(core)) {
                continue;
            }
            if (!level.isLoaded(cell)) {
                return false;
            }
            // The bottom layer may sit inside the ground: the machine rests on the clicked block and
            // that layer is simply not part of the visible structure.
            if (cell.getY() == core.getY() - RADIUS && !level.getBlockState(cell).canBeReplaced()) {
                continue;
            }
            BlockState state = level.getBlockState(cell);
            if (!state.canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    /** Finds the core from any cell of the structure, or null when the structure is incomplete. */
    public static BlockPos findCore(Level level, BlockPos cell, Direction facing) {
        // The core is the cell whose neighbours include the fill block; a scan of the 3x3x3 volume
        // around the clicked cell is enough because the structure is small.
        for (BlockPos candidate : BlockPos.betweenClosed(cell.offset(-RADIUS, -RADIUS, -RADIUS),
                cell.offset(RADIUS, RADIUS, RADIUS))) {
            if (level.getBlockState(candidate).is(ModBlocks.BIG_OMNI_GENERATOR.get())) {
                return candidate.immutable();
            }
        }
        return null;
    }

    /** Removes the whole structure and drops one generator item. */
    public static void dismantle(Level level, BlockPos cell, Direction facing) {
        BlockPos core = findCore(level, cell, facing);
        if (core == null) {
            return;
        }
        for (BlockPos target : BlockPos.betweenClosed(minCell(core), maxCell(core))) {
            BlockState state = level.getBlockState(target);
            if (state.is(ModBlocks.BIG_GENERATOR_FILL.get())) {
                level.setBlock(target, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        level.setBlock(core, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        Block.popResource(level, core, new ItemStack(ModItems.BIG_OMNI_GENERATOR_ITEM.get()));
    }

    /** Breaking the core also removes the fill cells. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            dismantle(level, pos, state.getValue(FACING));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof BigOmniGeneratorBlockEntity generator
                    && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // openMenu without a data writer leaves the client constructor with a null buffer.
                serverPlayer.openMenu(generator, buf -> buf.writeBlockPos(pos));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }


    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.BIG_OMNI_GENERATOR.get(),
                BigOmniGeneratorBlockEntity::serverTick);
    }
}
