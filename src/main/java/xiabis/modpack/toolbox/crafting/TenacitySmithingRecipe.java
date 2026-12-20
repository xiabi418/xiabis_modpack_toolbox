package xiabis.modpack.toolbox.crafting;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * Smithing recipe that makes any item unbreakable.
 *
 * <p>The result is not a fixed item: it is the base stack with the vanilla {@code Unbreakable} tag
 * added, so enchantments, durability and custom data survive. The template and the addition are
 * consumed, the base is kept.
 */
public class TenacitySmithingRecipe implements SmithingRecipe {
    /** Vanilla's tag name; 1.20.1 has no DataComponents. */
    private static final String UNBREAKABLE_TAG = "Unbreakable";

    private final Ingredient template;
    private final Ingredient addition;

    public TenacitySmithingRecipe(Ingredient template, Ingredient addition) {
        this.template = template;
        this.addition = addition;
    }

    @Override
    public boolean matches(Container input, Level level) {
        // Slots: 0 template, 1 base, 2 addition. Any non-empty base is accepted.
        return this.template.test(input.getItem(0))
                && !input.getItem(1).isEmpty()
                && this.addition.test(input.getItem(2));
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        ItemStack result = input.getItem(1).copy();
        CompoundTag tag = result.getOrCreateTag();
        tag.putBoolean(UNBREAKABLE_TAG, true);
        return result;
    }

    /** Only a preview; the real result depends on the base slot. */
    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(Items.IRON_PICKAXE);
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return this.template.test(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return !stack.isEmpty();
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return this.addition.test(stack);
    }

    /** The result varies with the input, so the recipe book must not model it. */
    @Override
    public boolean isIncomplete() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation("xiabis_modpack_toolbox", "tenacity_smithing");
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TENACITY_SMITHING.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.SMITHING;
    }

    public static class Serializer implements RecipeSerializer<TenacitySmithingRecipe> {
        @Override
        public TenacitySmithingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient template = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "template"));
            Ingredient addition = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "addition"));
            return new TenacitySmithingRecipe(template, addition);
        }

        @Override
        public TenacitySmithingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new TenacitySmithingRecipe(Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, TenacitySmithingRecipe recipe) {
            recipe.template.toNetwork(buffer);
            recipe.addition.toNetwork(buffer);
        }
    }
}
