package xiabis.modpack.toolbox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModRecipes;

/** Development-only integration suite, run with Mek+Extras, Mek alone, and neither. */
@GameTestHolder(XmtMod.MOD_ID)
public final class FuelGameTests {
    @GameTestGenerator public static List<TestFunction> tests() {
        List<TestFunction> tests = new ArrayList<>();
        tests.add(test("optional_registration", helper -> {
            boolean mekanism = ModList.get().isLoaded("mekanism");
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(XmtMod.id("nuclear_fuel_synthesizer")) == mekanism, "Conditional block registration");
            helper.assertTrue((ModBlocks.NUCLEAR_FUEL != null) == mekanism, "Conditional block holder");
            int count = helper.getLevel().getRecipeManager().getAllRecipesFor(ModRecipes.NUCLEAR_FUEL_TYPE.get()).size();
            helper.assertValueEqual(count, !mekanism ? 0 : ModList.get().isLoaded("mekanism_extras") ? 8 : 2, "Loaded fuel recipes");
            helper.succeed();
        }));
        if (ModList.get().isLoaded("mekanism")) tests.addAll(MekanismFuelTests.tests());
        return tests;
    }
    static TestFunction test(String name, Consumer<GameTestHelper> body) {
        return new TestFunction("fuel", "fuel." + name, XmtMod.MOD_ID + ":empty", 20, 0, true, body);
    }
}
