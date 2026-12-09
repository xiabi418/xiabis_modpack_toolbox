package xiabis.modpack.toolbox.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import xiabis.modpack.toolbox.item.MarkedEffects;

/**
 * Per-stack data for 1.20.1, where the item component API does not exist yet. Everything the
 * 1.21.1 build stored in {@code DataComponents} lives in the stack's NBT tag instead.
 */
public final class ItemData {
    private static final String TOOL_MODE = "XmtToolMode";
    private static final String SILK_MODE = "XmtSilkMode";
    private static final String MARKER_SLOTS = "XmtMarkerSlots";
    private static final String ARMOR_SEEDED = "XmtArmorSeeded";
    private static final String STATE_APPLIED = "XmtStateApplied";
    private static final String MARKED_EFFECTS = "XmtMarkedEffects";
    private static final String STORED_ENERGY = "XmtStoredEnergy";

    private ItemData() {
    }

    private static CompoundTag tag(ItemStack stack) {
        return stack.getOrCreateTag();
    }

    public static int toolMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(TOOL_MODE);
    }

    public static void setToolMode(ItemStack stack, int mode) {
        tag(stack).putInt(TOOL_MODE, mode);
    }

    public static boolean silkMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(SILK_MODE);
    }

    public static void setSilkMode(ItemStack stack, boolean silk) {
        tag(stack).putBoolean(SILK_MODE, silk);
    }

    public static boolean stateApplied(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(STATE_APPLIED);
    }

    public static void setStateApplied(ItemStack stack, boolean applied) {
        tag(stack).putBoolean(STATE_APPLIED, applied);
    }

    public static boolean armorSeeded(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(ARMOR_SEEDED);
    }

    public static void setArmorSeeded(ItemStack stack, boolean seeded) {
        tag(stack).putBoolean(ARMOR_SEEDED, seeded);
    }

    public static long storedEnergy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0L : tag.getLong(STORED_ENERGY);
    }

    public static boolean hasStoredEnergy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(STORED_ENERGY);
    }

    public static void setStoredEnergy(ItemStack stack, long energy) {
        tag(stack).putLong(STORED_ENERGY, energy);
    }

    public static List<ItemStack> markerSlots(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(MARKER_SLOTS, Tag.TAG_LIST)) {
            return List.of();
        }
        ListTag list = tag.getList(MARKER_SLOTS, Tag.TAG_COMPOUND);
        List<ItemStack> slots = new ArrayList<>(list.size());
        for (int index = 0; index < list.size(); index++) {
            slots.add(ItemStack.of(list.getCompound(index)));
        }
        return slots;
    }

    public static void setMarkerSlots(ItemStack stack, List<ItemStack> slots) {
        ListTag list = new ListTag();
        for (ItemStack slot : slots) {
            list.add(slot.isEmpty() ? new CompoundTag() : slot.save(new CompoundTag()));
        }
        tag(stack).put(MARKER_SLOTS, list);
    }

    public static MarkedEffects markedEffects(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(MARKED_EFFECTS, Tag.TAG_COMPOUND)) {
            return MarkedEffects.EMPTY;
        }
        return MarkedEffects.load(tag.getCompound(MARKED_EFFECTS));
    }

    public static void setMarkedEffects(ItemStack stack, MarkedEffects effects) {
        if (effects.isEmpty()) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(MARKED_EFFECTS);
            }
            return;
        }
        tag(stack).put(MARKED_EFFECTS, effects.save());
    }
}
