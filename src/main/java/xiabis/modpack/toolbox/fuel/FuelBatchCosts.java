package xiabis.modpack.toolbox.fuel;

import java.util.Map;

/** Whole-batch accounting for one fully speed/energy upgraded machine per processing stage. */
public final class FuelBatchCosts {
    public enum Stage { ENRICH, OXIDIZE, DISSOLVE, INFUSE, ROTARY, CENTRIFUGE, ELECTROLYZE, PUMP, REACT, PURIFY, CRUSH }
    public record Benchmark(int upgradeMultiplier, double fePerJoule, Map<Stage, Long> baseJoules) {
        public Benchmark {
            if (upgradeMultiplier < 1 || !Double.isFinite(fePerJoule) || fePerJoule <= 0) throw new IllegalArgumentException("Invalid energy benchmark");
            baseJoules = Map.copyOf(baseJoules);
            for (Stage stage : Stage.values()) if (baseJoules.getOrDefault(stage, -1L) < 0) throw new IllegalArgumentException("Missing energy stage: " + stage);
        }
    }
    public record Plan(int uranium, int naquadah, int sulfur, int fluorite, int osmium, int water,
                       long hydrofluoricAcid, long osmiumChemical, long oxygen, long energy, int ticks) {
        public int material(int slot) {
            return switch (slot) { case 0 -> uranium; case 1 -> naquadah; case 2 -> sulfur; case 3 -> fluorite; case 4 -> osmium; default -> 0; };
        }
        public long chemical(int slot) {
            return switch (slot) { case 0 -> hydrofluoricAcid; case 1 -> osmiumChemical; case 2 -> oxygen; default -> 0; };
        }
    }
    private FuelBatchCosts() { }
    public static Plan calculate(FuelMode mode, FuelFeed feed, int uranium, int naquadah, int output,
                                 int chemicalUpgrades, boolean liquid, double energyScale, double timeScale, Benchmark benchmark) {
        if (uranium < 0 || naquadah < 0 || output < 1 || chemicalUpgrades < 0 || chemicalUpgrades > 8
                || !Double.isFinite(energyScale) || energyScale <= 0 || !Double.isFinite(timeScale) || timeScale <= 0) throw new IllegalArgumentException("Invalid fuel batch");
        boolean reaction = mode == FuelMode.NAQUADAH_URANIUM;
        int multiplier = benchmark.upgradeMultiplier();
        double chemicalMultiplier = Math.pow(multiplier, 2 - chemicalUpgrades / 8.0);
        int dissolveTicks = period(100, multiplier);
        double hfNeeded = uranium * 500.0 + naquadah * 6.0 * dissolveTicks * chemicalMultiplier;
        long hf = ceil(hfNeeded);
        int fluorite = feed == FuelFeed.RAW ? integer(ceil(hfNeeded / 1000)) : 0;
        long sulfuricAcid = ceil(fluorite * dissolveTicks * chemicalMultiplier);
        int sulfur = feed == FuelFeed.RAW ? integer(ceil(sulfuricAcid / 100.0)) : 0;
        // Purification preserves total usage; dissolution uses the statistical mean per tick.
        long recycledShards = reaction ? ceil(output / 200.0) : 0;
        long recycleOxygen = Math.multiplyExact(recycledShards, Math.round(200 * Math.pow(multiplier, 1 - chemicalUpgrades / 8.0)));
        long osmiumGas = reaction ? output : 0;
        int osmium = feed == FuelFeed.RAW ? integer(ceil(osmiumGas / 200.0)) : 0;
        long producedAcid = sulfur * 100L;
        int water = feed == FuelFeed.RAW ? integer(Math.addExact(producedAcid * 2, recycleOxygen * 2)) : 0;
        Accounting accounting = new Accounting(benchmark);
        accounting.progress(Stage.ENRICH, uranium, 200);
        accounting.progress(Stage.OXIDIZE, uranium * 2L, 100);
        accounting.instant(Stage.INFUSE, uranium * 500L);
        accounting.progress(Stage.DISSOLVE, naquadah, 100);
        if (feed == FuelFeed.RAW) {
            accounting.progress(Stage.OXIDIZE, sulfur, 100);
            accounting.progress(Stage.DISSOLVE, fluorite, 100);
            accounting.instant(Stage.INFUSE, ceil(producedAcid / 2.0));
            accounting.instant(Stage.INFUSE, producedAcid);
            accounting.instant(Stage.ROTARY, producedAcid);
            accounting.instant(Stage.ELECTROLYZE, ceil(producedAcid / 2.0) + recycleOxygen);
            accounting.progress(Stage.OXIDIZE, osmium, 100);
        }
        if (mode == FuelMode.FISSILE) accounting.instant(Stage.CENTRIFUGE, output);
        if (reaction) {
            accounting.instant(Stage.INFUSE, ceil(output / 2.0));
            accounting.instant(Stage.ROTARY, output);
            accounting.progress(Stage.REACT, recycledShards, 60);
            accounting.progress(Stage.PURIFY, recycledShards, 200);
            accounting.progress(Stage.CRUSH, recycledShards, 200);
            accounting.progress(Stage.ENRICH, recycledShards, 200);
        }
        if (mode.supportsLiquid()) {
            accounting.instant(Stage.ROTARY, output);
            accounting.progress(Stage.PUMP, ceil(output / 1000.0), 19);
            if (!liquid) accounting.instant(Stage.ROTARY, output);
        }
        return new Plan(uranium, naquadah, sulfur, fluorite, osmium, water,
                feed == FuelFeed.CHEMICAL ? hf : 0, feed == FuelFeed.CHEMICAL ? osmiumGas : 0,
                feed == FuelFeed.CHEMICAL ? recycleOxygen : 0,
                ceil(accounting.joules * benchmark.fePerJoule() * energyScale), integer(Math.max(1, ceil(accounting.ticks * timeScale))));
    }
    private static int period(int ticks, int multiplier) { return Math.max(1, ticks / multiplier); }
    private static long ceil(double value) {
        if (!Double.isFinite(value) || value < 0 || value >= Long.MAX_VALUE) throw new ArithmeticException("Fuel batch overflow");
        return (long) Math.ceil(value);
    }
    private static int integer(long value) { return Math.toIntExact(value); }
    private static final class Accounting {
        private final Benchmark benchmark;
        private double joules;
        private long ticks;
        private Accounting(Benchmark benchmark) { this.benchmark = benchmark; }
        private void progress(Stage stage, long operations, int baseTicks) {
            if (operations == 0) return;
            long work = Math.multiplyExact(operations, period(baseTicks, benchmark.upgradeMultiplier()));
            ticks = Math.max(ticks, work);
            joules += work * (double) benchmark.baseJoules().get(stage) * benchmark.upgradeMultiplier();
        }
        private void instant(Stage stage, long operations) {
            if (operations == 0) return;
            ticks = Math.max(ticks, (operations + 255) / 256);
            joules += operations * (double) benchmark.baseJoules().get(stage) * (stage == Stage.ELECTROLYZE ? 1 : benchmark.upgradeMultiplier());
        }
    }
}
