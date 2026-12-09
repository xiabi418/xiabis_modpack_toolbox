package xiabis.modpack.toolbox.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import xiabis.modpack.toolbox.compat.mekanism.FuelIngredientRenderer;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.fuel.FuelProduction;
import xiabis.modpack.toolbox.menu.NuclearFuelMenu;
import xiabis.modpack.toolbox.network.FuelConfigPayload;

/** Named batch inputs and finished output, with stock counters beside each requirement. */
public final class NuclearFuelScreen extends AbstractContainerScreen<NuclearFuelMenu> {
    private static final String PREFIX = FuelInputDisplay.PREFIX;
    private static final String[] UPGRADES = { "mekanism:upgrade_chemical", "mekanism_extras:upgrade_ionic_membrane", "xiabis_modpack_toolbox:energy_card" };
    private final List<Control> controls = new ArrayList<>();
    private EditBox speed;
    public NuclearFuelScreen(NuclearFuelMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 384; imageHeight = 324;
        controls.add(new Control(0, 12, 24, 204, 18)); controls.add(new Control(1, 224, 24, 148, 18));
        controls.add(new Control(2, 238, 112, 112, 18)); controls.add(new Control(3, 124, 186, 44, 18));
        controls.add(new Control(4, 172, 186, 48, 18)); controls.add(new Control(5, 224, 186, 54, 18));
        for (int side = 0; side < 6; side++) controls.add(new Control(6 + side, 328 + side % 2 * 22, 154 + side / 2 * 20, 18, 18));
        controls.add(new Control(17, 178, 212, 42, 18));
        controls.add(new Control(18, 228, 212, 58, 18)); controls.add(new Control(19, 292, 212, 64, 18));
    }
    @Override protected void init() {
        super.init();
        speed = new EditBox(font, leftPos + 68, topPos + 212, 72, 18, Component.translatable(PREFIX + "speed"));
        speed.setMaxLength(5); speed.setFilter(value -> value.matches("[0-9]*"));
        speed.setValue(Integer.toString(menu.value(45) > 0 ? (int) menu.value(45) : FuelProduction.DEFAULT_RATE));
        addRenderableWidget(speed);
    }
    @Override protected void containerTick() {
        super.containerTick();
        if (!speed.isFocused() && menu.value(45) > 0) speed.setValue(Long.toString(menu.value(45)));
    }
    private void applySpeed(int value) {
        int clamped = FuelProduction.clampRate(value);
        speed.setValue(Integer.toString(clamped)); speed.setFocused(false);
        xiabis.modpack.toolbox.network.ModNetwork.sendToServer(new FuelConfigPayload(17, clamped));
    }
    private void applySpeed() { if (!speed.getValue().isEmpty()) applySpeed(Integer.parseInt(speed.getValue())); }
    public static String rate(double amount) { return String.format(Locale.ROOT, amount == Math.rint(amount) ? "%,.0f" : "%,.1f", amount); }
    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (speed.isFocused() && key != 256) {
            if (key == 257 || key == 335) applySpeed();
            else speed.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
    public static String quantity(long amount) {
        if (amount >= 1_000_000_000) return String.format(Locale.ROOT, "%.2fG", amount / 1_000_000_000.0);
        if (amount >= 1_000_000) return String.format(Locale.ROOT, "%.2fM", amount / 1_000_000.0);
        if (amount >= 10_000) return String.format(Locale.ROOT, "%.1fk", amount / 1000.0);
        return Long.toString(amount);
    }
    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF222831);
        graphics.fill(leftPos + 4, topPos + 4, leftPos + imageWidth - 4, topPos + imageHeight - 4, 0xFFE2E4E5);
        graphics.fill(leftPos + 8, topPos + 46, leftPos + 224, topPos + 168, 0xFFD0D5D5);
        graphics.fill(leftPos + 230, topPos + 46, leftPos + 376, topPos + 150, 0xFFCCDCCB);
        var inputs = FuelInputDisplay.inputs(menu);
        for (int index = 0; index < inputs.size(); index++) {
            int y = 56 + index * 18;
            if (index % 2 == 0) graphics.fill(leftPos + 10, topPos + y - 1, leftPos + 222, topPos + y + 17, 0xFFE2E7E7);
            if (inputs.get(index).kind() != FuelInputDisplay.Kind.ITEM) FuelIngredientRenderer.input(graphics, inputs.get(index), leftPos + 12, topPos + y);
        }
        for (var slot : menu.slots) {
            graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0xFF555D63);
            graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0xFFB6BEC0);
        }
        for (int slot = 0; slot < 8; slot++) if (!menu.getSlot(slot).hasItem()) {
            if (slot < 5 && menu.value(22 + slot) == 0) continue;
            String id = slot < 5 ? FuelInputDisplay.MATERIALS[slot] : UPGRADES[slot - 5];
            ItemStack hint = new ItemStack(BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(id)));
            if (!hint.isEmpty()) {
                var target = menu.getSlot(slot);
                graphics.renderFakeItem(hint, leftPos + target.x, topPos + target.y);
                graphics.fill(leftPos + target.x, topPos + target.y, leftPos + target.x + 16, topPos + target.y + 16, 0x80B6BEC0);
            }
        }
        for (Control control : controls) {
            boolean available = control.action != 2 || menu.mode().supportsLiquid();
            graphics.fill(leftPos + control.x, topPos + control.y, leftPos + control.x + control.width, topPos + control.y + control.height,
                    !available ? 0xFF8A9095 : controlAt(mouseX, mouseY) == control ? 0xFF537887 : 0xFF394F5B);
            Component label = label(control.action);
            graphics.drawString(font, label, leftPos + control.x + (control.width - font.width(label)) / 2, topPos + control.y + 5, 0xFFFFFFFF, false);
        }
        FuelIngredientRenderer.chemical(graphics, menu.mode().chemical(), leftPos + 238, topPos + 60);
        graphics.fill(leftPos + 358, topPos + 56, leftPos + 370, topPos + 108, 0xFF555D63);
        int fuelFill = (int) (50 * net.minecraft.util.Mth.clamp(menu.value(16) / 1_024_000.0, 0, 1));
        graphics.fill(leftPos + 359, topPos + 107 - fuelFill, leftPos + 369, topPos + 107, 0xFF669C58);
        graphics.fill(leftPos + 12, topPos + 166, leftPos + 220, topPos + 168, 0xFF777F80);
        int progress = (int) (208 * net.minecraft.util.Mth.clamp(menu.value(3) / (double) Math.max(1, menu.value(4)), 0, 1));
        graphics.fill(leftPos + 12, topPos + 166, leftPos + 12 + progress, topPos + 168, 0xFF328457);
    }
    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 8, 0xFF253238, false);
        graphics.drawString(font, Component.translatable(PREFIX + "inputs"), 12, 46, 0xFF253238, false);
        Component heading = Component.translatable(PREFIX + "required");
        graphics.drawString(font, heading, 220 - font.width(heading), 46, 0xFF253238, false);
        var inputs = FuelInputDisplay.inputs(menu);
        for (int index = 0; index < inputs.size(); index++) {
            var input = inputs.get(index); int y = 56 + index * 18;
            graphics.drawString(font, font.plainSubstrByWidth(input.name().getString(), 102), 34, y, 0xFF253238, false);
            String required = input.kind() == FuelInputDisplay.Kind.ITEM ? "× " + input.amount() : input.quantity();
            graphics.drawString(font, required, 220 - font.width(required), y, 0xFF253238, false);
            graphics.drawString(font, Component.translatable(PREFIX + "stock", input.stock()), 34, y + 9,
                    input.stored() < input.amount() ? 0xFF9A432A : 0xFF596466, false);
        }
        graphics.drawString(font, Component.translatable(PREFIX + "outputs"), 238, 46, 0xFF253238, false);
        graphics.drawWordWrap(font, Component.translatable(menu.mode().translationKey()), 260, 60, 94, 0xFF253238);
        graphics.drawString(font, Component.translatable(PREFIX + "output_amount", menu.value(11)), 238, 84, 0xFF253238, false);
        graphics.drawString(font, Component.translatable(PREFIX + "stock", quantity(menu.value(16)) + " mB"), 238, 98, 0xFF596466, false);
        graphics.drawString(font, Component.translatable(PREFIX + "batch_energy", quantity(menu.value(10))), 238, 132, 0xFF253238, false);
        graphics.drawString(font, Component.translatable(PREFIX + "actual_rate", rate(menu.value(47) / 20.0)), 238, 143, 0xFF253238, false);
        graphics.drawString(font, font.plainSubstrByWidth(status().getString(), 208), 12, 174, menu.value(5) == 0 ? 0xFF267044 : 0xFF8A402F, false);
        graphics.drawString(font, Component.translatable(PREFIX + "speed"), 12, 217, 0xFF253238, false);
        graphics.drawString(font, "mB/t", 144, 217, 0xFF253238, false);
        graphics.drawString(font, playerInventoryTitle, 110, 232, 0xFF253238, false);
    }
    private Component status() {
        int code = (int) menu.value(5);
        if (code >= 20 && code < 25) return Component.translatable(PREFIX + "status.material", FuelInputDisplay.materialName(code - 20));
        return Component.translatable(PREFIX + "status." + code);
    }
    private Component label(int action) {
        return switch (action) {
            case 0 -> Component.translatable(menu.mode().translationKey());
            case 1 -> Component.translatable(menu.feed().translationKey());
            case 2 -> Component.translatable(PREFIX + (menu.value(2) == 1 ? "liquid" : "chemical"));
            case 3 -> Component.translatable(PREFIX + (menu.value(15) == 1 ? "stop" : "start"));
            case 4 -> Component.literal(menu.value(13) == 1 ? "IN +" : "IN -");
            case 5 -> Component.literal(menu.value(14) == 1 ? "OUT +" : "OUT -");
            case 17 -> Component.translatable(PREFIX + "apply");
            case 18 -> Component.translatable(PREFIX + "default_speed");
            case 19 -> Component.translatable(PREFIX + "max_speed");
            default -> Component.literal(menu.guiDirection(action - 6).getName().substring(0, 1).toUpperCase(Locale.ROOT));
        };
    }
    private Control controlAt(double x, double y) {
        for (Control control : controls) if (inside(x, y, control.x, control.y, control.width, control.height)) return control;
        return null;
    }
    private boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= leftPos + left && x < leftPos + left + width && y >= topPos + top && y < topPos + top + height;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (inside(x, y, 68, 212, 72, 18)) { setFocused(speed); return speed.mouseClicked(x, y, button); }
        Control control = controlAt(x, y);
        if (control != null && (button == 0 || button == 1)) {
            if (control.action == 17) { applySpeed(); return true; }
            if (control.action == 18 || control.action == 19) { applySpeed(control.action == 18 ? FuelProduction.DEFAULT_RATE : FuelProduction.MAX_RATE); return true; }
            if (control.action != 2 || menu.mode().supportsLiquid()) xiabis.modpack.toolbox.network.ModNetwork.sendToServer(new FuelConfigPayload(control.action, button == 1 ? -1 : 1));
            return true;
        }
        if (button == 0 && !menu.getCarried().isEmpty()) {
            var inputs = FuelInputDisplay.inputs(menu);
            for (int index = 0; index < inputs.size(); index++) if (inside(x, y, 10, 56 + index * 18, 212, 18)) {
                var input = inputs.get(index);
                if (input.kind() != FuelInputDisplay.Kind.ITEM) {
                    xiabis.modpack.toolbox.network.ModNetwork.sendToServer(new FuelConfigPayload(input.kind() == FuelInputDisplay.Kind.WATER ? 12 : 13 + input.index(), 1));
                    return true;
                }
            }
            if (inside(x, y, 230, 54, 144, 54)) { xiabis.modpack.toolbox.network.ModNetwork.sendToServer(new FuelConfigPayload(16, 1)); return true; }
        }
        return super.mouseClicked(x, y, button);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY);
        Control hovered = controlAt(mouseX, mouseY);
        if (hovered != null) graphics.renderTooltip(font, hovered.action >= 6 && hovered.action <= 11 ? Component.translatable(PREFIX + "face_tooltip",
                menu.guiDirection(hovered.action - 6).getName(), Component.translatable(menu.face(hovered.action - 6).translationKey()))
                : Component.translatable(PREFIX + "control." + hovered.action), mouseX, mouseY);
        var inputs = FuelInputDisplay.inputs(menu);
        for (int index = 0; index < inputs.size(); index++) if (inside(mouseX, mouseY, 10, 56 + index * 18, 212, 18)) {
            var input = inputs.get(index); List<Component> tooltip = new ArrayList<>();
            tooltip.add(input.name()); tooltip.add(Component.translatable(PREFIX + "input_requirement", input.quantity()));
            tooltip.add(Component.translatable(PREFIX + "stock", input.stock()));
            if (input.kind() != FuelInputDisplay.Kind.ITEM) tooltip.add(Component.translatable(PREFIX + "container_input"));
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
        for (int index = 0; index < 5; index++) {
            var slot = menu.getSlot(index);
            if (menu.value(22 + index) == 0 && inside(mouseX, mouseY, slot.x - 1, slot.y - 1, 18, 18)) graphics.renderTooltip(font,
                    Component.translatable(PREFIX + "stored_material", FuelInputDisplay.materialName(index), menu.value(17 + index)), mouseX, mouseY);
        }
        if (inside(mouseX, mouseY, 230, 54, 144, 54)) {
            List<Component> tooltip = new ArrayList<>(); tooltip.add(Component.translatable(menu.mode().translationKey()));
            tooltip.add(Component.translatable(PREFIX + "output_amount", menu.value(11)));
            tooltip.add(Component.translatable(PREFIX + "fuel_tooltip", menu.value(16), 1_024_000));
            tooltip.add(Component.translatable(PREFIX + "container_output"));
            for (FuelMode mode : FuelMode.values()) tooltip.add(Component.empty().append(Component.translatable(mode.translationKey())).append(": " + menu.value(39 + mode.ordinal()) + " mB"));
            tooltip.add(Component.translatable(PREFIX + "stored_liquids", menu.value(43), menu.value(44)));
            graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
        }
        if (inside(mouseX, mouseY, 230, 130, 144, 22) || inside(mouseX, mouseY, 10, 166, 212, 18)) graphics.renderComponentTooltip(font,
                List.of(Component.translatable(PREFIX + "cost_tooltip", menu.value(10)),
                        Component.translatable(PREFIX + "rated_speed", rate(menu.value(46) / (double) FuelProduction.UNITS_PER_MB)),
                        Component.translatable(PREFIX + "average_batch", String.format(Locale.ROOT, "%.3f", menu.value(4) / (double) Math.max(1, menu.value(46)))),
                        Component.translatable(PREFIX + "actual_rate_tooltip"), Component.translatable(PREFIX + "energy", menu.value(6), menu.value(7))), mouseX, mouseY);
        if (inside(mouseX, mouseY, 12, 212, 164, 18)) graphics.renderTooltip(font, Component.translatable(PREFIX + "speed_tooltip", FuelProduction.MAX_RATE), mouseX, mouseY);
        for (int slot = 0; slot < 3; slot++) if (inside(mouseX, mouseY, 237 + slot * 22, 153, 18, 18)) graphics.renderTooltip(font,
                Component.translatable(PREFIX + "upgrade." + slot), mouseX, mouseY);
    }
    private record Control(int action, int x, int y, int width, int height) { }
}
