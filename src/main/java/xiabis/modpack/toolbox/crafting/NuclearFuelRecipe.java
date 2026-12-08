package xiabis.modpack.toolbox.crafting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.fuel.FuelFeed;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.registry.ModRecipes;

/** Batch definitions use registry names and primitives so Mekanism remains optional. */
public record NuclearFuelRecipe(FuelMode mode, FuelFeed feed, int uranium, int naquadah, int output,
                                double energyScale, double timeScale) implements Recipe<RecipeInput> {
    private static final Codec<FuelMode> MODE = Codec.STRING.comapFlatMap(id -> {
        try { return DataResult.success(FuelMode.byId(id)); }
        catch (IllegalArgumentException error) { return DataResult.error(error::getMessage); }
    }, FuelMode::id);
    private static final Codec<FuelFeed> FEED = Codec.STRING.comapFlatMap(id -> {
        try { return DataResult.success(FuelFeed.byId(id)); }
        catch (IllegalArgumentException error) { return DataResult.error(error::getMessage); }
    }, FuelFeed::id);
    private static final Codec<Double> SCALE = Codec.DOUBLE.validate(value -> Double.isFinite(value) && value > 0 && value <= 1000
            ? DataResult.success(value) : DataResult.error(() -> "Fuel cost scale must be finite and in (0, 1000]"));
    public static final MapCodec<NuclearFuelRecipe> CODEC = RecordCodecBuilder.<NuclearFuelRecipe>mapCodec(instance -> instance.group(
            MODE.fieldOf("mode").forGetter(NuclearFuelRecipe::mode), FEED.fieldOf("feed").forGetter(NuclearFuelRecipe::feed),
            Codec.intRange(0, 4096).optionalFieldOf("uranium", 0).forGetter(NuclearFuelRecipe::uranium),
            Codec.intRange(0, 4096).optionalFieldOf("naquadah", 0).forGetter(NuclearFuelRecipe::naquadah),
            Codec.intRange(1, 1_024_000).fieldOf("output").forGetter(NuclearFuelRecipe::output),
            SCALE.optionalFieldOf("energy_scale", 1.0).forGetter(NuclearFuelRecipe::energyScale),
            SCALE.optionalFieldOf("time_scale", 1.0).forGetter(NuclearFuelRecipe::timeScale)
    ).apply(instance, NuclearFuelRecipe::new)).validate(recipe -> {
        boolean valid = switch (recipe.mode) {
            case FISSILE, RICH_URANIUM -> recipe.uranium > 0 && recipe.naquadah == 0;
            case RICH_NAQUADAH -> recipe.naquadah > 0 && recipe.uranium == 0;
            case NAQUADAH_URANIUM -> recipe.uranium > 0 && recipe.naquadah > 0;
        };
        return valid ? DataResult.success(recipe) : DataResult.error(() -> "Fuel mode requires matching primary materials");
    });
    @Override public boolean matches(RecipeInput input, Level level) { return false; }
    @Override public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.NUCLEAR_FUEL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.NUCLEAR_FUEL_TYPE.get(); }
    public static final class Serializer implements RecipeSerializer<NuclearFuelRecipe> {
        @Override public MapCodec<NuclearFuelRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, NuclearFuelRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    }
}
