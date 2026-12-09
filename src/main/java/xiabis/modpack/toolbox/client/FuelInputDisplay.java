package xiabis.modpack.toolbox.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import xiabis.modpack.toolbox.fuel.FuelBatchCosts;
import xiabis.modpack.toolbox.menu.NuclearFuelMenu;

/** Ordered batch inputs shared by the machine screen and JEI. */
public final class FuelInputDisplay {
    public static final String PREFIX = "gui.xiabis_modpack_toolbox.nuclear_fuel.";
    public static final String[] MATERIALS = { "mekanism:ingot_uranium", "mekanism_extras:ingot_naquadah", "mekanism:dust_sulfur", "mekanism:fluorite_gem", "mekanism:dust_osmium" };
    public static final String[] CHEMICALS = { "mekanism:hydrofluoric_acid", "mekanism:osmium", "mekanism:oxygen" };
    public enum Kind { ITEM, WATER, CHEMICAL }
    public record Input(Kind kind, int index, long amount, long stored) {
        public Component name() {
            return switch (kind) {
                case ITEM -> materialName(index);
                case WATER -> Component.translatable(PREFIX + "input.water");
                case CHEMICAL -> Component.translatable(PREFIX + "input.chemical." + index);
            };
        }
        public String quantity() { return amount + (kind == Kind.ITEM ? "" : " mB"); }
        public String stock() { return stored + (kind == Kind.ITEM ? "" : " mB"); }
    }
    private FuelInputDisplay() { }
    public static ItemStack material(int index) { return new ItemStack(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(MATERIALS[index]))); }
    public static Component materialName(int index) {
        ItemStack stack = material(index);
        return stack.isEmpty() ? Component.translatable(PREFIX + "material." + index) : stack.getHoverName();
    }
    public static List<Input> inputs(NuclearFuelMenu menu) {
        List<Input> inputs = new ArrayList<>();
        for (int index = 0; index < 5; index++) add(inputs, Kind.ITEM, index, menu.value(22 + index), menu.value(17 + index));
        add(inputs, Kind.WATER, 0, menu.value(9), menu.value(8));
        for (int index = 0; index < 3; index++) add(inputs, Kind.CHEMICAL, index, menu.value(30 + index), menu.value(27 + index));
        return inputs;
    }
    public static List<Input> inputs(FuelBatchCosts.Plan plan) {
        List<Input> inputs = new ArrayList<>();
        for (int index = 0; index < 5; index++) add(inputs, Kind.ITEM, index, plan.material(index), 0);
        add(inputs, Kind.WATER, 0, plan.water(), 0);
        for (int index = 0; index < 3; index++) add(inputs, Kind.CHEMICAL, index, plan.chemical(index), 0);
        return inputs;
    }
    private static void add(List<Input> inputs, Kind kind, int index, long amount, long stored) {
        if (amount > 0) inputs.add(new Input(kind, index, amount, stored));
    }
}
