package xiabis.modpack.toolbox.blockentity;

import com.mojang.authlib.GameProfile;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.event.level.BlockEvent;
import xiabis.modpack.toolbox.menu.OmniDiggerMenu;
import xiabis.modpack.toolbox.registry.ModBlockEntities;

public final class OmniDiggerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 100_000;
    private static final int FE_PER_ORE = 1_000;
    private static final int CHUNK_RADIUS = 5;
    private static final int CHUNKS_PER_SIDE = 2 * CHUNK_RADIUS + 1;
    private static final int CHUNK_COUNT = CHUNKS_PER_SIDE * CHUNKS_PER_SIDE;
    private static final int CENTER_CHUNK = CHUNK_COUNT / 2;
    private static final int CHUNK_WIDTH = SectionPos.SECTION_SIZE;
    private static final int CELLS_PER_LAYER = CHUNK_WIDTH * CHUNK_WIDTH;
    private final Buffer energy = new Buffer();
    // A handler may accept only part of a loot batch. Persist the rest across saves.
    private final ArrayDeque<ItemStack> pending = new ArrayDeque<>();
    private final int[] chunkCursors = new int[CHUNK_COUNT];
    private boolean enabled;
    private boolean silk;
    private int status;
    private UUID owner;
    private String ownerName = "";

    public OmniDiggerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OMNI_DIGGER.get(), pos, state);
    }

    public EnergyStorage energyStorage() { return energy; }

    public void setOwner(Player player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
    }

    public void toggleMode() { silk = !silk; setChanged(); }
    public void toggleEnabled() { enabled = !enabled; setChanged(); }

    public int menuValue(int index) {
        int bottom = level == null ? 0 : level.getMinBuildHeight();
        int cellsPerChunk = Math.max(1, cells(bottom));
        return switch (index) {
            case 0 -> energy.getEnergyStored() & 0xffff;
            case 1 -> energy.getEnergyStored() >>> 16;
            case 2 -> status;
            case 3 -> Math.max(bottom, worldPosition.getY() - earliestCursor(cellsPerChunk) / CELLS_PER_LAYER);
            case 4 -> bottom;
            case 5 -> progress(cellsPerChunk);
            case 6 -> silk ? 1 : 0;
            case 7 -> enabled ? 1 : 0;
            default -> 0;
        };
    }

    private int cells(int bottom) {
        return (worldPosition.getY() - bottom + 1) * CELLS_PER_LAYER;
    }

    private int earliestCursor(int cellsPerChunk) {
        int earliest = cellsPerChunk;
        for (int cursor : chunkCursors) {
            earliest = Math.min(earliest, cursor);
        }
        return earliest;
    }

    private int progress(int cellsPerChunk) {
        long checked = 0;
        for (int cursor : chunkCursors) {
            checked += Math.min(cellsPerChunk, cursor);
        }
        return (int) (100 * checked / ((long) cellsPerChunk * CHUNK_COUNT));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OmniDiggerBlockEntity digger) {
        if (level instanceof ServerLevel server && server.getGameTime() % 4 == 0) digger.work(server, pos);
    }

    private void work(ServerLevel level, BlockPos pos) {
        if (!enabled) { status = 0; return; }
        int cellsPerChunk = cells(level.getMinBuildHeight());
        boolean complete = earliestCursor(cellsPerChunk) == cellsPerChunk;
        if (pending.isEmpty() && complete) { status = 4; return; }
        IItemHandler output = xiabis.modpack.toolbox.util.Caps.at(level, pos.above(), ForgeCapabilities.ITEM_HANDLER, Direction.DOWN);
        if (output == null || !flush(output)) { status = 2; return; }
        if (complete) { status = 4; return; }
        if (energy.getEnergyStored() < FE_PER_ORE) { status = 3; return; }

        int minChunkX = SectionPos.blockToSectionCoord(pos.getX()) - CHUNK_RADIUS;
        int minChunkZ = SectionPos.blockToSectionCoord(pos.getZ()) - CHUNK_RADIUS;
        LevelChunk scanChunk = null;
        int scanIndex = -1;
        int start = cellsPerChunk;
        // Choose the shallowest unfinished loaded chunk, with the center first on ties.
        for (int i = 0; i < CHUNK_COUNT; i++) {
            int index = (CENTER_CHUNK + i) % CHUNK_COUNT;
            if (chunkCursors[index] >= start) continue;
            LevelChunk candidate = level.getChunkSource().getChunkNow(
                    minChunkX + index % CHUNKS_PER_SIDE, minChunkZ + index / CHUNKS_PER_SIDE);
            if (candidate != null) {
                scanChunk = candidate;
                scanIndex = index;
                start = chunkCursors[index];
                if (start == 0) break;
            }
        }
        if (scanChunk == null) {
            status = 5;
            return;
        }

        var actor = owner == null ? FakePlayerFactory.getMinecraft(level)
                : FakePlayerFactory.get(level, new GameProfile(owner, ownerName));
        int y = pos.getY() - start / CELLS_PER_LAYER;
        int end = (start / CELLS_PER_LAYER + 1) * CELLS_PER_LAYER;
        int minX = scanChunk.getPos().getMinBlockX();
        int minZ = scanChunk.getPos().getMinBlockZ();
        status = 1;
        // Work on at most one chunk layer and mine at most one ore per update.
        int cursor = start;
        while (cursor < end) {
            int cell = cursor % CELLS_PER_LAYER;
            BlockPos target = new BlockPos(minX + cell % CHUNK_WIDTH, y, minZ + cell / CHUNK_WIDTH);
            BlockState ore = scanChunk.getBlockState(target);
            if (!isOre(ore) || ore.getDestroySpeed(level, target) < 0
                    || !level.mayInteract(actor, target)) {
                cursor++;
                continue;
            }
            if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, target, ore, actor))) {
                cursor++;
                continue;
            }
            ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
            tool.enchant(silk ? Enchantments.SILK_TOUCH : Enchantments.BLOCK_FORTUNE, silk ? 1 : 15);
            var drops = Block.getDrops(ore, level, target, level.getBlockEntity(target), actor, tool);
            // Check each output type before removing the ore. Execution may still partially accept a batch.
            if (!drops.isEmpty() && drops.stream().anyMatch(stack -> !stack.isEmpty()
                    && ItemHandlerHelper.insertItemStacked(output, stack.copy(), true).getCount() == stack.getCount())) {
                status = 2;
                break;
            }
            if (level.getBlockState(target) != ore || !level.setBlock(target, ore.getFluidState().createLegacyBlock(), Block.UPDATE_ALL)) break;
            energy.spend();
            cursor++;
            drops.stream().filter(stack -> !stack.isEmpty()).forEach(pending::add);
            if (!flush(output)) status = 2;
            break;
        }
        if (cursor != start) {
            chunkCursors[scanIndex] = cursor;
            setChanged();
        }
    }

    private boolean flush(IItemHandler output) {
        while (!pending.isEmpty()) {
            ItemStack stack = pending.peek();
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(output, stack.copy(), false);
            if (remainder.getCount() == stack.getCount()) return false;
            pending.remove();
            if (!remainder.isEmpty()) pending.addFirst(remainder);
            setChanged();
        }
        return true;
    }

    public void dropContents(Level level, BlockPos pos) {
        for (ItemStack stack : pending) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        pending.clear();
    }

    @Override public Component getDisplayName() { return Component.translatable("block.xiabis_modpack_toolbox.omni_digger"); }
    @Override public OmniDiggerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OmniDiggerMenu(id, inventory, worldPosition, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putIntArray("ChunkCursors", chunkCursors.clone());
        tag.putBoolean("Enabled", enabled);
        tag.putBoolean("Silk", silk);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
        var drops = new ListTag();
        for (ItemStack stack : pending) drops.add(stack.save(new CompoundTag()));
        tag.put("Pending", drops);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.restore(tag.getInt("Energy"));
        Arrays.fill(chunkCursors, 0);
        if (tag.contains("ChunkCursors", Tag.TAG_INT_ARRAY)) {
            int[] saved = tag.getIntArray("ChunkCursors");
            if (saved.length == CHUNK_COUNT) {
                for (int index = 0; index < CHUNK_COUNT; index++) {
                    chunkCursors[index] = Math.max(0, saved[index]);
                }
            }
        } else {
            // The single-chunk scan used the same cell order, entirely in the center chunk.
            chunkCursors[CENTER_CHUNK] = Math.max(0, tag.getInt("Cursor"));
        }
        enabled = tag.getBoolean("Enabled");
        silk = tag.getBoolean("Silk");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        pending.clear();
        for (Tag drop : tag.getList("Pending", Tag.TAG_COMPOUND)) {
            ItemStack item = ItemStack.of((CompoundTag) drop);
            if (!item.isEmpty()) pending.add(item);
        }
    }

    private final class Buffer extends EnergyStorage {
        Buffer() { super(CAPACITY, CAPACITY, 0); }
        @Override public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0) setChanged();
            return received;
        }
        void spend() { energy -= FE_PER_ORE; }
        void restore(int stored) { energy = net.minecraft.util.Mth.clamp(stored, 0, CAPACITY); }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, net.minecraft.core.Direction side) {
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY
                && side != net.minecraft.core.Direction.UP) {
            return LazyOptional.of(this::energyStorage).cast();
        }
        return super.getCapability(capability, side);
    }

    /**
     * Ores the digger may harvest.
     *
     * <p>The {@code #forge:ores} tag is the primary source, but plenty of mods never populate it and
     * only register their ores through the vanilla tool-tier tags. Those blocks still need a tool to
     * drop, which is exactly the ore contract, so accept them too. Plain stone is unaffected because
     * it carries no tier requirement.
     */
    private static boolean isOre(BlockState state) {
        return state.is(Tags.Blocks.ORES)
                || state.is(BlockTags.NEEDS_STONE_TOOL)
                || state.is(BlockTags.NEEDS_IRON_TOOL)
                || state.is(BlockTags.NEEDS_DIAMOND_TOOL)
                || state.is(net.minecraftforge.common.Tags.Blocks.NEEDS_NETHERITE_TOOL);
    }
}
