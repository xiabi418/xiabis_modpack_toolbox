package xiabis.modpack.toolbox.blockentity;

import java.util.Objects;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalTankBuilder;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.api.chemical.gas.IGasTank;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import xiabis.modpack.toolbox.compat.mekanism.FuelBenchmark;
import xiabis.modpack.toolbox.crafting.NuclearFuelRecipe;
import xiabis.modpack.toolbox.fuel.BulkFuelInventory;
import xiabis.modpack.toolbox.fuel.FuelBatchCosts;
import xiabis.modpack.toolbox.fuel.FuelFaceMode;
import xiabis.modpack.toolbox.fuel.FuelFeed;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.fuel.FuelProduction;
import xiabis.modpack.toolbox.menu.NuclearFuelMenu;
import xiabis.modpack.toolbox.registry.ModBlockEntities;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.registry.ModRecipes;

/** Atomic fuel batches. Tanks contain feedstock or finished fuel, never intermediate products. */
public final class NuclearFuelBlockEntity extends BlockEntity implements MenuProvider {
    public static final int TANK_CAPACITY = 1_024_000;
    public static final long ENERGY_CAPACITY = 1_000_000_000L;
    public static final String[] CHEMICAL_INPUTS = { "mekanism:hydrofluoric_acid", "mekanism:osmium", "mekanism:oxygen" };
    private final BulkFuelInventory materials = new BulkFuelInventory(this::setChanged);
    private final ItemStackHandler upgrades = new ItemStackHandler(3) {
        @Override public int getSlotLimit(int slot) { return slot == 0 ? 8 : slot == 1 ? 1 : 64; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 2 ? stack.is(ModItems.ENERGY_CARD.get()) : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
                    .equals(slot == 0 ? "mekanism:upgrade_chemical" : "mekanism_extras:upgrade_ionic_membrane");
        }
        @Override protected void onContentsChanged(int slot) { invalidatePlan = true; setChanged(); }
    };
    private final IItemHandler combinedItems = new CombinedInvWrapper(materials, upgrades);
    private final FluidTank water = new FluidTank(TANK_CAPACITY, stack -> stack.getFluid().is(net.minecraft.tags.FluidTags.WATER)) {
        @Override protected void onContentsChanged() { setChanged(); }
    };
    private final IGasTank[] chemicals = new IGasTank[3];
    private final IGasTank[] fuels = new IGasTank[4];
    private final FluidTank[] liquidFuels = new FluidTank[2];
    private final FuelFaceMode[] faces = { FuelFaceMode.OUTPUT_ALL, FuelFaceMode.INPUT_ITEMS, FuelFaceMode.DISABLED,
            FuelFaceMode.INPUT_ENERGY, FuelFaceMode.INPUT_FLUID, FuelFaceMode.INPUT_CHEMICAL };
    private final FuelEnergy energy = new FuelEnergy();
    private FuelMode mode = FuelMode.FISSILE;
    private FuelFeed feed = FuelFeed.RAW;
    private boolean liquid;
    private boolean activeInput = true;
    private boolean activeOutput = true;
    private boolean enabled = true;
    private long progress;
    private int productionRate = FuelProduction.DEFAULT_RATE;
    private FuelProduction.Schedule production;
    private final long[] recentProduction = new long[20];
    private int productionSample;
    private long recentOutput;
    private int status = 3;
    private NuclearFuelRecipe recipe;
    private FuelBatchCosts.Plan plan;
    private boolean invalidatePlan = true;
    private long nextPlanCheck;
    private boolean restoredState;
    private String restoredFingerprint = "";
    private final int[] itemPullCursor = new int[6];

