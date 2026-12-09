package xiabis.modpack.toolbox.compat.mekanism;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity;
import xiabis.modpack.toolbox.client.FuelInputDisplay;

/** Renders named input/output icons without requiring a recipe viewer. */
public final class FuelIngredientRenderer {
    private FuelIngredientRenderer() { }
    public static void input(GuiGraphics graphics, FuelInputDisplay.Input input, int x, int y) {
        switch (input.kind()) {
            case ITEM -> graphics.renderFakeItem(FuelInputDisplay.material(input.index()), x, y);
            case WATER -> sprite(graphics, new net.minecraft.resources.ResourceLocation("minecraft", "block/water_still"), 0x3F76E4, x, y);
            case CHEMICAL -> chemical(graphics, FuelInputDisplay.CHEMICALS[input.index()], x, y);
        }
    }
    public static void chemical(GuiGraphics graphics, String id, int x, int y) {
        var stack = NuclearFuelBlockEntity.chemicalStack(id, 1);
        if (!stack.isEmpty()) sprite(graphics, stack.getType().getIcon(), stack.getChemicalTint(), x, y);
    }
    private static void sprite(GuiGraphics graphics, ResourceLocation icon, int tint, int x, int y) {
        var sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(icon);
        graphics.setColor(((tint >> 16) & 255) / 255F, ((tint >> 8) & 255) / 255F, (tint & 255) / 255F, 1);
        graphics.blit(x, y, 0, 16, 16, sprite);
        graphics.setColor(1, 1, 1, 1);
    }
}
