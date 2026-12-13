package xiabis.modpack.toolbox.crafting;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModEnchantments;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * A shapeless recipe that turns a book into the unbreakable enchanted book.
 *
 * <p>One ingredient must be the omni tool or the omni weapon; that item is <em>not</em> consumed, so
 * the recipe returns it in the remaining-items list. The book is consumed as usual.
 */
public class UnbreakableBookRecipe implements CraftingRecipe {
    private final Ingredient book;
    private final Ingredient carrier;

    public UnbreakableBookRecipe(Ingredient book, Ingredient carrier) {
        this.book = book;
        this.carrier = carrier;
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        boolean book = false;
        boolean carrier = false;
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (this.book.test(stack) && !book) {
                book = true;
            } else if (this.carrier.test(stack) && !carrier) {
                carrier = true;
            } else {
                // Any other item, or a second copy of one of the two, breaks the match.
                return false;
            }
        }
        return book && carrier;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack result = new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(result,
                new EnchantmentInstance(ModEnchantments.UNBREAKABLE.get(), 1));
        return result;
    }

    /** Only the book is consumed; the tool or weapon comes back untouched. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (!stack.isEmpty() && this.carrier.test(stack)) {
                ItemStack kept = stack.copy();
                kept.setCount(1);
                remaining.set(slot, kept);
            }
        }
        return remaining;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        ItemStack result = new ItemStack(net.minecraft.world.item.Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(result,
                new EnchantmentInstance(ModEnchantments.UNBREAKABLE.get(), 1));
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.UNBREAKABLE_BOOK.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation("xiabis_modpack_toolbox", "unbreakable_book");
    }

    /** Keeps the recipe out of the recipe book, which cannot model the "tool is kept" rule. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<UnbreakableBookRecipe> {
        @Override
        public UnbreakableBookRecipe fromJson(ResourceLocation id, JsonObject json) {
            // Ingredient.fromJson accepts both a single object and an array of alternatives.
            Ingredient book = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "book"));
            Ingredient carrier = Ingredient.fromJson(json.get("carrier"));
            return new UnbreakableBookRecipe(book, carrier);
        }

        @Override
        public UnbreakableBookRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new UnbreakableBookRecipe(Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, UnbreakableBookRecipe recipe) {
            recipe.book.toNetwork(buffer);
            recipe.carrier.toNetwork(buffer);
        }
    }
}
