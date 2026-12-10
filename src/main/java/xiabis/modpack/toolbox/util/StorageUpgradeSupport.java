package xiabis.modpack.toolbox.util;

import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;

/**
 * Helpers for the oversized Sophisticated Backpacks / Storage containers added by this mod.
 *
 * <p>Both mods keep the inventory outside of the item stack: the stack holds a
 * {@code sophisticatedcore:storage_uuid} component that points at the stored inventory, while slot counts live in
 * {@code number_of_inventory_slots} / {@code number_of_upgrade_slots}. Nothing here needs a compile time
 * dependency on those mods, components are looked up by id at runtime.
 */
public final class StorageUpgradeSupport {
    public static final int UPGRADE_SLOTS = 15;
    public static final int BACKPACK_SLOTS = 4096;
    public static final int BARREL_SLOTS = 8192;

    private static final String BACKPACK_ID = "sophisticatedbackpacks:netherite_backpack";
    private static final String BARREL_ID = "sophisticatedstorage:netherite_barrel";

    private static final Map<String, String> NAMES = Map.of(
            BACKPACK_ID, "库存不足恐惧症",
            BARREL_ID, "容量不足恐惧症");

    /**
     * 1.20.1 keeps the slot counts in plain NBT, but the two mods disagree on where and under which
     * name: backpacks store {@code inventorySlots}/{@code upgradeSlots} on the stack root, while
     * storage blocks nest {@code numberOfInventorySlots}/{@code numberOfUpgradeSlots} inside the
     * {@code BlockEntityTag} they need for their block entity anyway.
     */
    private static final String BACKPACK_SLOTS_TAG = "inventorySlots";
    private static final String BACKPACK_UPGRADE_TAG = "upgradeSlots";
    private static final String STORAGE_SLOTS_TAG = "numberOfInventorySlots";
    private static final String STORAGE_UPGRADE_TAG = "numberOfUpgradeSlots";

    private StorageUpgradeSupport() {
    }

    /** Names the stack the way the recipes describe it: obfuscated markers around a bold red title. */
    public static void applyDisplayName(ItemStack stack) {
        String name = NAMES.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if (name == null) {
            return;
        }
        MutableComponent marker = Component.literal("AB").withStyle(ChatFormatting.OBFUSCATED);
        MutableComponent display = Component.empty()
                .append(marker.copy())
                .append(Component.literal(name).withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(marker.copy());
        stack.setHoverName(display.withStyle(Style.EMPTY.withItalic(false)));
    }

    /** Writes the oversized slot counts in the shape the target mod actually reads. */
    public static void applySlotCounts(ItemStack stack, int inventorySlots, int upgradeSlots) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (BACKPACK_ID.equals(id)) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt(BACKPACK_SLOTS_TAG, inventorySlots);
            tag.putInt(BACKPACK_UPGRADE_TAG, upgradeSlots);
        } else if (BARREL_ID.equals(id)) {
            CompoundTag tag = stack.getOrCreateTag();
            CompoundTag blockEntity = tag.contains("BlockEntityTag", Tag.TAG_COMPOUND)
                    ? tag.getCompound("BlockEntityTag")
                    : new CompoundTag();
            blockEntity.putInt(STORAGE_SLOTS_TAG, inventorySlots);
            blockEntity.putInt(STORAGE_UPGRADE_TAG, upgradeSlots);
            tag.put("BlockEntityTag", blockEntity);
        }
    }

    /** The upgrade result as shown in the creative tab, or an empty stack when the mod is missing. */
    public static ItemStack creativeBackpack() {
        return creativeStack(BACKPACK_ID, BACKPACK_SLOTS);
    }

    public static ItemStack creativeBarrel() {
        return creativeStack(BARREL_ID, BARREL_SLOTS);
    }

    private static ItemStack creativeStack(String itemId, int inventorySlots) {
        if (ModList.get() != null && !ModList.get().isLoaded(itemId.substring(0, itemId.indexOf(':')))) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(itemId));
        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        applySlotCounts(stack, inventorySlots, UPGRADE_SLOTS);
        applyDisplayName(stack);
        return stack;
    }

}
