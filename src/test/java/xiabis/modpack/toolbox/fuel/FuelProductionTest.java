package xiabis.modpack.toolbox.fuel;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FuelProductionTest {
    @Test void defaultAndMaximumApplyToBothBatchSizes() {
        for (int output : new int[] { 1000, 2000 }) {
            var normal = FuelProduction.schedule(1000, output, 1);
            assertEquals(output / 1000, normal.ticksRemaining(0));
            var maximum = FuelProduction.schedule(10000, output, 1);
            assertEquals(10000 / output, maximum.perTick() / maximum.perBatch());
            assertEquals(10000, maximum.rate());
        }
    }
    @Test void fractionalRatesPreserveLongTermThroughput() {
        var schedule = FuelProduction.schedule(333, 2000, 1);
        long work = 0, output = 0;
        for (int tick = 0; tick < 2000; tick++) {
            work += schedule.perTick();
            output += work / schedule.perBatch() * 2000;
            work %= schedule.perBatch();
        }
        assertEquals(666000, output); assertEquals(0, work);
        assertEquals(7, schedule.ticksRemaining(0));
    }
    @Test void packTimeScaleChangesRateWithinTheProductionCap() {
        assertEquals(500, FuelProduction.schedule(1000, 2000, 2).rate());
        assertEquals(2000, FuelProduction.schedule(1000, 2000, 0.5).rate());
        assertEquals(10000, FuelProduction.schedule(10000, 2000, 0.5).rate());
        assertTrue(FuelProduction.schedule(1, 2000, Integer.MAX_VALUE).perTick() > 0);
    }
    @Test void invalidRatesAreClampedAndInvalidRecipesRejected() {
        assertEquals(1, FuelProduction.clampRate(Integer.MIN_VALUE));
        assertEquals(10000, FuelProduction.clampRate(Integer.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> FuelProduction.schedule(1000, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> FuelProduction.schedule(1000, 1000, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> FuelProduction.schedule(1000, 1000, 0));
    }
    @Test void largeBatchWorkAndTickAdditionFitLongCounters() {
        var schedule = FuelProduction.schedule(10000, Integer.MAX_VALUE, 1);
        assertDoesNotThrow(() -> Math.addExact(schedule.perBatch() - 1, schedule.perTick()));
        assertEquals(214749, schedule.ticksRemaining(0));
    }
}
