package xiabis.modpack.toolbox.crafting;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * Shapeless recipe for the tenacity upgrade template.
 *
 * <p>The omni tool is the catalyst and is <em>not</em> consumed, so it comes back in the
 * remaining-items list; the iron blocks are consumed normally. Written by hand because 1.20.1's
 * {@code ShapelessRecipe} cannot return one of its ingredients.
 */
public class TenacityTemplateRecipe implements CraftingRecipe {
    private final Ingredient tool;
    private final Ingredient block;
    private final int blockCount;

    public TenacityTemplateRecipe(Ingredient tool, Ingredient block, int blockCount) {
        this.tool = tool;
        this.block = block;
        this.blockCount = blockCount;
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        int tools = 0;
        int blocks = 0;
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (this.tool.test(stack)) {
                tools++;
            } else if (this.block.test(stack)) {
                blocks += stack.getCount();
            } else {
                return false;
            }
        }
        return tools == 1 && blocks == this.blockCount;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        return new ItemStack(ModItems.TENACITY_UPGRADE_SMITHING_TEMPLATE.get());
    }

    /** Keeps the omni tool; the iron blocks are consumed. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (!stack.isEmpty() && this.tool.test(stack)) {
                remaining.set(slot, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(ModItems.TENACITY_UPGRADE_SMITHING_TEMPLATE.get());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation("xiabis_modpack_toolbox", "tenacity_template");
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TENACITY_TEMPLATE.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    /** The recipe book cannot model the "tool is kept" rule. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<TenacityTemplateRecipe> {
        @Override
        public TenacityTemplateRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient tool = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "tool"));
            Ingredient block = Ingredient.fromJson(GsonHelper.getAsJsonObject(json, "block"));
            int count = GsonHelper.getAsInt(json, "block_count", 2);
            return new TenacityTemplateRecipe(tool, block, count);
        }

        @Override
        public TenacityTemplateRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new TenacityTemplateRecipe(Ingredient.fromNetwork(buffer), Ingredient.fromNetwork(buffer),
                    buffer.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, TenacityTemplateRecipe recipe) {
            recipe.tool.toNetwork(buffer);
            recipe.block.toNetwork(buffer);
            buffer.writeVarInt(recipe.blockCount);
        }
    }
}
