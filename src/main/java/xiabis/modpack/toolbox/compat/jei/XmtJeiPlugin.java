package xiabis.modpack.toolbox.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.client.OmniArmorScreen;

/**
 * Registers the JEI ghost handlers. Only loaded when JEI is installed.
 */
@JeiPlugin
public class XmtJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return XmtMod.id("jei_plugin");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(OmniArmorScreen.class, new ArmorGhostHandler());
        if (ModList.get().isLoaded("mekanism")) xiabis.modpack.toolbox.compat.mekanism.NuclearFuelJei.gui(registration);
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        if (ModList.get().isLoaded("mekanism")) xiabis.modpack.toolbox.compat.mekanism.NuclearFuelJei.categories(registration);
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        if (ModList.get().isLoaded("mekanism")) xiabis.modpack.toolbox.compat.mekanism.NuclearFuelJei.recipes(registration);
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (ModList.get().isLoaded("mekanism")) xiabis.modpack.toolbox.compat.mekanism.NuclearFuelJei.catalysts(registration);
    }
}
