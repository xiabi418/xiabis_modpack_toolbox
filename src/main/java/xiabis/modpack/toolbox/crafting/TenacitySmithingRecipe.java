package xiabis.modpack.toolbox.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.registry.ModRecipes;

/**
 * Smithing recipe that makes any tool unbreakable.
 *
 * <p>Unlike vanilla's transform recipe the result is not a fixed item: it is the base tool with the
 * {@code unbreakable} component added, so enchantments, durability and custom data survive. The
 * template and the addition are consumed, the tool is kept.
 */
public class TenacitySmithingRecipe implements SmithingRecipe {
    private final Ingredient template;
    private final Ingredient addition;

    public TenacitySmithingRecipe(Ingredient template, Ingredient addition) {
        this.template = template;
        this.addition = addition;
    }

    /** Any non-empty stack in the base slot is accepted; the tool itself is the thing upgraded. */
    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return this.template.test(input.template())
                && !input.base().isEmpty()
                && this.addition.test(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack tool = input.base().copy();
        tool.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        return tool;
    }

    /** Only a preview; the real result depends on the tool placed in the base slot. */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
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

    /** The result varies with the input, so the recipe book must not try to model it. */
    @Override
    public boolean isIncomplete() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TENACITY_SMITHING.get();
    }

    public static class Serializer implements RecipeSerializer<TenacitySmithingRecipe> {
        public static final MapCodec<TenacitySmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("template").forGetter(recipe -> recipe.template),
                        Ingredient.CODEC_NONEMPTY.fieldOf("addition").forGetter(recipe -> recipe.addition)
                ).apply(instance, TenacitySmithingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, TenacitySmithingRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<TenacitySmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TenacitySmithingRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static TenacitySmithingRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
            return new TenacitySmithingRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
        }

        private static void toNetwork(RegistryFriendlyByteBuf buffer, TenacitySmithingRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.template);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.addition);
        }
    }
}
