package xiabis.modpack.toolbox.crafting;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import xiabis.modpack.toolbox.fuel.FuelFeed;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.registry.ModRecipes;

/** Batch definitions use registry names and primitives so Mekanism remains optional. */
public record NuclearFuelRecipe(FuelMode mode, FuelFeed feed, int uranium, int naquadah, int output,
                                double energyScale, double timeScale) implements Recipe<Container> {
    private static final double MAX_SCALE = 1000.0D;

    private static void validate(NuclearFuelRecipe recipe) {
        boolean valid = switch (recipe.mode) {
            case FISSILE, RICH_URANIUM -> recipe.uranium > 0 && recipe.naquadah == 0;
            case RICH_NAQUADAH -> recipe.naquadah > 0 && recipe.uranium == 0;
            case NAQUADAH_URANIUM -> recipe.uranium > 0 && recipe.naquadah > 0;
        };
        if (!valid) {
            throw new IllegalArgumentException("Fuel mode requires matching primary materials");
        }
        if (!(recipe.energyScale > 0.0D) || recipe.energyScale > MAX_SCALE
                || !(recipe.timeScale > 0.0D) || recipe.timeScale > MAX_SCALE) {
            throw new IllegalArgumentException("Fuel cost scale must be finite and in (0, 1000]");
        }
    }

    @Override public boolean matches(Container input, Level level) { return false; }
    @Override public ItemStack assemble(Container input, RegistryAccess registries) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public ItemStack getResultItem(RegistryAccess registries) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public net.minecraft.resources.ResourceLocation getId() { return new net.minecraft.resources.ResourceLocation("xiabis_modpack_toolbox", "nuclear_fuel"); }

    @Override public RecipeSerializer<?> getSerializer() { return ModRecipes.NUCLEAR_FUEL_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return ModRecipes.NUCLEAR_FUEL_TYPE.get(); }

    public static final class Serializer implements RecipeSerializer<NuclearFuelRecipe> {
        @Override
        public NuclearFuelRecipe fromJson(ResourceLocation id, JsonObject json) {
            FuelMode mode = FuelMode.byId(json.get("mode").getAsString());
            FuelFeed feed = FuelFeed.byId(json.get("feed").getAsString());
            int uranium = json.has("uranium") ? json.get("uranium").getAsInt() : 0;
            int naquadah = json.has("naquadah") ? json.get("naquadah").getAsInt() : 0;
            int output = json.get("output").getAsInt();
            double energyScale = json.has("energy_scale") ? json.get("energy_scale").getAsDouble() : 1.0D;
            double timeScale = json.has("time_scale") ? json.get("time_scale").getAsDouble() : 1.0D;
            NuclearFuelRecipe recipe = new NuclearFuelRecipe(mode, feed, uranium, naquadah, output,
                    energyScale, timeScale);
            validate(recipe);
            return recipe;
        }

        @Override
        public NuclearFuelRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            FuelMode mode = FuelMode.values()[buffer.readVarInt()];
            FuelFeed feed = FuelFeed.values()[buffer.readVarInt()];
            return new NuclearFuelRecipe(mode, feed, buffer.readVarInt(), buffer.readVarInt(),
                    buffer.readVarInt(), buffer.readDouble(), buffer.readDouble());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, NuclearFuelRecipe recipe) {
            buffer.writeVarInt(recipe.mode().ordinal());
            buffer.writeVarInt(recipe.feed().ordinal());
            buffer.writeVarInt(recipe.uranium());
            buffer.writeVarInt(recipe.naquadah());
            buffer.writeVarInt(recipe.output());
            buffer.writeDouble(recipe.energyScale());
            buffer.writeDouble(recipe.timeScale());
        }
    }
}
