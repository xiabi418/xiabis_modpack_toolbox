package xiabis.modpack.toolbox.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import java.util.List;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * Shapeless recipe that turns a book into the unbreakable enchanted book.
 *
 * <p>One ingredient must be the omni tool or the omni weapon; that item is <em>not</em> consumed, so
 * it comes back in the remaining-items list. The book is consumed as usual.
 */
public class UnbreakableBookRecipe extends ShapelessRecipe {
    public UnbreakableBookRecipe(CraftingBookCategory category, ItemStack result, List<Ingredient> ingredients) {
        super("", category, result, NonNullList.copyOf(ingredients));
    }

    /** The declared result, used by the codec; the crafting path resolves it with registries. */
    public ItemStack resultStack() {
        return this.getResultItem(null);
    }

    /** Only the book is consumed; the tool or weapon is returned untouched. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            // The carrier is anything that is not a plain book; keep exactly one of it.
            if (!stack.is(Items.BOOK) && !stack.is(Items.WRITABLE_BOOK) && !stack.is(Items.WRITTEN_BOOK)) {
                remaining.set(slot, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.UNBREAKABLE_BOOK.get();
    }

    public static class Serializer implements RecipeSerializer<UnbreakableBookRecipe> {
        public static final MapCodec<UnbreakableBookRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                                .forGetter(recipe -> recipe.category()),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(UnbreakableBookRecipe::resultStack),
                        Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients")
                                .forGetter(recipe -> recipe.getIngredients())
                ).apply(instance, UnbreakableBookRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, UnbreakableBookRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<UnbreakableBookRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, UnbreakableBookRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static UnbreakableBookRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
            ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
            int size = buffer.readVarInt();
            List<Ingredient> ingredients = new java.util.ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                ingredients.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
            }
            return new UnbreakableBookRecipe(category, result, ingredients);
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, UnbreakableBookRecipe recipe) {
            buffer.writeEnum(recipe.category());
            ItemStack.STREAM_CODEC.encode(buffer, recipe.getResultItem(null));
            buffer.writeVarInt(recipe.getIngredients().size());
            for (Ingredient ingredient : recipe.getIngredients()) {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
            }
        }
    }
}
