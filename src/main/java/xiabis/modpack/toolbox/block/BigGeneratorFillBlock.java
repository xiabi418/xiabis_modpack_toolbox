package xiabis.modpack.toolbox.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import xiabis.modpack.toolbox.blockentity.BigGeneratorFillBlockEntity;
import xiabis.modpack.toolbox.registry.ModBlockEntities;

/**
 * One of the 26 invisible cells that make up a 3x3x3 generator.
 *
 * <p>The cell is fully transparent, has no model, and does nothing on its own. It exists so the
 * structure occupies real space: it forwards right clicks to the core and, when broken, tells the
 * core to dismantle the whole machine.
 */
public class BigGeneratorFillBlock extends Block implements EntityBlock {
    /** Same facing as the core, so the structure can be validated from any cell. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public BigGeneratorFillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING,
                context.getHorizontalDirection().getOpposite());
    }

    /** Invisible: the core block renders the whole model. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BigGeneratorFillBlockEntity(pos, state);
    }

    /** A right click on any cell opens the core's GUI. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        BlockPos core = BigOmniGeneratorBlock.findCore(level, pos, state.getValue(FACING));
        if (core == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(core);
            if (blockEntity instanceof xiabis.modpack.toolbox.blockentity.BigOmniGeneratorBlockEntity generator
                    && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                // The menu is built for the core position, so pass the core, not the clicked cell.
                net.minecraftforge.network.NetworkHooks.openScreen(serverPlayer, generator, core);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Breaking any cell dismantles the whole machine and drops one generator item. */
    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BigOmniGeneratorBlock.dismantle(level, pos, state.getValue(FACING));
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    /** The fill cells must never drop themselves. */
    @Override
    public java.util.List<ItemStack> getDrops(BlockState state,
            net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        return java.util.List.of();
    }
}
