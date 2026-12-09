package xiabis.modpack.toolbox.crafting;

import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/** Reads/writes {@link ContainerUpgradeRecipe} as a plain shaped recipe so recipe viewers can render it. */
public class ContainerUpgradeRecipeSerializer implements RecipeSerializer<ContainerUpgradeRecipe> {
    @SuppressWarnings("unchecked")
    private static RecipeSerializer<ShapedRecipe> shaped() {
        return (RecipeSerializer<ShapedRecipe>) RecipeSerializer.SHAPED_RECIPE;
    }

    @Override
    public ContainerUpgradeRecipe fromJson(ResourceLocation id, JsonObject json) {
        return new ContainerUpgradeRecipe(shaped().fromJson(id, json));
    }

    @Override
    public ContainerUpgradeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
        return new ContainerUpgradeRecipe(shaped().fromNetwork(id, buffer));
    }

    @Override
    public void toNetwork(FriendlyByteBuf buffer, ContainerUpgradeRecipe recipe) {
        shaped().toNetwork(buffer, recipe.getCompose());
    }
}
