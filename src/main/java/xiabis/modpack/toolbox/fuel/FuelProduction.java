package xiabis.modpack.toolbox.fuel;

/** Fractional production work, settled as complete batches with no credit earned while blocked. */
public final class FuelProduction {
    public static final int DEFAULT_RATE = 1_000;
    public static final int MAX_RATE = 10_000;
    public static final long UNITS_PER_MB = 1_000_000_000L;

    public record Schedule(long perTick, long perBatch) {
        public double rate() { return perTick / (double) UNITS_PER_MB; }
        public double batchTicks() { return perBatch / (double) perTick; }
        public long ticksRemaining(long work) {
            long remaining = perBatch - net.minecraft.util.Mth.clamp(work, 0, perBatch - 1);
            return remaining / perTick + (remaining % perTick == 0 ? 0 : 1);
        }
    }

    private FuelProduction() { }
    public static int clampRate(int rate) { return net.minecraft.util.Mth.clamp(rate, 1, MAX_RATE); }
    public static Schedule schedule(int rate, int output, double timeScale) {
        if (output < 1 || !Double.isFinite(timeScale) || timeScale <= 0) throw new IllegalArgumentException("Invalid production schedule");
        double effectiveRate = Math.min(MAX_RATE, clampRate(rate) / timeScale);
        return new Schedule(Math.max(1, Math.round(effectiveRate * UNITS_PER_MB)), Math.multiplyExact((long) output, UNITS_PER_MB));
    }
}
