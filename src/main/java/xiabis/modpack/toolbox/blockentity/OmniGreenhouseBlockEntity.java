package xiabis.modpack.toolbox.blockentity;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.config.XmtConfig;
import xiabis.modpack.toolbox.menu.OmniGreenhouseMenu;
import xiabis.modpack.toolbox.registry.ModBlockEntities;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.util.GreenhouseFaceMode;
import xiabis.modpack.toolbox.util.GreenhouseRecipes;

/**
 * Grows a single seed or sapling: every cycle it drinks 1000 mB of water and 1000 FE and drops the
 * plant's harvest into the nine output slots.
 *
 * <p>Speed cards shave 0.1 s (2 ticks) off the one second cycle; once the cycle would drop below one
 * tick the remaining cards each add one extra harvest. Energy cards raise the energy buffer
 * linearly (64000 FE per card).</p>
 */
public class OmniGreenhouseBlockEntity extends BlockEntity implements MenuProvider {
    public static final int OUTPUT_SLOTS = 9;
    public static final int CARD_SLOTS = 2;
    public static final int CARD_LIMIT = 64;
    public static final int BASE_TANK = 640 * 1000;
    public static final int BASE_CAPACITY = 64_000;
    public static final int TICKS_PER_SPEED_CARD = 2;
    public static final int SPEED_CARDS_BEFORE_EXTRA = 10;
    /** How long a blocked machine waits before it checks the output slots again. */
    private static final int RETRY_TICKS = 10;

    private static final Predicate<FluidStack> WATER = stack -> stack.getFluid().is(FluidTags.WATER);

