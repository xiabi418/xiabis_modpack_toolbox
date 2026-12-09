package xiabis.modpack.toolbox.crafting;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModRecipes;
import xiabis.modpack.toolbox.util.StorageUpgradeSupport;

/**
 * A normal shaped recipe that carries the "storage identity" of the container placed in its grid over to the
 * result.
 *
 * <p>On 1.20.1 Sophisticated Backpacks / Sophisticated Storage keep their stored inventory in the stack's NBT
 * rather than in an item component, so copying the container's tag (minus the slot counts the recipe declares)
 * preserves both the contents and the wooden look of a barrel.
 */
public class ContainerUpgradeRecipe implements CraftingRecipe {
    /** Recipe keys that must win over the input's own values. */
    private static final String[] KEEP_FROM_RECIPE = {"number_of_inventory_slots", "number_of_upgrade_slots", "custom_name"};

    private final ShapedRecipe compose;

    public ContainerUpgradeRecipe(ShapedRecipe compose) {
        this.compose = compose;
    }

    public ShapedRecipe getCompose() {
        return this.compose;
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return this.compose.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack result = this.compose.assemble(input, registries);
        ItemStack container = findContainer(input);
        if (!container.isEmpty() && !result.isEmpty()) {
            inheritTag(container, result);
            StorageUpgradeSupport.applyDisplayName(result);
        }
        return result;
    }

    private static void inheritTag(ItemStack container, ItemStack result) {
        CompoundTag source = container.getTag();
        if (source == null) {
            return;
        }
        CompoundTag copy = source.copy();
        for (String keep : KEEP_FROM_RECIPE) {
            copy.remove(keep);
        }
        CompoundTag target = result.getOrCreateTag();
        for (String key : copy.getAllKeys()) {
            if (!target.contains(key)) {
                target.put(key, copy.get(key).copy());
            }
        }
    }

    /**
     * The container is the single ingredient of the pattern that is not a diamond block; the recipes are only
     * ever laid out as a ring of diamond blocks around it.
     */
    private static ItemStack findContainer(CraftingContainer input) {
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty() || stack.is(Items.DIAMOND_BLOCK)) {
                continue;
            }
            return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return this.compose.getResultItem(registries);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        return this.compose.getRemainingItems(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return this.compose.canCraftInDimensions(width, height);
    }

    @Override
    public CraftingBookCategory category() {
        return this.compose.category();
    }

    @Override
    public String getGroup() {
        return this.compose.getGroup();
    }

    @Override
    public boolean showNotification() {
        return this.compose.showNotification();
    }

    @Override
    public net.minecraft.resources.ResourceLocation getId() {
        return new net.minecraft.resources.ResourceLocation("xiabis_modpack_toolbox", "container_upgrade");
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CONTAINER_UPGRADE.get();
    }

    @Override
    public RecipeType<?> getType() {
        return RecipeType.CRAFTING;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }
}
