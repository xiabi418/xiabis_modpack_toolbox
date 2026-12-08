package xiabis.modpack.toolbox;

import java.util.ArrayList;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity;
import xiabis.modpack.toolbox.fuel.FuelFaceMode;
import xiabis.modpack.toolbox.fuel.FuelFeed;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.fuel.FuelProduction;
import xiabis.modpack.toolbox.menu.NuclearFuelMenu;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModItems;

final class MekanismFuelTests {
    private static final String[] MATERIALS = { "mekanism:ingot_uranium", "mekanism_extras:ingot_naquadah", "mekanism:dust_sulfur", "mekanism:fluorite_gem", "mekanism:dust_osmium" };
    static List<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        for (FuelMode mode : FuelMode.values()) {
            if (mode.requiresExtras() && !ModList.get().isLoaded("mekanism_extras")) continue;
            for (FuelFeed feed : FuelFeed.values()) for (int upgrades : new int[] { 0, 8 }) {
                tests.add(FuelGameTests.test("batch_" + mode.id() + "_" + feed.id() + "_" + upgrades,
                        helper -> batch(helper, mode, feed, upgrades, false)));
                if (mode.supportsLiquid()) tests.add(FuelGameTests.test("liquid_" + mode.id() + "_" + feed.id() + "_" + upgrades,
                        helper -> batch(helper, mode, feed, upgrades, true)));
            }
            for (FuelFeed feed : FuelFeed.values()) {
                tests.add(FuelGameTests.test("maximum_rate_" + mode.id() + "_" + feed.id(), helper -> maximumRate(helper, mode, feed, false)));
                if (mode.supportsLiquid()) tests.add(FuelGameTests.test("maximum_liquid_rate_" + mode.id() + "_" + feed.id(), helper -> maximumRate(helper, mode, feed, true)));
            }
        }
        tests.add(FuelGameTests.test("pause_and_output_capacity", MekanismFuelTests::pauseAndCapacity));
        tests.add(FuelGameTests.test("save_progress_and_all_stores", MekanismFuelTests::saveProgress));
        tests.add(FuelGameTests.test("bulk_menu_partial_shift_and_pickup", MekanismFuelTests::bulkMenu));
        tests.add(FuelGameTests.test("capability_simulation_and_face_rules", MekanismFuelTests::capabilities));
        tests.add(FuelGameTests.test("container_water_and_fuel", MekanismFuelTests::containers));
        tests.add(FuelGameTests.test("active_chest_input_and_tank_output", MekanismFuelTests::activeTransfer));
        tests.add(FuelGameTests.test("loot_and_placement_restore_stock", MekanismFuelTests::dropAndPlace));
        tests.add(FuelGameTests.test("fractional_rate_and_no_idle_credit", MekanismFuelTests::fractionalRate));
        tests.add(FuelGameTests.test("rate_change_preserves_work", MekanismFuelTests::changeRate));
        tests.add(FuelGameTests.test("multiple_batches_stop_at_capacity_and_energy", MekanismFuelTests::multiBatchLimits));
        tests.add(FuelGameTests.test("rate_clamp_and_legacy_save", MekanismFuelTests::ratePersistence));
        if (ModList.get().isLoaded("mekanism_extras")) tests.add(FuelGameTests.test("membrane_and_mode_retention", MekanismFuelTests::membrane));
        return tests;
    }
    private static ItemStack stack(String id, int amount) { return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), amount); }
    private static NuclearFuelBlockEntity machine(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.NUCLEAR_FUEL.get());
        NuclearFuelBlockEntity machine = helper.getBlockEntity(new BlockPos(1, 1, 1));
        machine.setActiveInput(false); machine.setActiveOutput(false);
        return machine;
    }
    private static void tick(NuclearFuelBlockEntity machine, int times) {
        for (int index = 0; index < times; index++) NuclearFuelBlockEntity.serverTick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
    private static void supply(NuclearFuelBlockEntity machine) {
        long[] state = machine.menuState();
        for (int index = 0; index < 5; index++) if (state[22 + index] > 0) {
            ItemStack remainder = machine.materials().insertItem(index, stack(MATERIALS[index], (int) state[22 + index]), false);
            if (!remainder.isEmpty()) throw new AssertionError("Rejected material " + MATERIALS[index]);
        }
        machine.water().fill(new FluidStack(Fluids.WATER, (int) state[9]), IFluidHandler.FluidAction.EXECUTE);
        for (int index = 0; index < 3; index++) if (state[30 + index] > 0) {
            var remainder = machine.chemicalInput(index).insert(NuclearFuelBlockEntity.chemicalStack(NuclearFuelBlockEntity.CHEMICAL_INPUTS[index], state[30 + index]), Action.EXECUTE, AutomationType.INTERNAL);
            if (!remainder.isEmpty()) throw new AssertionError("Rejected chemical input");
        }
        for (long remaining = state[10]; remaining > 0;) {
            int received = machine.energy().receiveEnergy((int) Math.min(Integer.MAX_VALUE, remaining), false);
            if (received == 0) throw new AssertionError("Batch exceeds energy capacity");
            remaining -= received;
        }
    }
    private static void batch(GameTestHelper helper, FuelMode mode, FuelFeed feed, int upgrades, boolean liquid) {
        var machine = machine(helper); machine.setMode(mode); machine.setFeed(feed); machine.setLiquid(liquid);
        if (upgrades > 0) machine.upgrades().insertItem(0, stack("mekanism:upgrade_chemical", upgrades), false);
        if (mode.supportsLiquid()) machine.upgrades().insertItem(1, stack("mekanism_extras:upgrade_ionic_membrane", 1), false);
        long[] state = machine.menuState();
        supply(machine); helper.assertValueEqual(machine.checkBatch(), 0, "Ready batch");
        tick(machine, (int) machine.production().ticksRemaining(0) - 1);
        helper.assertValueEqual(machine.menuState()[16], 0L, "No partial fuel");
        helper.assertValueEqual(machine.energy().stored(), state[10], "Energy reserved until completion");
        tick(machine, 1);
        helper.assertValueEqual(machine.menuState()[16], state[11], "Exact batch output");
        helper.assertValueEqual(machine.energy().stored(), 0L, "Exact batch energy");
        helper.assertValueEqual(machine.water().getFluidAmount(), 0, "Water fully consumed");
        for (int index = 0; index < 5; index++) helper.assertValueEqual(machine.materials().count(index), 0, "Material fully consumed");
        for (int index = 0; index < 3; index++) helper.assertValueEqual(machine.chemicalInput(index).getStored(), 0L, "Chemical fully consumed");
        helper.succeed();
    }
    private static void pauseAndCapacity(GameTestHelper helper) {
        var machine = machine(helper); machine.setProductionRate(100); supply(machine);
        tick(machine, 5); long progress = machine.menuState()[3];
        int water = machine.water().drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount();
        tick(machine, 5); helper.assertValueEqual(machine.menuState()[3], progress, "Missing water pauses progress");
        machine.water().fill(new FluidStack(Fluids.WATER, water), IFluidHandler.FluidAction.EXECUTE);
        machine.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), NuclearFuelBlockEntity.TANK_CAPACITY - 1999));
        helper.assertValueEqual(machine.checkBatch(), 11, "Full output pauses"); tick(machine, 5);
        helper.assertValueEqual(machine.menuState()[3], progress, "Output blocked progress retained");
        machine.fuelTank(FuelMode.FISSILE).shrinkStack(1, Action.EXECUTE);
        tick(machine, (int) machine.production().ticksRemaining(progress));
        helper.assertValueEqual(machine.fuelTank(FuelMode.FISSILE).getStored(), (long) NuclearFuelBlockEntity.TANK_CAPACITY, "Fits exact capacity");
        helper.succeed();
    }
    private static void saveProgress(GameTestHelper helper) {
        var original = machine(helper); original.setProductionRate(75); supply(original); tick(original, 17);
        original.materials().insertItem(0, stack(MATERIALS[0], 500), false);
        original.upgrades().insertItem(2, new ItemStack(ModItems.ENERGY_CARD.get(), 2), false);
        original.energy().receiveEnergy(Integer.MAX_VALUE, false);
        original.upgrades().extractItem(2, 2, false);
        original.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), 1234));
        original.setFace(Direction.WEST, FuelFaceMode.INPUT_ALL);
        long[] before = original.menuState();
        var registries = helper.getLevel().registryAccess();
        var saved = original.saveWithFullMetadata(registries);
        var restored = (NuclearFuelBlockEntity) BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), saved, registries);
        helper.assertTrue(restored != null, "Saved block entity loaded"); restored.setLevel(helper.getLevel());
        long[] after = restored.menuState();
        helper.assertValueEqual(after[3], before[3], "Progress survives reload");
        helper.assertValueEqual(restored.productionRate(), 75, "Rate survives reload");
        helper.assertValueEqual(after[6], before[6], "Energy above reduced capacity survives reload");
        helper.assertValueEqual(after[17], before[17], "Bulk stock survives reload");
        helper.assertValueEqual(after[16], 1234L, "Fuel survives reload");
        helper.assertValueEqual(restored.face(Direction.WEST), FuelFaceMode.INPUT_ALL, "Face survives reload");
        tick(restored, (int) restored.production().ticksRemaining(after[3]));
        helper.assertValueEqual(restored.menuState()[16], 3234L, "Resumed batch completes once");
        helper.assertValueEqual(restored.materials().count(0), 500, "Resumed batch debits once");
        ItemStack dropped = new ItemStack(ModBlocks.NUCLEAR_FUEL.get()); original.saveToItem(dropped, registries);
        helper.assertTrue(dropped.has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA), "Dropped machine carries stores");
        helper.succeed();
    }
    private static void bulkMenu(GameTestHelper helper) {
        var machine = machine(helper); machine.materials().insertItem(0, stack(MATERIALS[0], 200), false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int index = 0; index < 36; index++) player.getInventory().setItem(index, new ItemStack(Items.COBBLESTONE, 64));
        player.getInventory().setItem(0, stack(MATERIALS[0], 60));
        var menu = new NuclearFuelMenu(1, player.getInventory(), machine);
        menu.quickMoveStack(player, 0);
        helper.assertValueEqual(machine.materials().count(0), 196, "Partial shift deducts four items");
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 64, "Player receives four items");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 64, "Normal pickup returns one stack");
        helper.assertValueEqual(machine.materials().count(0), 132, "Normal pickup preserves hidden stock");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertValueEqual(machine.materials().count(0), 196, "Pickup insert restores all carried items");
        helper.assertTrue(menu.getCarried().isEmpty(), "Carried items inserted into bulk store");
        helper.succeed();
    }
    private static void capabilities(GameTestHelper helper) {
        var machine = machine(helper); machine.setFace(Direction.NORTH, FuelFaceMode.INPUT_ALL);
        helper.assertTrue(machine.itemHandler(Direction.SOUTH) == null, "Disabled item face");
        var items = machine.itemHandler(Direction.NORTH);
        items.insertItem(0, stack(MATERIALS[0], 64), true);
        helper.assertValueEqual(machine.materials().count(0), 0, "Item simulation unchanged");
        items.insertItem(0, stack(MATERIALS[0], 64), false);
        helper.assertTrue(items.extractItem(0, 64, false).isEmpty(), "Automation cannot extract feedstock");
        var fluid = machine.fluidHandler(Direction.NORTH);
        fluid.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE);
        helper.assertValueEqual(machine.water().getFluidAmount(), 0, "Fluid simulation unchanged");
        fluid.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(fluid.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Water input cannot drain");
        var chemicals = machine.chemicalHandler(Direction.NORTH);
        chemicals.insertChemical(0, NuclearFuelBlockEntity.chemicalStack("mekanism:hydrofluoric_acid", 1000), Action.SIMULATE);
        helper.assertValueEqual(machine.chemicalInput(0).getStored(), 0L, "Chemical simulation unchanged");
        helper.assertTrue(!chemicals.insertChemical(0, NuclearFuelBlockEntity.chemicalStack("mekanism:oxygen", 1000), Action.EXECUTE).isEmpty(), "Chemical type filter");
        machine.energy().receiveEnergy(1000, true); helper.assertValueEqual(machine.energy().stored(), 0L, "Energy simulation unchanged");
        machine.setFace(Direction.NORTH, FuelFaceMode.OUTPUT_ALL);
        machine.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), 1000));
        var output = machine.chemicalHandler(Direction.NORTH);
        output.extractChemical(0, 500, Action.SIMULATE); helper.assertValueEqual(machine.fuelTank(FuelMode.FISSILE).getStored(), 1000L, "Output simulation unchanged");
        output.extractChemical(0, 500, Action.EXECUTE); helper.assertValueEqual(machine.fuelTank(FuelMode.FISSILE).getStored(), 500L, "Output extraction");
        helper.succeed();
    }
    private static void containers(GameTestHelper helper) {
        var machine = machine(helper); var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new NuclearFuelMenu(1, player.getInventory(), machine);
        menu.setCarried(new ItemStack(Items.WATER_BUCKET)); machine.transferCarried(menu, 12);
        helper.assertValueEqual(machine.water().getFluidAmount(), 1000, "Water container transfer");
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "Empty bucket returned");
        var tank = stack("mekanism:basic_chemical_tank", 1);
        var handler = mekanism.common.capabilities.Capabilities.CHEMICAL.getCapability(tank);
        helper.assertTrue(handler != null, "Chemical container capability");
        long inserted = 1500 - handler.insertChemical(NuclearFuelBlockEntity.chemicalStack("mekanism:hydrofluoric_acid", 1500), Action.EXECUTE).getAmount();
        menu.setCarried(tank); machine.transferCarried(menu, 13);
        helper.assertValueEqual(machine.chemicalInput(0).getStored(), inserted, "Chemical container fills accepted input");
        machine.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), 500));
        machine.transferCarried(menu, 16);
        helper.assertValueEqual(machine.fuelTank(FuelMode.FISSILE).getStored(), 0L, "Chemical container collects output");
        helper.succeed();
    }
    private static void membrane(GameTestHelper helper) {
        var machine = machine(helper); machine.setMode(FuelMode.RICH_URANIUM);
        helper.assertValueEqual(machine.checkBatch(), 3, "Plan refresh required"); machine.refreshPlan();
        helper.assertValueEqual(machine.checkBatch(), 5, "Missing membrane pauses rich fuel");
        machine.upgrades().insertItem(1, stack("mekanism_extras:upgrade_ionic_membrane", 1), false);
        machine.setLiquid(true); supply(machine); tick(machine, (int) machine.production().ticksRemaining(0));
        helper.assertValueEqual(machine.upgrades().getStackInSlot(1).getCount(), 1, "Membrane retained");
        helper.assertValueEqual(machine.liquidFuel(FuelMode.RICH_URANIUM).getFluidAmount(), 2000, "Liquid produced");
        var player = helper.makeMockPlayer(GameType.SURVIVAL); var menu = new NuclearFuelMenu(1, player.getInventory(), machine);
        menu.setCarried(new ItemStack(Items.BUCKET)); machine.transferCarried(menu, 16);
        helper.assertValueEqual(machine.liquidFuel(FuelMode.RICH_URANIUM).getFluidAmount(), 1000, "Rich fuel bucket transfer");
        machine.setMode(FuelMode.FISSILE);
        helper.assertValueEqual(machine.liquidFuel(FuelMode.RICH_URANIUM).getFluidAmount(), 1000, "Switching mode retains old fuel");
        helper.succeed();
    }
    private static void activeTransfer(GameTestHelper helper) {
        var machine = machine(helper);
        helper.setBlock(new BlockPos(1, 2, 1), net.minecraft.world.level.block.Blocks.CHEST);
        net.minecraft.world.level.block.entity.ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(1, 2, 1));
        chest.setItem(0, stack(MATERIALS[0], 64)); chest.setItem(1, stack(MATERIALS[2], 32));
        machine.setFace(Direction.UP, FuelFaceMode.INPUT_ITEMS); machine.setActiveInput(true);
        tick(machine, 1);
        helper.assertValueEqual(machine.materials().count(0), 64, "Active uranium input");
        helper.assertValueEqual(machine.materials().count(2), 32, "Active sulfur input");
        helper.assertTrue(chest.isEmpty(), "Chest debited exactly");
        machine.setActiveInput(false);
        helper.setBlock(new BlockPos(1, 1, 0), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_chemical_tank")));
        mekanism.common.tile.TileEntityChemicalTank targetEntity = helper.getBlockEntity(new BlockPos(1, 1, 0));
        for (var relative : mekanism.api.RelativeSide.values()) {
            targetEntity.configComponent.getConfig(mekanism.common.lib.transmitter.TransmissionType.CHEMICAL)
                    .setDataType(mekanism.common.tile.component.config.DataType.INPUT, relative);
            targetEntity.configComponent.sideChanged(mekanism.common.lib.transmitter.TransmissionType.CHEMICAL, relative);
        }
        machine.setFace(Direction.NORTH, FuelFaceMode.OUTPUT_CHEMICAL); machine.setActiveOutput(true);
        var target = helper.getLevel().getCapability(mekanism.common.capabilities.Capabilities.CHEMICAL.block(), helper.absolutePos(new BlockPos(1, 1, 0)), Direction.SOUTH);
        helper.assertTrue(target != null, "Adjacent chemical tank");
        machine.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), 2000));
        tick(machine, 2);
        helper.assertValueEqual(machine.fuelTank(FuelMode.FISSILE).getStored(), 0L, "Active output removed exactly");
        long stored = 0; for (int tank = 0; tank < target.getChemicalTanks(); tank++) stored += target.getChemicalInTank(tank).getAmount();
        helper.assertValueEqual(stored, 2000L, "Adjacent tank received exactly");
        helper.succeed();
    }
    private static void dropAndPlace(GameTestHelper helper) {
        var machine = machine(helper); machine.materials().insertItem(0, stack(MATERIALS[0], 200), false);
        machine.setProductionRate(8765);
        machine.water().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        machine.energy().receiveEnergy(1234567, false);
        var drops = net.minecraft.world.level.block.Block.getDrops(machine.getBlockState(), helper.getLevel(), machine.getBlockPos(), machine);
        helper.assertValueEqual(drops.size(), 1, "One machine drop");
        ItemStack dropped = drops.getFirst();
        helper.assertTrue(dropped.has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA), "Loot contains stock data");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, dropped);
        helper.setBlock(new BlockPos(2, 0, 2), net.minecraft.world.level.block.Blocks.STONE);
        helper.placeAt(player, dropped, new BlockPos(2, 0, 2), Direction.UP);
        NuclearFuelBlockEntity placed = helper.getBlockEntity(new BlockPos(2, 1, 2));
        helper.assertTrue(placed != null, "Dropped item placed a machine");
        helper.assertValueEqual(placed.materials().count(0), 200, "Placed bulk stock restored");
        helper.assertValueEqual(placed.water().getFluidAmount(), 1000, "Placed water restored");
        helper.assertValueEqual(placed.energy().stored(), 1234567L, "Placed energy restored");
        helper.assertValueEqual(placed.productionRate(), 8765, "Placed production rate restored");
        helper.succeed();
    }
    private static void maximumRate(GameTestHelper helper, FuelMode mode, FuelFeed feed, boolean liquid) {
        var machine = machine(helper); machine.setMode(mode); machine.setFeed(feed); machine.setLiquid(liquid);
        machine.setProductionRate(FuelProduction.MAX_RATE);
        machine.upgrades().insertItem(0, stack("mekanism:upgrade_chemical", 8), false);
        if (mode.supportsLiquid()) machine.upgrades().insertItem(1, stack("mekanism_extras:upgrade_ionic_membrane", 1), false);
        int batches = 10000 / (int) machine.menuState()[11];
        for (int tick = 1; tick <= 20; tick++) {
            for (int batch = 0; batch < batches; batch++) supply(machine);
            tick(machine, 1);
            helper.assertValueEqual(machine.menuState()[16], tick * 10000L, "Maximum rate achieved each tick");
            helper.assertValueEqual(machine.energy().stored(), 0L, "Exact multi-batch energy debit");
            helper.assertValueEqual(machine.water().getFluidAmount(), 0, "Exact multi-batch water debit");
            for (int index = 0; index < 5; index++) helper.assertValueEqual(machine.materials().count(index), 0, "Exact multi-batch item debit");
            for (int index = 0; index < 3; index++) helper.assertValueEqual(machine.chemicalInput(index).getStored(), 0L, "Exact multi-batch chemical debit");
        }
        helper.assertValueEqual(machine.menuState()[47], 200000L, "Recent actual output reports 10000 mB/t");
        tick(machine, 20); helper.assertValueEqual(machine.menuState()[47], 0L, "Recent actual output falls to zero when paused");
        helper.succeed();
    }
    private static void fractionalRate(GameTestHelper helper) {
        var machine = machine(helper); machine.setProductionRate(333);
        tick(machine, 200); helper.assertValueEqual(machine.menuState()[3], 0L, "No work earned without ingredients");
        for (int batch = 0; batch < 10; batch++) supply(machine);
        tick(machine, 20);
        helper.assertValueEqual(machine.menuState()[16], 6000L, "Fractional rate settles only complete batches");
        helper.assertValueEqual(machine.menuState()[3], 660 * FuelProduction.UNITS_PER_MB, "Fractional work retained");
        machine.setEnabled(false); tick(machine, 200);
        helper.assertValueEqual(machine.menuState()[3], 660 * FuelProduction.UNITS_PER_MB, "Pause earns no credit");
        machine.setEnabled(true); tick(machine, 1);
        helper.assertValueEqual(machine.menuState()[16], 6000L, "Resuming creates no burst");
        helper.succeed();
    }
    private static void changeRate(GameTestHelper helper) {
        var machine = machine(helper); machine.setProductionRate(100); supply(machine); tick(machine, 5);
        long progress = machine.menuState()[3]; machine.setProductionRate(300);
        helper.assertValueEqual(machine.menuState()[3], progress, "Changing rate retains work");
        tick(machine, 4); helper.assertValueEqual(machine.menuState()[16], 0L, "New rate still respects whole batch");
        tick(machine, 1); helper.assertValueEqual(machine.menuState()[16], 2000L, "New rate completes remaining work");
        helper.assertValueEqual(machine.energy().stored(), 0L, "Rate changes retain exact batch energy");
        helper.succeed();
    }
    private static void multiBatchLimits(GameTestHelper helper) {
        var machine = machine(helper); machine.setProductionRate(10000);
        long cost = machine.menuState()[10]; for (int batch = 0; batch < 5; batch++) supply(machine);
        machine.fuelTank(FuelMode.FISSILE).setStack(NuclearFuelBlockEntity.chemicalStack(FuelMode.FISSILE.chemical(), NuclearFuelBlockEntity.TANK_CAPACITY - 4000));
        tick(machine, 1);
        helper.assertValueEqual(machine.menuState()[16], (long) NuclearFuelBlockEntity.TANK_CAPACITY, "Multi-batch stops at exact output capacity");
        helper.assertValueEqual(machine.energy().stored(), cost * 3, "Only completed batches spend energy");
        helper.assertValueEqual(machine.menuState()[3], 0L, "Blocked whole-batch work discarded");
        tick(machine, 100); machine.fuelTank(FuelMode.FISSILE).setEmpty(); tick(machine, 1);
        helper.assertValueEqual(machine.menuState()[16], 6000L, "Only the remaining supplied batches complete");
        for (int batch = 0; batch < 5; batch++) supply(machine);
        var tag = machine.saveWithFullMetadata(helper.getLevel().registryAccess()); tag.putLong("Energy", cost * 2);
        var restored = (NuclearFuelBlockEntity) BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, helper.getLevel().registryAccess());
        restored.setLevel(helper.getLevel()); tick(restored, 1);
        helper.assertValueEqual(restored.menuState()[16], 10000L, "Energy allows exactly two further batches");
        helper.assertValueEqual(restored.energy().stored(), 0L, "No negative energy");
        helper.assertValueEqual(restored.checkBatch(), 10, "Energy exhaustion pauses remaining batches");
        helper.assertValueEqual(restored.materials().count(0), 6, "Unpowered batches retain ingredients");
        helper.succeed();
    }
    private static void ratePersistence(GameTestHelper helper) {
        var machine = machine(helper); machine.setProductionRate(Integer.MAX_VALUE);
        helper.assertValueEqual(machine.productionRate(), 10000, "Server clamps excessive rate");
        machine.setProductionRate(-100); helper.assertValueEqual(machine.productionRate(), 1, "Server clamps negative rate");
        var tag = machine.saveWithFullMetadata(helper.getLevel().registryAccess()); tag.remove("ProductionRate"); tag.remove("ProductionWork");
        tag.putInt("Progress", 90);
        var restored = (NuclearFuelBlockEntity) BlockEntity.loadStatic(machine.getBlockPos(), machine.getBlockState(), tag, helper.getLevel().registryAccess());
        restored.setLevel(helper.getLevel());
        helper.assertValueEqual(restored.productionRate(), 1000, "Legacy saves receive default rate");
        helper.assertValueEqual(restored.menuState()[3], 0L, "Legacy tick progress starts a fresh production batch");
        helper.succeed();
    }
}