    private final ItemStackHandler seed = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return GreenhouseRecipes.isPlantable(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler outputs = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** The outside world may only pull harvests out of the greenhouse, never push items in. */
    private final IItemHandler outputsExtractOnly = new IItemHandler() {
        @Override
        public int getSlots() {
            return outputs.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return outputs.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return outputs.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return outputs.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    private final ItemStackHandler cards = new ItemStackHandler(CARD_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case 0 -> stack.is(ModItems.SPEED_CARD.get());
                case 1 -> stack.is(ModItems.ENERGY_CARD.get());
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return CARD_LIMIT;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final FluidTank tank = new FluidTank(BASE_TANK, WATER) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final IFluidHandler fillOnly = new IFluidHandler() {
        @Override
        public int getTanks() {
            return tank.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluidInTank(index);
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getTankCapacity(index);
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return tank.isFluidValid(index, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final GreenhouseEnergyStorage energy = new GreenhouseEnergyStorage();

    private final GreenhouseFaceMode[] faces = {
            GreenhouseFaceMode.OUTPUT_ITEMS,
            GreenhouseFaceMode.INPUT_ENERGY,
            GreenhouseFaceMode.INPUT_FLUID,
            GreenhouseFaceMode.INPUT_FLUID,
            GreenhouseFaceMode.INPUT_FLUID,
            GreenhouseFaceMode.INPUT_FLUID};

    private boolean activeInput = true;
    private boolean activeOutput = true;
    private int progress;
    /** Game tick before which a blocked cycle is not retried, so a full machine stays cheap. */
    private long retryAt;

    public OmniGreenhouseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OMNI_GREENHOUSE.get(), pos, state);
    }

    // ------------------------------------------------------------------ state

    public ItemStackHandler seedHandler() {
        return seed;
    }

    public ItemStackHandler outputHandler() {
        return outputs;
    }

    public ItemStackHandler cardHandler() {
        return cards;
    }

    public FluidTank tank() {
        return tank;
    }

    public GreenhouseEnergyStorage energyStorage() {
        return energy;
    }

    public GreenhouseFaceMode faceMode(Direction direction) {
        return faces[direction.get3DDataValue()];
    }

    public void setFaceMode(Direction direction, GreenhouseFaceMode mode) {
        if (faces[direction.get3DDataValue()] == mode) return;
        faces[direction.get3DDataValue()] = mode;
        if (level != null && !level.isClientSide()) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        setChanged();
    }

    public boolean activeInput() {
        return activeInput;
    }

    public void setActiveInput(boolean value) {
        activeInput = value;
        setChanged();
    }

    public boolean activeOutput() {
        return activeOutput;
    }

    public void setActiveOutput(boolean value) {
        activeOutput = value;
        setChanged();
    }

    public int progress() {
        return progress;
    }

    public int speedCards() {
        return cards.getStackInSlot(0).getCount();
    }

    public int energyCards() {
        return cards.getStackInSlot(1).getCount();
    }

    public int capacity() {
        return BASE_CAPACITY * (1 + energyCards());
    }

    /** Ticks between two harvests; never below one. */
    public int period() {
        return Math.max(1, XmtConfig.greenhousePeriodTicks() - TICKS_PER_SPEED_CARD * speedCards());
    }

    /** Extra harvests granted by the speed cards that no longer fit in the one second cycle. */
    public int extraHarvests() {
        return Math.max(0, speedCards() - SPEED_CARDS_BEFORE_EXTRA);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, OmniGreenhouseBlockEntity greenhouse) {
        greenhouse.tick(level, pos);
    }

    private void tick(Level level, BlockPos pos) {
        energy.setCapacity(capacity());

        if (activeInput) {
            pullFromNeighbours(level, pos);
        }

        if (!canRun()) {
            progress = 0;
            retryAt = 0L;
        } else if (progress < period()) {
            progress++;
        } else if (level.getGameTime() >= retryAt) {
            if (harvest(level, pos)) {
                progress = 0;
                retryAt = 0L;
            } else {
                retryAt = level.getGameTime() + RETRY_TICKS;
            }
        }

        if (activeOutput) {
            pushItems(level, pos);
        }
        setChanged();
    }

    private boolean canRun() {
        return !seed.getStackInSlot(0).isEmpty()
                && tank.getFluidAmount() >= XmtConfig.greenhouseWaterPerCycle()
                && tank.getFluid().getFluid().is(FluidTags.WATER)
                && energy.getEnergyStored() >= XmtConfig.greenhouseFePerCycle();
    }

    /**
     * Runs one cycle: rolls the harvest, makes sure it fits into the output slots and only then consumes the
     * energy and water. When the outputs are full the machine simply waits, so nothing is ever dropped on the
     * ground and no resources are wasted.
     *
     * @return true when a harvest happened
     */
    private boolean harvest(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        ItemStack seedStack = seed.getStackInSlot(0);
        if (seedStack.isEmpty()) {
            return false;
        }
        // Check the cheap, unambiguous full-output case before invoking any crop/loot logic.
        if (!hasAnyOutputSpace()) {
            return false;
        }
        int harvests = 1 + extraHarvests();
        List<ItemStack> harvested = new java.util.ArrayList<>();
        for (int harvest = 0; harvest < harvests; harvest++) {
            for (ItemStack stack : GreenhouseRecipes.produce(server, pos, seedStack, server.getRandom())) {
                if (!stack.isEmpty()) {
                    harvested.add(stack);
                }
            }
        }
        if (harvested.isEmpty() || !hasRoomFor(harvested)) {
            return false;
        }
        energy.extractInternal(XmtConfig.greenhouseFePerCycle());
        tank.drain(XmtConfig.greenhouseWaterPerCycle(), IFluidHandler.FluidAction.EXECUTE);
        for (ItemStack stack : harvested) {
            // hasRoomFor() already simulated the complete batch; this insert cannot spill into the world.
            ItemHandlerHelper.insertItemStacked(outputs, stack, false);
        }
        return true;
    }

    /** Fast path for the common blocked case: do not roll any drops when every slot is already full. */
    private boolean hasAnyOutputSpace() {
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            ItemStack stack = outputs.getStackInSlot(slot);
            if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }

    /** Checks that the whole harvest fits, by inserting into a copy of the output slots. */
    private boolean hasRoomFor(List<ItemStack> stacks) {
        ItemStackHandler preview = new ItemStackHandler(OUTPUT_SLOTS);
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            preview.setStackInSlot(slot, outputs.getStackInSlot(slot).copy());
        }
        for (ItemStack stack : stacks) {
            if (!ItemHandlerHelper.insertItemStacked(preview, stack.copy(), false).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void pullFromNeighbours(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            GreenhouseFaceMode mode = faceMode(direction);
            if (mode.acceptsFluid() && tank.getFluidAmount() < tank.getCapacity()) {
                IFluidHandler source = xiabis.modpack.toolbox.util.Caps.at(level, pos.relative(direction), ForgeCapabilities.FLUID_HANDLER, direction.getOpposite());
                if (source != null) {
                    MachineFluidTransfer.pull(source, tank, Fluids.WATER);
                }
            }
            if (mode.acceptsEnergy() && energy.getEnergyStored() < energy.getMaxEnergyStored()) {
                IEnergyStorage source = xiabis.modpack.toolbox.util.Caps.at(level, pos.relative(direction), ForgeCapabilities.ENERGY, direction.getOpposite());
                if (source != null) {
                    int amount = Math.min(energy.getMaxEnergyStored() - energy.getEnergyStored(), 100_000);
                    int extracted = source.extractEnergy(amount, true);
                    if (extracted > 0) {
                        int accepted = energy.receiveEnergy(extracted, true);
                        if (accepted > 0) {
                            energy.receiveEnergy(source.extractEnergy(accepted, false), false);
                        }
                    }
                }
            }
        }
    }

    private void pushItems(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            if (!faceMode(direction).outputsItems()) {
                continue;
            }
            IItemHandler target = xiabis.modpack.toolbox.util.Caps.at(level, pos.relative(direction), ForgeCapabilities.ITEM_HANDLER, direction.getOpposite());
            if (target == null) {
                continue;
            }
            for (int slot = 0; slot < outputs.getSlots(); slot++) {
                ItemStack stack = outputs.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                outputs.setStackInSlot(slot, remainder);
            }
        }
    }

    // ------------------------------------------------------------------ capabilities

    public IItemHandler itemHandler(Direction side) {
        if (side == null || faceMode(side).outputsItems()) {
            return outputsExtractOnly;
        }
        return null;
    }

    public IFluidHandler fluidHandler(Direction side) {
        if (side == null || faceMode(side).acceptsFluid()) {
            return fillOnly;
        }
        return null;
    }

    public net.minecraftforge.energy.IEnergyStorage energyHandler(Direction side) {
        if (side == null || faceMode(side).acceptsEnergy()) {
            return energy;
        }
        return null;
    }

    /** Drops everything the greenhouse holds; called when the block is broken. */
    public void dropContents(Level level, BlockPos pos) {
        for (int slot = 0; slot < seed.getSlots(); slot++) {
            Block.popResource(level, pos, seed.getStackInSlot(slot));
            seed.setStackInSlot(slot, ItemStack.EMPTY);
        }
        for (int slot = 0; slot < outputs.getSlots(); slot++) {
            Block.popResource(level, pos, outputs.getStackInSlot(slot));
            outputs.setStackInSlot(slot, ItemStack.EMPTY);
        }
        for (int slot = 0; slot < cards.getSlots(); slot++) {
            Block.popResource(level, pos, cards.getStackInSlot(slot));
            cards.setStackInSlot(slot, ItemStack.EMPTY);
        }
    }

    public Component getDisplayName() {
        return Component.translatable("block.xiabis_modpack_toolbox.omni_greenhouse");
    }

    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OmniGreenhouseMenu(id, inventory, this);
    }

    // ------------------------------------------------------------------ serialisation

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Seed", seed.serializeNBT());
        tag.put("Outputs", outputs.serializeNBT());
        tag.put("Cards", cards.serializeNBT());
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("Progress", progress);
        tag.putBoolean("ActiveInput", activeInput);
        tag.putBoolean("ActiveOutput", activeOutput);
        for (Direction direction : Direction.values()) {
            tag.putInt("Face" + direction.get3DDataValue(), faceMode(direction).ordinal());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Seed")) {
            seed.deserializeNBT(tag.getCompound("Seed"));
        }
        if (tag.contains("Outputs")) {
            outputs.deserializeNBT(tag.getCompound("Outputs"));
        }
        if (tag.contains("Cards")) {
            cards.deserializeNBT(tag.getCompound("Cards"));
        }
        if (tag.contains("Tank")) {
            tank.readFromNBT(tag.getCompound("Tank"));
        }
        energy.setStored(tag.getInt("Energy"));
        progress = tag.getInt("Progress");
        activeInput = !tag.contains("ActiveInput") || tag.getBoolean("ActiveInput");
        activeOutput = !tag.contains("ActiveOutput") || tag.getBoolean("ActiveOutput");
        for (Direction direction : Direction.values()) {
            if (tag.contains("Face" + direction.get3DDataValue())) {
                faces[direction.get3DDataValue()] =
                        GreenhouseFaceMode.byOrdinal(tag.getInt("Face" + direction.get3DDataValue()));
            }
        }
    }

    /** Energy buffer of the greenhouse: receive only, capacity follows the energy cards. */
    public static class GreenhouseEnergyStorage extends EnergyStorage {
        public GreenhouseEnergyStorage() {
            super(BASE_CAPACITY, BASE_CAPACITY, 0, 0);
        }

        public void setCapacity(int capacity) {
            this.capacity = Math.max(0, capacity);
            if (this.energy > this.capacity) {
                this.energy = this.capacity;
            }
        }

        public void setStored(int stored) {
            this.energy = net.minecraft.util.Mth.clamp(stored, 0, this.capacity);
        }

        public int insertInternal(int amount) {
            int accepted = Math.min(amount, this.capacity - this.energy);
            this.energy += accepted;
            return accepted;
        }

        public void extractInternal(int amount) {
            this.energy = Math.max(0, this.energy - amount);
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int accepted = Math.min(toReceive, this.capacity - this.energy);
            if (!simulate) {
                this.energy += accepted;
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, net.minecraft.core.Direction side) {
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER) {
            return LazyOptional.of(() -> itemHandler(side)).cast();
        }
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER) {
            return LazyOptional.of(() -> fluidHandler(side)).cast();
        }
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY) {
            return LazyOptional.of(() -> energyHandler(side)).cast();
        }
        return super.getCapability(capability, side);
    }
}
