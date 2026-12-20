package xiabis.modpack.toolbox.registry;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;

import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.crafting.ContainerUpgradeRecipeSerializer;

public final class ModRecipes {
    public static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, XmtMod.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.item.crafting.RecipeType<?>,
            net.minecraft.world.item.crafting.RecipeType<xiabis.modpack.toolbox.crafting.NuclearFuelRecipe>> NUCLEAR_FUEL_TYPE =
            RECIPE_TYPES.register("nuclear_fuel", () -> new net.minecraft.world.item.crafting.RecipeType<>() {
                @Override public String toString() { return XmtMod.MOD_ID + ":nuclear_fuel"; }
            });
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, XmtMod.MOD_ID);

    public static final Supplier<ContainerUpgradeRecipeSerializer> CONTAINER_UPGRADE =
            RECIPE_SERIALIZERS.register("container_upgrade", ContainerUpgradeRecipeSerializer::new);

    public static final Supplier<xiabis.modpack.toolbox.crafting.TenacityTemplateRecipe.Serializer> TENACITY_TEMPLATE =
            RECIPE_SERIALIZERS.register("tenacity_template",
                    xiabis.modpack.toolbox.crafting.TenacityTemplateRecipe.Serializer::new);

    public static final Supplier<xiabis.modpack.toolbox.crafting.TenacitySmithingRecipe.Serializer> TENACITY_SMITHING =
            RECIPE_SERIALIZERS.register("tenacity_smithing",
                    xiabis.modpack.toolbox.crafting.TenacitySmithingRecipe.Serializer::new);

    public static final Supplier<xiabis.modpack.toolbox.crafting.NuclearFuelRecipe.Serializer> NUCLEAR_FUEL_SERIALIZER =
            RECIPE_SERIALIZERS.register("nuclear_fuel", xiabis.modpack.toolbox.crafting.NuclearFuelRecipe.Serializer::new);


    private ModRecipes() {
    }
}
