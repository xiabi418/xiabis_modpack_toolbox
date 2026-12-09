package xiabis.modpack.toolbox.fuel;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;

/** Five independent stores. Menu slots expose normal stack sizes; counters retain the bulk stock. */
public final class BulkFuelInventory implements IItemHandlerModifiable {
    public static final int CAPACITY = 4096;
    public static final String[] TAGS = { "c:ingots/uranium", "c:ingots/naquadah", "c:dusts/sulfur", "c:gems/fluorite", "c:dusts/osmium" };
    private final ItemStack[] types = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };
    private final int[] counts = new int[5];
    private final Runnable changed;
    public BulkFuelInventory(Runnable changed) { this.changed = changed; }
    public int count(int slot) { return counts[slot]; }
    @Override public int getSlots() { return 5; }
    @Override public int getSlotLimit(int slot) { return CAPACITY; }
    @Override public ItemStack getStackInSlot(int slot) { return types[slot].copyWithCount(Math.min(counts[slot], types[slot].getMaxStackSize())); }
    @Override public boolean isItemValid(int slot, ItemStack stack) {
        return !stack.isEmpty() && stack.is(TagKey.create(Registries.ITEM, new net.minecraft.resources.ResourceLocation(TAGS[slot])))
                && (counts[slot] == 0 || net.minecraft.world.item.ItemStack.isSameItemSameTags(types[slot], stack));
    }
    @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack)) return stack;
        int accepted = Math.min(CAPACITY - counts[slot], stack.getCount());
        if (accepted > 0 && !simulate) {
            types[slot] = stack.copyWithCount(1);
            counts[slot] += accepted;
            changed.run();
        }
        return stack.copyWithCount(stack.getCount() - accepted);
    }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
        int extracted = Math.min(Math.min(Math.max(0, amount), counts[slot]), types[slot].getMaxStackSize());
        ItemStack result = types[slot].copyWithCount(extracted);
        if (extracted > 0 && !simulate) consume(slot, extracted);
        return result;
    }
    @Override public void setStackInSlot(int slot, ItemStack stack) {
        // SlotItemHandler replaces the visible stack after clicks; preserve stock beyond that stack.
        int visible = getStackInSlot(slot).getCount();
        if (!stack.isEmpty() && !isItemValid(slot, stack)) return;
        if (counts[slot] == 0 && !stack.isEmpty()) types[slot] = stack.copyWithCount(1);
        counts[slot] = net.minecraft.util.Mth.clamp(counts[slot] + stack.getCount() - visible, 0, CAPACITY);
        if (counts[slot] == 0) types[slot] = ItemStack.EMPTY;
        changed.run();
    }
    public void consume(int slot, int amount) {
        if (amount < 0 || amount > counts[slot]) throw new IllegalArgumentException("Insufficient fuel material");
        counts[slot] -= amount;
        if (counts[slot] == 0) types[slot] = ItemStack.EMPTY;
        if (amount > 0) changed.run();
    }
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        for (int slot = 0; slot < 5; slot++) if (counts[slot] > 0) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", types[slot].save(new CompoundTag()));
            entry.putInt("Count", counts[slot]);
            tag.put("Slot" + slot, entry);
        }
        return tag;
    }
    public void load(CompoundTag tag) {
        for (int slot = 0; slot < 5; slot++) {
            counts[slot] = 0;
            types[slot] = ItemStack.EMPTY;
        }
        for (int slot = 0; slot < 5; slot++) {
            if (!tag.contains("Slot" + slot, net.minecraft.nbt.Tag.TAG_COMPOUND)) continue;
            CompoundTag entry = tag.getCompound("Slot" + slot);
            types[slot] = ItemStack.of(entry.getCompound("Item"));
            counts[slot] = Math.max(0, Math.min(CAPACITY, entry.getInt("Count")));
        }
    }
}