    public NuclearFuelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NUCLEAR_FUEL.get(), pos, state);
        for (int slot = 0; slot < chemicals.length; slot++) {
            int index = slot;
            chemicals[slot] = ChemicalTankBuilder.GAS.input(TANK_CAPACITY,
                    gas -> gas.getRegistryName().toString().equals(CHEMICAL_INPUTS[index]), this::setChanged);
        }
        for (int slot = 0; slot < fuels.length; slot++) fuels[slot] = ChemicalTankBuilder.GAS.output(TANK_CAPACITY, this::setChanged);
        for (int slot = 0; slot < liquidFuels.length; slot++) {
            int index = slot;
            liquidFuels[slot] = new FluidTank(TANK_CAPACITY, stack -> BuiltInRegistries.FLUID.getKey(stack.getFluid()).toString()
                    .equals(index == 0 ? FuelMode.RICH_NAQUADAH.chemical() : FuelMode.RICH_URANIUM.chemical())) {
                @Override protected void onContentsChanged() { setChanged(); }
            };
        }
    }
    public BulkFuelInventory materials() { return materials; }
    public ItemStackHandler upgrades() { return upgrades; }
    public FluidTank water() { return water; }
    public IGasTank chemicalInput(int index) { return chemicals[index]; }
    public IGasTank fuelTank(FuelMode selected) { return fuels[selected.ordinal()]; }
    public FluidTank liquidFuel(FuelMode selected) { return liquidFuels[selected == FuelMode.RICH_NAQUADAH ? 0 : 1]; }
    public FuelEnergy energy() { return energy; }
    public FuelMode mode() { return mode; }
    public FuelFeed feed() { return feed; }
    public boolean liquid() { return liquid && mode.supportsLiquid(); }
    public boolean activeInput() { return activeInput; }
    public boolean activeOutput() { return activeOutput; }
    public boolean enabled() { return enabled; }
    public int productionRate() { return productionRate; }
    public FuelProduction.Schedule production() { refreshPlan(); return production; }
    public void setProductionRate(int value) {
        int clamped = FuelProduction.clampRate(value);
        if (productionRate != clamped) {
            productionRate = clamped;
            if (recipe != null) production = FuelProduction.schedule(clamped, recipe.output(), recipe.timeScale());
            setChanged();
        }
    }
    public FuelFaceMode face(Direction side) { return faces[side.get3DDataValue()]; }
    public void setMode(FuelMode value) { if (mode != value) { mode = value; changedSelection(); } }
    public void setFeed(FuelFeed value) { if (feed != value) { feed = value; changedSelection(); } }
    public void setLiquid(boolean value) { if (liquid != value) { liquid = value; changedSelection(); } }
    public void setEnabled(boolean value) { enabled = value; setChanged(); }
    public void setActiveInput(boolean value) { activeInput = value; setChanged(); }
    public void setActiveOutput(boolean value) { activeOutput = value; setChanged(); }
    public void setFace(Direction side, FuelFaceMode value) {
        faces[side.get3DDataValue()] = value;
        if (level != null) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        setChanged();
    }
    private void changedSelection() {
        progress = 0;
        java.util.Arrays.fill(recentProduction, 0); recentOutput = 0;
        invalidatePlan = true;
        if (level != null) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        setChanged();
    }
    public static void serverTick(Level level, BlockPos pos, BlockState state, NuclearFuelBlockEntity machine) { machine.tick(); }
    private void tick() {
        refreshPlan();
        if (activeOutput) pushFuel();
        if (activeInput) pullInputs();
        status = checkBatch();
        long produced = 0;
        if (status == 0) {
            progress += production.perTick();
            while (progress >= production.perBatch()) {
                commitBatch();
                produced += recipe.output();
                progress -= production.perBatch();
                status = checkBatch();
                if (status != 0) {
                    // Retain fractional progress; unfulfilled whole batches never become a backlog.
                    progress %= production.perBatch();
                    break;
                }
            }
            setChanged();
        }
        recentOutput += produced - recentProduction[productionSample];
        recentProduction[productionSample] = produced;
        productionSample = (productionSample + 1) % recentProduction.length;
    }
    private void commitBatch() {
        // All stores are owned by this BE; no external callbacks occur between validation and commit.
        for (int slot = 0; slot < 5; slot++) materials.consume(slot, plan.material(slot));
        for (int slot = 0; slot < 3; slot++) chemicals[slot].shrinkStack(plan.chemical(slot), Action.EXECUTE);
        water.drain(plan.water(), IFluidHandler.FluidAction.EXECUTE);
        energy.stored -= plan.energy();
        if (liquid()) liquidFuel(mode).fill(liquidStack(mode, recipe.output()), IFluidHandler.FluidAction.EXECUTE);
        else fuels[mode.ordinal()].insert(chemicalStack(mode.chemical(), recipe.output()), Action.EXECUTE, AutomationType.INTERNAL);
    }
    public void refreshPlan() {
        if (level == null || level.isClientSide() || (!invalidatePlan && level.getGameTime() < nextPlanCheck)) return;
        invalidatePlan = false;
        nextPlanCheck = level.getGameTime() + 20;
        // 1.20.1 hands out plain recipes, not RecipeHolder instances.
        NuclearFuelRecipe found = level.getRecipeManager().getAllRecipesFor(ModRecipes.NUCLEAR_FUEL_TYPE.get()).stream()
                .filter(recipe -> recipe.mode() == mode && recipe.feed() == feed)
                .sorted(java.util.Comparator.comparing(recipe -> recipe.getId().toString())).findFirst().orElse(null);
        FuelBatchCosts.Plan costs = null;
        if (found != null) try {
            costs = FuelBatchCosts.calculate(mode, feed, found.uranium(), found.naquadah(), found.output(), upgrades.getStackInSlot(0).getCount(),
                    liquid(), found.energyScale(), found.timeScale(), FuelBenchmark.read());
        } catch (ArithmeticException | IllegalArgumentException error) { status = 13; }
        if (restoredState) {
            progress = costs != null && fingerprint(found, costs).equals(restoredFingerprint)
                    ? Math.min(progress, FuelProduction.schedule(productionRate, found.output(), found.timeScale()).perBatch() - 1) : 0;
            restoredState = false;
        } else if (!Objects.equals(recipe, found) || !Objects.equals(plan, costs)) { progress = 0; setChanged(); }
        recipe = found;
        plan = costs;
        production = found == null || costs == null ? null : FuelProduction.schedule(productionRate, found.output(), found.timeScale());
    }
    public int checkBatch() {
        if (!enabled) return 1;
        if (chemicalStack(mode.chemical(), 1).isEmpty() || (liquid() && liquidStack(mode, 1).isEmpty())) return 2;
        if (recipe == null) return 3;
        if (plan == null) return 13;
        if (mode.supportsLiquid() && upgrades.getStackInSlot(1).isEmpty()) return 5;
        for (int slot = 0; slot < 5; slot++) {
            if (plan.material(slot) > BulkFuelInventory.CAPACITY) return 12;
            if (materials.count(slot) < plan.material(slot)) return 20 + slot;
        }
        if (plan.water() > TANK_CAPACITY || plan.energy() > energy.capacity()) return 12;
        for (int slot = 0; slot < 3; slot++) if (plan.chemical(slot) > TANK_CAPACITY) return 12;
        if (water.getFluidAmount() < plan.water()) return 6;
        for (int slot = 0; slot < 3; slot++) if (chemicals[slot].getStored() < plan.chemical(slot)) return 7 + slot;
        if (energy.stored < plan.energy()) return 10;
        long stored = liquid() ? liquidFuel(mode).getFluidAmount() : fuels[mode.ordinal()].getStored();
        if (stored + recipe.output() > TANK_CAPACITY) return 11;
        return 0;
    }
    private void pullInputs() {
        if (level == null) return;
        for (Direction side : Direction.values()) {
            BlockPos neighbour = worldPosition.relative(side);
            Direction opposite = side.getOpposite();
            FuelFaceMode face = face(side);
            if (face.items()) {
                IItemHandler source = xiabis.modpack.toolbox.util.Caps.get(level, net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER, neighbour, opposite);
                if (source != null && source.getSlots() > 0) for (int scanned = 0; scanned < Math.min(32, source.getSlots()); scanned++) {
                    int slot = Math.floorMod(itemPullCursor[side.get3DDataValue()]++, source.getSlots());
                    ItemStack offer = source.extractItem(slot, 64, true);
                    if (offer.isEmpty()) continue;
                    int accepted = offer.getCount() - ItemHandlerHelper.insertItemStacked(combinedItems, offer, true).getCount();
                    if (accepted > 0) ItemHandlerHelper.insertItemStacked(combinedItems, source.extractItem(slot, accepted, false), false);
                }
            }
            if (face.fluid()) {
                IFluidHandler source = xiabis.modpack.toolbox.util.Caps.get(level, net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, neighbour, opposite);
                if (source != null) MachineFluidTransfer.pull(source, water, net.minecraft.world.level.material.Fluids.WATER);
            }
            if (face.chemical()) {
                IGasHandler source = xiabis.modpack.toolbox.util.Caps.get(level, mekanism.common.capabilities.Capabilities.GAS_HANDLER, neighbour, opposite);
                if (source != null) for (int index = 0; index < 3; index++) {
                    long amount = Math.min(chemicals[index].getNeeded(), 100_000);
                    if (amount <= 0) continue;
                    GasStack offer = source.extractChemical(chemicalStack(CHEMICAL_INPUTS[index], amount), Action.SIMULATE);
                    long accepted = offer.getAmount() - chemicals[index].insert(offer, Action.SIMULATE, AutomationType.INTERNAL).getAmount();
                    if (accepted > 0) chemicals[index].insert(source.extractChemical(amount(offer, accepted), Action.EXECUTE), Action.EXECUTE, AutomationType.INTERNAL);
                }
            }
            if (face.energy() && energy.stored < energy.capacity()) {
                IEnergyStorage source = xiabis.modpack.toolbox.util.Caps.get(level, net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY, neighbour, opposite);
                if (source != null) {
                    int available = source.extractEnergy((int) Math.min(1_000_000, energy.capacity() - energy.stored), true);
                    if (available > 0) energy.receiveEnergy(source.extractEnergy(available, false), false);
                }
            }
        }
    }
    private void pushFuel() {
        if (level == null) return;
        for (Direction side : Direction.values()) {
            if (liquid() && face(side).fluidOutput()) {
                IFluidHandler target = xiabis.modpack.toolbox.util.Caps.get(level, net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER,
                        worldPosition.relative(side), side.getOpposite());
                if (target != null) {
                    FluidStack offer = liquidFuel(mode).drain(100_000, IFluidHandler.FluidAction.SIMULATE);
                    int accepted = target.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                    if (accepted > 0) {
                        int inserted = target.fill(amount(offer, accepted), IFluidHandler.FluidAction.EXECUTE);
                        liquidFuel(mode).drain(inserted, IFluidHandler.FluidAction.EXECUTE);
                    }
                }
            } else if (!liquid() && face(side).chemicalOutput()) {
                IGasHandler target = xiabis.modpack.toolbox.util.Caps.get(level, mekanism.common.capabilities.Capabilities.GAS_HANDLER, worldPosition.relative(side), side.getOpposite());
                IGasTank source = fuels[mode.ordinal()];
                if (target != null && !source.isEmpty()) {
                    GasStack offer = amount(source.getStack(), Math.min(source.getStored(), 100_000));
                    long accepted = offer.getAmount() - target.insertChemical(offer, Action.SIMULATE).getAmount();
                    if (accepted > 0) {
                        long inserted = accepted - target.insertChemical(amount(offer, accepted), Action.EXECUTE).getAmount();
                        source.shrinkStack(inserted, Action.EXECUTE);
                    }
                }
            }
        }
    }
    public IItemHandler itemHandler(Direction side) {
        if (side != null && !face(side).items()) return null;
        return new IItemHandler() {
            @Override public int getSlots() { return combinedItems.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return combinedItems.getStackInSlot(slot); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return combinedItems.insertItem(slot, stack, simulate); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return combinedItems.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return combinedItems.isItemValid(slot, stack); }
        };
    }
    public IEnergyStorage energyHandler(Direction side) { return side == null || face(side).energy() ? energy : null; }
    public IGasHandler chemicalHandler(Direction side) {
        boolean input = side == null || face(side).chemical();
        boolean output = side == null || face(side).chemicalOutput();
        if (!input && !output) return null;
        return new IGasHandler() {
            @Override public int getTanks() { return (input ? 3 : 0) + (output ? 1 : 0); }
            private boolean inputTank(int tank) { return input && tank >= 0 && tank < 3; }
            private IGasTank tank(int tank) { return inputTank(tank) ? chemicals[tank] : fuels[mode.ordinal()]; }
            @Override public GasStack getChemicalInTank(int tank) { return tank >= 0 && tank < getTanks() ? tank(tank).getStack().copy() : GasStack.EMPTY; }
            @Override public void setChemicalInTank(int tank, GasStack stack) { }
            @Override public long getTankCapacity(int tank) { return tank >= 0 && tank < getTanks() ? TANK_CAPACITY : 0; }
            @Override public boolean isValid(int tank, GasStack stack) { return inputTank(tank) && chemicals[tank].isValid(stack); }
            @Override public GasStack insertChemical(int tank, GasStack stack, Action action) {
                return inputTank(tank) ? chemicals[tank].insert(stack, action, AutomationType.EXTERNAL) : stack;
            }
            @Override public GasStack extractChemical(int tank, long amount, Action action) {
                return output && !liquid() && tank == (input ? 3 : 0) ? fuels[mode.ordinal()].extract(amount, action, AutomationType.EXTERNAL) : GasStack.EMPTY;
            }
        };
    }
    public IFluidHandler fluidHandler(Direction side) {
        boolean input = side == null || face(side).fluid();
        boolean output = side == null || face(side).fluidOutput();
        if (!input && !output) return null;
        return new IFluidHandler() {
            @Override public int getTanks() { return (input ? 1 : 0) + (output && liquid() ? 1 : 0); }
            private FluidTank tank(int index) { return input && index == 0 ? water : liquidFuel(mode); }
            @Override public FluidStack getFluidInTank(int index) { return index >= 0 && index < getTanks() ? tank(index).getFluid().copy() : FluidStack.EMPTY; }
            @Override public int getTankCapacity(int index) { return index >= 0 && index < getTanks() ? TANK_CAPACITY : 0; }
            @Override public boolean isFluidValid(int index, FluidStack stack) { return input && index == 0 && water.isFluidValid(0, stack); }
            @Override public int fill(FluidStack stack, FluidAction action) { return input ? water.fill(stack, action) : 0; }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) {
                return output && liquid() ? liquidFuel(mode).drain(stack, action) : FluidStack.EMPTY;
            }
            @Override public FluidStack drain(int amount, FluidAction action) {
                return output && liquid() ? liquidFuel(mode).drain(amount, action) : FluidStack.EMPTY;
            }
        };
    }
    public long[] menuState() {
        refreshPlan();
        long[] state = new long[xiabis.modpack.toolbox.network.FuelStatePayload.SIZE];
        state[0] = mode.ordinal(); state[1] = feed.ordinal(); state[2] = liquid() ? 1 : 0;
        state[3] = progress; state[4] = production == null ? 1 : production.perBatch(); state[5] = checkBatch();
        state[6] = energy.stored; state[7] = energy.capacity(); state[8] = water.getFluidAmount();
        state[9] = plan == null ? 0 : plan.water(); state[10] = plan == null ? 0 : plan.energy(); state[11] = recipe == null ? 0 : recipe.output();
        state[12] = upgrades.getStackInSlot(0).getCount(); state[13] = activeInput ? 1 : 0;
        state[14] = activeOutput ? 1 : 0; state[15] = enabled ? 1 : 0;
        state[16] = liquid() ? liquidFuel(mode).getFluidAmount() : fuels[mode.ordinal()].getStored();
        for (int slot = 0; slot < 5; slot++) { state[17 + slot] = materials.count(slot); state[22 + slot] = plan == null ? 0 : plan.material(slot); }
        for (int slot = 0; slot < 3; slot++) { state[27 + slot] = chemicals[slot].getStored(); state[30 + slot] = plan == null ? 0 : plan.chemical(slot); }
        for (int slot = 0; slot < 6; slot++) state[33 + slot] = faces[slot].ordinal();
        for (int slot = 0; slot < 4; slot++) state[39 + slot] = fuels[slot].getStored();
        for (int slot = 0; slot < 2; slot++) state[43 + slot] = liquidFuels[slot].getFluidAmount();
        state[45] = productionRate; state[46] = production == null ? 0 : production.perTick(); state[47] = recentOutput;
        return state;
    }
    public static GasStack chemicalStack(String id, long amount) {
        ResourceLocation key = new net.minecraft.resources.ResourceLocation(id);
        return MekanismAPI.gasRegistry().containsKey(key) ? MekanismAPI.gasRegistry().getValue(key).getStack(amount) : GasStack.EMPTY;
    }
    public void transferCarried(NuclearFuelMenu menu, int action) {
        ItemStack carried = menu.getCarried();
        if (carried.isEmpty() || carried.getCount() != 1) return;
        if (action == 12 || (action == 16 && liquid())) {
            // 1.20.1 hands back a LazyOptional, so unwrap it before use.
            net.minecraftforge.fluids.capability.IFluidHandlerItem handler = carried
                    .getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM)
                    .orElse(null);
            if (handler == null) return;
            if (action == 12) {
                FluidStack offer = handler.drain(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, TANK_CAPACITY), IFluidHandler.FluidAction.SIMULATE);
                int accepted = water.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                if (accepted > 0) water.fill(handler.drain(amount(offer, accepted), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
            } else {
                FluidStack offer = liquidFuel(mode).drain(TANK_CAPACITY, IFluidHandler.FluidAction.SIMULATE);
                int accepted = handler.fill(offer, IFluidHandler.FluidAction.SIMULATE);
                if (accepted > 0) liquidFuel(mode).drain(handler.fill(amount(offer, accepted), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
            }
            menu.setCarried(handler.getContainer());
        } else {
            IGasHandler handler = carried
                    .getCapability(mekanism.common.capabilities.Capabilities.GAS_HANDLER).orElse(null);
            if (handler == null) return;
            if (action >= 13 && action <= 15) {
                int index = action - 13;
                GasStack offer = handler.extractChemical(chemicalStack(CHEMICAL_INPUTS[index], chemicals[index].getNeeded()), Action.SIMULATE);
                long accepted = offer.getAmount() - chemicals[index].insert(offer, Action.SIMULATE, AutomationType.INTERNAL).getAmount();
                if (accepted > 0) chemicals[index].insert(handler.extractChemical(amount(offer, accepted), Action.EXECUTE), Action.EXECUTE, AutomationType.INTERNAL);
            } else if (action == 16 && !liquid()) {
                GasStack offer = fuels[mode.ordinal()].getStack().copy();
                long accepted = offer.getAmount() - handler.insertChemical(offer, Action.SIMULATE).getAmount();
                if (accepted > 0) fuels[mode.ordinal()].shrinkStack(accepted - handler.insertChemical(amount(offer, accepted), Action.EXECUTE).getAmount(), Action.EXECUTE);
            }
        }
        menu.broadcastChanges();
    }
    public static FluidStack liquidStack(FuelMode mode, int amount) {
        ResourceLocation key = new net.minecraft.resources.ResourceLocation(mode.chemical());
        return BuiltInRegistries.FLUID.containsKey(key) ? new FluidStack(BuiltInRegistries.FLUID.get(key), amount) : FluidStack.EMPTY;
    }
    @Override public Component getDisplayName() { return Component.translatable("block.xiabis_modpack_toolbox.nuclear_fuel_synthesizer"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new NuclearFuelMenu(id, inventory, this); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Materials", materials.save(new CompoundTag())); tag.put("Upgrades", upgrades.serializeNBT());
        tag.put("Water", water.writeToNBT(registries, new CompoundTag())); tag.putLong("Energy", energy.stored);
        for (int slot = 0; slot < 3; slot++) tag.put("Chemical" + slot, chemicals[slot].serializeNBT(registries));
        for (int slot = 0; slot < 4; slot++) tag.put("Fuel" + slot, fuels[slot].serializeNBT(registries));
        for (int slot = 0; slot < 2; slot++) tag.put("LiquidFuel" + slot, liquidFuels[slot].writeToNBT(registries, new CompoundTag()));
        tag.putString("Mode", mode.id()); tag.putString("Feed", feed.id()); tag.putBoolean("Liquid", liquid);
        tag.putBoolean("ActiveInput", activeInput); tag.putBoolean("ActiveOutput", activeOutput); tag.putBoolean("Enabled", enabled);
        tag.putLong("ProductionWork", progress); tag.putInt("ProductionRate", productionRate);
        tag.putString("PlanFingerprint", fingerprint(recipe, plan));
        for (int side = 0; side < 6; side++) tag.putInt("Face" + side, faces[side].ordinal());
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        materials.load(registries, tag.getCompound("Materials")); upgrades.deserializeNBT(tag.getCompound("Upgrades"));
        water.readFromNBT(registries, tag.getCompound("Water")); energy.stored = Mth.clamp(tag.getLong("Energy"), 0, ENERGY_CAPACITY * 65);
        for (int slot = 0; slot < 3; slot++) chemicals[slot].deserializeNBT(registries, tag.getCompound("Chemical" + slot));
        for (int slot = 0; slot < 4; slot++) fuels[slot].deserializeNBT(registries, tag.getCompound("Fuel" + slot));
        for (int slot = 0; slot < 2; slot++) liquidFuels[slot].readFromNBT(registries, tag.getCompound("LiquidFuel" + slot));
        try { mode = FuelMode.byId(tag.getString("Mode")); feed = FuelFeed.byId(tag.getString("Feed")); } catch (IllegalArgumentException ignored) { }
        liquid = tag.getBoolean("Liquid"); activeInput = !tag.contains("ActiveInput") || tag.getBoolean("ActiveInput");
        activeOutput = !tag.contains("ActiveOutput") || tag.getBoolean("ActiveOutput"); enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        productionRate = tag.contains("ProductionRate") ? FuelProduction.clampRate(tag.getInt("ProductionRate")) : FuelProduction.DEFAULT_RATE;
        progress = Math.max(0, tag.getLong("ProductionWork"));
        for (int side = 0; side < 6; side++) if (tag.contains("Face" + side)) faces[side] = FuelFaceMode.byIndex(tag.getInt("Face" + side));
        invalidatePlan = true;
        restoredState = true;
        restoredFingerprint = tag.getString("PlanFingerprint");
    }
    private String fingerprint(NuclearFuelRecipe selected, FuelBatchCosts.Plan costs) {
        return selected == null || costs == null ? "" : "production-v2:" + selected.mode().id() + ":" + selected.feed().id() + ":" + liquid()
                + ":" + selected.uranium() + ":" + selected.naquadah() + ":" + selected.output()
                + ":" + selected.energyScale() + ":" + selected.timeScale() + ":" + costs;
    }
    public final class FuelEnergy implements IEnergyStorage {
        private long stored;
        public long capacity() { return ENERGY_CAPACITY * (1 + upgrades.getStackInSlot(2).getCount()); }
        public long stored() { return stored; }
        @Override public int receiveEnergy(int amount, boolean simulate) {
            int accepted = (int) Math.min(Math.max(0, amount), Math.max(0, capacity() - stored));
            if (accepted > 0 && !simulate) { stored += accepted; setChanged(); }
            return accepted;
        }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return (int) Math.min(stored, Integer.MAX_VALUE); }
        @Override public int getMaxEnergyStored() { return (int) Math.min(capacity(), Integer.MAX_VALUE); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    }

    @Override
    public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
            net.minecraftforge.common.capabilities.Capability<T> capability, net.minecraft.core.Direction side) {
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER) {
            return net.minecraftforge.common.util.LazyOptional.of(() -> itemHandler(side)).cast();
        }
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER) {
            return net.minecraftforge.common.util.LazyOptional.of(() -> fluidHandler(side)).cast();
        }
        if (capability == net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY) {
            return net.minecraftforge.common.util.LazyOptional.of(() -> energyHandler(side)).cast();
        }
        if (capability == mekanism.common.capabilities.Capabilities.GAS_HANDLER) {
            return net.minecraftforge.common.util.LazyOptional.of(() -> chemicalHandler(side)).cast();
        }
        return super.getCapability(capability, side);
    }

    /** 1.20.1 stacks mutate their amount, so copy before changing it. */
    private static GasStack amount(GasStack stack, long value) {
        GasStack copy = stack.copy();
        copy.setAmount(value);
        return copy;
    }

    private static FluidStack amount(FluidStack stack, int value) {
        FluidStack copy = stack.copy();
        copy.setAmount(value);
        return copy;
    }
}
