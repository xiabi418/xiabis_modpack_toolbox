package xiabis.modpack.toolbox.compat.mekanism;

import java.util.ArrayList;
import java.util.List;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity;
import xiabis.modpack.toolbox.client.NuclearFuelScreen;
import xiabis.modpack.toolbox.client.FuelInputDisplay;
import xiabis.modpack.toolbox.crafting.NuclearFuelRecipe;
import xiabis.modpack.toolbox.fuel.BulkFuelInventory;
import xiabis.modpack.toolbox.fuel.FuelBatchCosts;
import xiabis.modpack.toolbox.fuel.FuelProduction;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModRecipes;

/** JEI examples at zero/eight chemical upgrades; the machine shows intermediate upgrade counts live. */
public final class NuclearFuelJei {
    private static final String PREFIX = "gui.xiabis_modpack_toolbox.nuclear_fuel.";
    private static final RecipeType<Display> TYPE = RecipeType.create(XmtMod.MOD_ID, "nuclear_fuel", Display.class);
    public record Display(ResourceLocation id, NuclearFuelRecipe recipe, int upgrades, boolean liquid, FuelBatchCosts.Plan plan) { }
    private NuclearFuelJei() { }
    public static void categories(IRecipeCategoryRegistration registration) { registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper())); }
    public static void catalysts(IRecipeCatalystRegistration registration) { registration.addRecipeCatalyst(new ItemStack(ModBlocks.NUCLEAR_FUEL.get()), TYPE); }
    public static void gui(IGuiHandlerRegistration registration) { registration.addRecipeClickArea(NuclearFuelScreen.class, 12, 166, 208, 2, TYPE); }
    public static void recipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        List<Display> displays = new ArrayList<>();
        var benchmark = FuelBenchmark.read();
        for (var holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.NUCLEAR_FUEL_TYPE.get())) {
            var recipe = holder.value();
            for (int upgrades : new int[] { 0, 8 }) for (boolean liquid : recipe.mode().supportsLiquid() ? new boolean[] { false, true } : new boolean[] { false }) {
                try {
                    var plan = FuelBatchCosts.calculate(recipe.mode(), recipe.feed(), recipe.uranium(), recipe.naquadah(), recipe.output(),
                            upgrades, liquid, recipe.energyScale(), recipe.timeScale(), benchmark);
                    displays.add(new Display(holder.id(), recipe, upgrades, liquid, plan));
                } catch (ArithmeticException | IllegalArgumentException error) {
                    XmtMod.LOGGER.warn("Cannot display nuclear fuel recipe {}: {}", holder.id(), error.getMessage());
                }
            }
        }
        registration.addRecipes(TYPE, displays);
    }
    private static final class Category implements IRecipeCategory<Display> {
        private final IDrawable icon;
        private Category(IGuiHelper helper) { icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.NUCLEAR_FUEL.get())); }
        @Override public RecipeType<Display> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable(PREFIX + "jei.title"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 370; }
        @Override public int getHeight() { return 210; }
        @Override public List<ResourceLocation> getSourceRecipeIds(Display display) { return List.of(display.id()); }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, Display display, IFocusGroup focuses) {
            var inputs = FuelInputDisplay.inputs(display.plan());
            for (int row = 0; row < inputs.size(); row++) {
                var input = inputs.get(row);
                var slot = builder.addInputSlot(4, 32 + row * 20).setStandardSlotBackground();
                switch (input.kind()) {
                    case ITEM -> {
                        List<ItemStack> alternatives = new ArrayList<>();
                        BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, new net.minecraft.resources.ResourceLocation(BulkFuelInventory.TAGS[input.index()])))
                                .ifPresent(tag -> tag.forEach(item -> alternatives.add(new ItemStack(item, 1))));
                        slot.addItemStacks(alternatives).addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(PREFIX + "jei.item_count", input.amount())));
                    }
                    case WATER -> slot.addFluidStack(Fluids.WATER, input.amount()).setFluidRenderer(input.amount(), false, 16, 16);
                    case CHEMICAL -> slot.addIngredient(MekanismJEI.TYPE_CHEMICAL, NuclearFuelBlockEntity.chemicalStack(FuelInputDisplay.CHEMICALS[input.index()], input.amount()));
                }
            }
            if (display.upgrades() > 0) builder.addSlot(RecipeIngredientRole.CATALYST, 252, 148).setStandardSlotBackground()
                    .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation("mekanism:upgrade_chemical")), display.upgrades()));
            if (display.recipe().mode().supportsLiquid()) builder.addSlot(RecipeIngredientRole.CATALYST, 280, 148).setStandardSlotBackground()
                    .addItemStack(new ItemStack(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation("mekanism_extras:upgrade_ionic_membrane"))));
            var output = builder.addOutputSlot(252, 32).setOutputSlotBackground();
            if (display.liquid()) {
                var stack = NuclearFuelBlockEntity.liquidStack(display.recipe().mode(), display.recipe().output());
                output.addFluidStack(stack.getFluid(), stack.getAmount()).setFluidRenderer(stack.getAmount(), false, 16, 16);
            } else output.addIngredient(MekanismJEI.TYPE_CHEMICAL, NuclearFuelBlockEntity.chemicalStack(display.recipe().mode().chemical(), display.recipe().output()));
        }
        @Override public void draw(Display display, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable(PREFIX + "inputs"), 4, 10, 0xFF253238, false);
            graphics.drawString(font, Component.translatable(PREFIX + "outputs"), 252, 10, 0xFF253238, false);
            var inputs = FuelInputDisplay.inputs(display.plan());
            for (int row = 0; row < inputs.size(); row++) {
                var input = inputs.get(row); int y = 36 + row * 20;
                graphics.drawString(font, font.plainSubstrByWidth(input.name().getString(), 112), 26, y, 0xFF253238, false);
                String amount = input.kind() == FuelInputDisplay.Kind.ITEM ? "× " + input.amount() : input.quantity();
                graphics.drawString(font, amount, 212 - font.width(amount), y, 0xFF253238, false);
            }
            graphics.drawString(font, "→", 226, 72, 0xFF267044, false);
            graphics.drawWordWrap(font, Component.translatable(display.recipe().mode().translationKey()), 276, 32, 90, 0xFF253238);
            graphics.drawString(font, Component.translatable(PREFIX + "output_amount", display.recipe().output()), 252, 70, 0xFF253238, false);
            graphics.drawString(font, Component.translatable(PREFIX + (display.liquid() ? "liquid" : "chemical")), 252, 84, 0xFF596466, false);
            graphics.drawString(font, Component.translatable(PREFIX + "batch_energy", NuclearFuelScreen.quantity(display.plan().energy())), 252, 104, 0xFF253238, false);
            var production = FuelProduction.schedule(FuelProduction.DEFAULT_RATE, display.recipe().output(), display.recipe().timeScale());
            graphics.drawString(font, Component.translatable(PREFIX + "rated_speed", NuclearFuelScreen.rate(production.rate())), 252, 116, 0xFF253238, false);
            graphics.drawString(font, Component.translatable(PREFIX + "jei.upgrades", display.upgrades()), 252, 136, 0xFF253238, false);
            if (display.recipe().mode().supportsLiquid()) graphics.drawWordWrap(font, Component.translatable(PREFIX + "ion_requirement"), 252, 170, 114, 0xFF596466);
            graphics.drawString(font, Component.translatable(PREFIX + "jei.speed", NuclearFuelScreen.rate(FuelProduction.DEFAULT_RATE), NuclearFuelScreen.rate(FuelProduction.MAX_RATE)), 4, 178, 0xFF596466, false);
            graphics.drawString(font, Component.translatable(PREFIX + "jei.benchmark"), 4, 192, 0xFF596466, false);
        }
    }
}
