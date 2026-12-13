package xiabis.modpack.toolbox.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import xiabis.modpack.toolbox.menu.FloorBuilderMenu;

/**
 * Floor builder GUI.
 *
 * <p>The border and fill colours used to be cycling buttons, which meant up to fifteen clicks to
 * reach the wanted colour and no way to see the choice before committing. They are now a palette of
 * sixteen swatches: every colour is visible at once and one click selects it.
 */
public final class FloorBuilderScreen extends AbstractContainerScreen<FloorBuilderMenu> {
    private static final String KEY = "menu.xiabis_modpack_toolbox.floor_builder.";

    /** Swatch geometry: 16 colours laid out as two rows of eight. */
    private static final int SWATCH = 21;
    private static final int SWATCH_GAP = 4;
    private static final int COLUMNS = 8;

    private static final int PALETTE_LEFT = 12;
    private static final int PALETTE_TOP = 32;
    private static final int PALETTE_STRIDE = 64;
    private static final int BUTTON_TOP = 150;

    private static final int[] BUTTON_IDS = {
            FloorBuilderMenu.GLOW, FloorBuilderMenu.SIZE, FloorBuilderMenu.REPLACE, FloorBuilderMenu.BUILD};
    private final Button[] buttons = new Button[BUTTON_IDS.length];

    public FloorBuilderScreen(FloorBuilderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 220;
        imageHeight = 250;
    }

    @Override
    protected void init() {
        super.init();
        // Rows: border palette, fill palette, then glow / size / replace / build.
        int y = topPos + BUTTON_TOP;
        for (int i = 0; i < BUTTON_IDS.length; i++) {
            final int id = BUTTON_IDS[i];
            buttons[i] = addRenderableWidget(Button.builder(label(id), button -> {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                }
            }).bounds(leftPos + 10, y + i * 23, imageWidth - 20, 20).build());
        }
    }

    private static int paletteHeight() {
        return 2 * SWATCH + SWATCH_GAP;
    }

    private int paletteTop(int row) {
        return topPos + PALETTE_TOP + row * PALETTE_STRIDE;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (int row = 0; row < 2; row++) {
                int index = swatchAt(row, mouseX, mouseY);
                if (index >= 0) {
                    if (minecraft != null && minecraft.gameMode != null) {
                        // Send the exact colour instead of "advance to the next one".
                        minecraft.gameMode.handleInventoryButtonClick(
                                menu.containerId, FloorBuilderMenu.colorButton(row, index));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Returns the palette index under the cursor, or -1 when the point is outside the swatches. */
    private int swatchAt(int row, double mouseX, double mouseY) {
        int top = paletteTop(row);
        for (int i = 0; i < DyeColor.values().length; i++) {
            int x = leftPos + PALETTE_LEFT + (i % COLUMNS) * (SWATCH + SWATCH_GAP);
            int y = top + (i / COLUMNS) * (SWATCH + SWATCH_GAP);
            if (mouseX >= x && mouseX < x + SWATCH && mouseY >= y && mouseY < y + SWATCH) {
                return i;
            }
        }
        return -1;
    }

    private Component label(int id) {
        String key = KEY + switch (id) {
            case FloorBuilderMenu.GLOW -> "glow";
            case FloorBuilderMenu.SIZE -> "size";
            case FloorBuilderMenu.REPLACE -> "replace";
            default -> "build";
        };
        if (id == FloorBuilderMenu.BUILD) {
            return Component.translatable(key);
        }
        int value = menu.option(id);
        return switch (id) {
            case FloorBuilderMenu.SIZE ->
                    Component.translatable(key, value + 1, 2 * value + 1, 2 * value + 1);
            default -> Component.translatable(key, Component.translatable(value != 0 ? "options.on" : "options.off"));
        };
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] != null) {
                buttons[i].setMessage(label(BUTTON_IDS[i]));
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF202226);
        palette(graphics, 0, FloorBuilderMenu.BORDER);
        palette(graphics, 1, FloorBuilderMenu.FILL);
    }

    private void palette(GuiGraphics graphics, int row, int optionId) {
        int selected = menu.option(optionId);
        int top = paletteTop(row);
        for (int i = 0; i < DyeColor.values().length; i++) {
            int x = leftPos + PALETTE_LEFT + (i % COLUMNS) * (SWATCH + SWATCH_GAP);
            int y = top + (i / COLUMNS) * (SWATCH + SWATCH_GAP);
            graphics.fill(x, y, x + SWATCH, y + SWATCH, 0xFF000000 | DyeColor.byId(i).getTextColor());
            // A bright frame marks the active colour. 1.20.1 has no renderOutline, so draw the
            // four edges explicitly.
            int frame = i == selected ? 0xFFFFFFFF : 0xFF000000;
            graphics.fill(x - 1, y - 1, x + SWATCH + 1, y, frame);
            graphics.fill(x - 1, y + SWATCH, x + SWATCH + 1, y + SWATCH + 1, frame);
            graphics.fill(x - 1, y, x, y + SWATCH, frame);
            graphics.fill(x + SWATCH, y, x + SWATCH + 1, y + SWATCH, frame);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 10, 8, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable(KEY + "border",
                Component.translatable("color.minecraft." + DyeColor.byId(menu.option(FloorBuilderMenu.BORDER)).getName())),
                10, 20, 0xA0A0A0, false);
        graphics.drawString(font, Component.translatable(KEY + "fill",
                Component.translatable("color.minecraft." + DyeColor.byId(menu.option(FloorBuilderMenu.FILL)).getName())),
                10, PALETTE_TOP + PALETTE_STRIDE - 12, 0xA0A0A0, false);
    }
}
