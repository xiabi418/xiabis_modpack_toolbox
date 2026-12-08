package xiabis.modpack.toolbox.fuel;

import java.util.EnumMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class FuelBatchCostsTest {
    private static FuelBatchCosts.Benchmark benchmark(int multiplier, double conversion) {
        var energy = new EnumMap<FuelBatchCosts.Stage, Long>(FuelBatchCosts.Stage.class);
        for (var stage : FuelBatchCosts.Stage.values()) energy.put(stage, 1L);
        return new FuelBatchCosts.Benchmark(multiplier, conversion, energy);
    }
    private static FuelBatchCosts.Plan plan(FuelMode mode, FuelFeed feed, int upgrades, boolean liquid) {
        return FuelBatchCosts.calculate(mode, feed, mode == FuelMode.RICH_NAQUADAH ? 0 : mode == FuelMode.NAQUADAH_URANIUM ? 1 : 2,
                mode == FuelMode.RICH_NAQUADAH || mode == FuelMode.NAQUADAH_URANIUM ? 10 : 0,
                mode == FuelMode.RICH_NAQUADAH ? 1000 : 2000, upgrades, liquid, 1, 1, benchmark(10, 1));
    }
    @Test void fissileIncludesAuxiliaryProductionAndSeparatorEnergy() {
        var plan = plan(FuelMode.FISSILE, FuelFeed.RAW, 0, false);
        assertEquals(new FuelBatchCosts.Plan(2, 0, 10, 1, 0, 2000, 0, 0, 0, 57400, 100), plan);
        var chemical = plan(FuelMode.FISSILE, FuelFeed.CHEMICAL, 0, false);
        assertEquals(1000, chemical.hydrofluoricAcid());
        assertEquals(30800, chemical.energy());
        assertEquals(40, chemical.ticks());
        assertEquals(0, chemical.water());
    }
    @Test void naquadahUraniumIncludesOsmiumRecoveryAndRoundsWholeItems() {
        var raw = plan(FuelMode.NAQUADAH_URANIUM, FuelFeed.RAW, 0, false);
        assertEquals(61, raw.fluorite()); assertEquals(610, raw.sulfur());
        assertEquals(10, raw.osmium()); assertEquals(162000, raw.water()); assertEquals(6100, raw.ticks());
        var direct = plan(FuelMode.NAQUADAH_URANIUM, FuelFeed.CHEMICAL, 0, false);
        assertEquals(60500, direct.hydrofluoricAcid()); assertEquals(2000, direct.osmiumChemical());
        assertEquals(20000, direct.oxygen()); assertEquals(0, direct.osmium()); assertEquals(200, direct.ticks());
    }
    @Test void eightChemicalUpgradesReduceDissolutionAndRecoveryConsumption() {
        var raw = plan(FuelMode.NAQUADAH_URANIUM, FuelFeed.RAW, 8, false);
        assertEquals(7, raw.fluorite()); assertEquals(7, raw.sulfur()); assertEquals(5400, raw.water());
        assertEquals(10, raw.osmium()); assertEquals(200, raw.ticks());
        var direct = plan(FuelMode.NAQUADAH_URANIUM, FuelFeed.CHEMICAL, 8, false);
        assertEquals(6500, direct.hydrofluoricAcid()); assertEquals(2000, direct.oxygen());
    }
    @Test void richNaquadahIncludesAcidAndIonExtraction() {
        var plan = plan(FuelMode.RICH_NAQUADAH, FuelFeed.RAW, 0, false);
        assertEquals(60, plan.fluorite()); assertEquals(600, plan.sulfur());
        assertEquals(120000, plan.water()); assertEquals(6000, plan.ticks());
        var upgraded = plan(FuelMode.RICH_NAQUADAH, FuelFeed.RAW, 8, false);
        assertEquals(6, upgraded.fluorite()); assertEquals(6, upgraded.sulfur());
        assertEquals(1200, upgraded.water()); assertEquals(100, upgraded.ticks());
    }
    @Test void liquidOutputSavesFinalVaporizationEnergy() {
        var gas = plan(FuelMode.RICH_URANIUM, FuelFeed.CHEMICAL, 0, false);
        var liquid = plan(FuelMode.RICH_URANIUM, FuelFeed.CHEMICAL, 0, true);
        assertEquals(50820, gas.energy()); assertEquals(30820, liquid.energy());
        assertEquals(gas.ticks(), liquid.ticks());
    }
    @ParameterizedTest @EnumSource(FuelMode.class) void chemicalUpgradeConsumptionIsMonotone(FuelMode mode) {
        long previousEnergy = Long.MAX_VALUE; int previousSulfur = Integer.MAX_VALUE; long previousOxygen = Long.MAX_VALUE;
        for (int upgrades = 0; upgrades <= 8; upgrades++) {
            var raw = plan(mode, FuelFeed.RAW, upgrades, false);
            var chemical = plan(mode, FuelFeed.CHEMICAL, upgrades, false);
            assertTrue(raw.energy() <= previousEnergy); assertTrue(raw.sulfur() <= previousSulfur);
            assertTrue(chemical.oxygen() <= previousOxygen);
            previousEnergy = raw.energy(); previousSulfur = raw.sulfur(); previousOxygen = chemical.oxygen();
        }
    }
    @Test void liveMultiplierConversionAndPackScalesAreApplied() {
        var base = plan(FuelMode.FISSILE, FuelFeed.RAW, 0, false);
        var scaled = FuelBatchCosts.calculate(FuelMode.FISSILE, FuelFeed.RAW, 2, 0, 2000, 0, false, 1.5, 0.75, benchmark(10, 0.4));
        assertEquals(Math.ceil(base.energy() * 0.4 * 1.5), scaled.energy()); assertEquals(75, scaled.ticks());
        var slower = FuelBatchCosts.calculate(FuelMode.FISSILE, FuelFeed.RAW, 2, 0, 2000, 0, false, 1, 1, benchmark(1, 1));
        assertEquals(400, slower.ticks()); assertEquals(200, slower.water());
    }
    @Test void invalidAndOverflowingBatchParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> FuelBatchCosts.calculate(FuelMode.FISSILE, FuelFeed.RAW, 2, 0, 0, 0, false, 1, 1, benchmark(10, 1)));
        assertThrows(IllegalArgumentException.class, () -> FuelBatchCosts.calculate(FuelMode.FISSILE, FuelFeed.RAW, 2, 0, 2000, 9, false, 1, 1, benchmark(10, 1)));
        assertThrows(IllegalArgumentException.class, () -> FuelBatchCosts.calculate(FuelMode.FISSILE, FuelFeed.RAW, 2, 0, 2000, 0, false, Double.NaN, 1, benchmark(10, 1)));
        assertThrows(ArithmeticException.class, () -> FuelBatchCosts.calculate(FuelMode.RICH_NAQUADAH, FuelFeed.RAW, 0, 4096, 1000, 0, false, 1, 1, benchmark(Integer.MAX_VALUE, 1)));
    }
}
