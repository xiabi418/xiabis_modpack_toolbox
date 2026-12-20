package xiabis.modpack.toolbox.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * Shapeless recipe for the tenacity upgrade template.
 *
 * <p>The omni tool is the catalyst and is <em>not</em> consumed, so it comes back in the
 * remaining-items list; the iron blocks are consumed normally.
 */
public class TenacityTemplateRecipe extends ShapelessRecipe {
    public TenacityTemplateRecipe(CraftingBookCategory category, ItemStack result, List<Ingredient> ingredients) {
        super("", category, result, NonNullList.copyOf(ingredients));
    }

    /** The declared result, used by the codec. */
    public ItemStack resultStack() {
        return this.getResultItem(null);
    }

    /** Keeps the omni tool; everything else is consumed. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (!stack.isEmpty() && stack.is(ModItems.OMNI_TOOL.get())) {
                remaining.set(slot, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TENACITY_TEMPLATE.get();
    }

    public static class Serializer implements RecipeSerializer<TenacityTemplateRecipe> {
        public static final MapCodec<TenacityTemplateRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                                .forGetter(recipe -> recipe.category()),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.resultStack()),
                        Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients")
                                .forGetter(recipe -> recipe.getIngredients())
                ).apply(instance, TenacityTemplateRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, TenacityTemplateRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<TenacityTemplateRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TenacityTemplateRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static TenacityTemplateRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
            int size = buffer.readVarInt();
            List<Ingredient> ingredients = new java.util.ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }
            return new TenacityTemplateRecipe(category, result, ingredients);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, TenacityTemplateRecipe recipe) {
            buffer.writeEnum(recipe.category());
            ItemStack.STREAM_CODEC.encode(buffer, recipe.getResultItem(null));
            buffer.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }
        }
    }
}
