package xiabis.modpack.toolbox.compat.mekanism;

import java.util.EnumMap;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.block.attribute.AttributeEnergy;
import mekanism.common.config.MekanismConfig;
import mekanism.common.util.UnitDisplayUtils.EnergyUnit;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import xiabis.modpack.toolbox.fuel.FuelBatchCosts;
import xiabis.modpack.toolbox.fuel.FuelBatchCosts.Stage;

/** Reads live upstream energy settings, including the reaction recipe's extra energy. */
public final class FuelBenchmark {
    private FuelBenchmark() { }
    public static FuelBatchCosts.Benchmark read() {
        EnumMap<Stage, Long> costs = new EnumMap<>(Stage.class);
        costs.put(Stage.ENRICH, usage("mekanism:enrichment_chamber", 50));
        costs.put(Stage.OXIDIZE, usage("mekanism:chemical_oxidizer", 200));
        costs.put(Stage.DISSOLVE, usage("mekanism:chemical_dissolution_chamber", 400));
        costs.put(Stage.INFUSE, usage("mekanism:chemical_infuser", 200));
        costs.put(Stage.ROTARY, usage("mekanism:rotary_condensentrator", 200));
        costs.put(Stage.CENTRIFUGE, usage("mekanism:isotopic_centrifuge", 200));
        costs.put(Stage.ELECTROLYZE, usage("mekanism:electrolytic_separator", 400));
        costs.put(Stage.PUMP, usage("mekanism_extras:advanced_electric_pump", usage("mekanism:electric_pump", 100)));
        costs.put(Stage.REACT, Math.addExact(usage("mekanism:pressurized_reaction_chamber", 5), 1000));
        costs.put(Stage.PURIFY, usage("mekanism:purification_chamber", 200));
        costs.put(Stage.CRUSH, usage("mekanism:crusher", 50));
        return new FuelBatchCosts.Benchmark(MekanismConfig.general.maxUpgradeMultiplier.get(),
                1.0 / EnergyUnit.FORGE_ENERGY.getConversion(), costs);
    }
    private static long usage(String id, long fallback) {
        AttributeEnergy energy = Attribute.get(BuiltInRegistries.BLOCK.get(new net.minecraft.resources.ResourceLocation(id)), AttributeEnergy.class);
        return energy == null ? fallback : energy.getUsage();
    }
}
