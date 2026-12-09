package xiabis.modpack.toolbox.item;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fml.ModList;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.config.XmtConfig;

/** AE2 drive cells. Only the fluid cell needs to persist a per-key inventory. */
public final class InfiniteCellItem extends Item {
    public enum Kind { BUILD_MATERIALS, FLUIDS }

    private static final ResourceLocation CHEMICAL = new net.minecraft.resources.ResourceLocation("appmek", "chemical");
    private static final ResourceLocation SOUL = new net.minecraft.resources.ResourceLocation("soulplied_energistics", "soul");
    private static final ResourceLocation SOURCE = new net.minecraft.resources.ResourceLocation("arseng", "source");
    private final Kind kind;

    /** Fluid amount that makes one entry infinite, from {@code infinity_fluid_cell.toml}. */
    private static long fullAmount() {
        return XmtConfig.infinityCellFullAmount();
    }

    public InfiniteCellItem(Kind kind, Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    public static void registerHandler() {
        StorageCells.addCellHandler(new ICellHandler() {
            @Override
            public boolean isCell(ItemStack stack) {
                return !stack.isEmpty() && stack.getItem() instanceof InfiniteCellItem;
            }

            @Override
            public StorageCell getCellInventory(ItemStack stack, ISaveProvider host) {
                if (!isCell(stack)) return null;
                return new Inventory(stack, host, ((InfiniteCellItem) stack.getItem()).kind);
            }
        });
    }

    private static long displayedCapacity(AEKey key) {
        return (long) Integer.MAX_VALUE * key.getAmountPerUnit();
    }

    private static boolean accepts(Kind kind, AEKey key) {
        if (kind == Kind.BUILD_MATERIALS) {
            return key instanceof AEItemKey itemKey && itemKey.equals(itemKey.dropSecondary())
                    && (ModItems.POLISHED_CONCRETE.values().stream().anyMatch(item -> item.get() == itemKey.getItem())
                    || ModItems.GLOWING_POLISHED_CONCRETE.values().stream().anyMatch(item -> item.get() == itemKey.getItem()));
        }
        if (key instanceof AEFluidKey fluidKey) return fluidKey.getFluid() != Fluids.EMPTY;
        var type = key.getType().getId();
        var mods = ModList.get();
        return (CHEMICAL.equals(type) && mods.isLoaded("appmek"))
                || (SOUL.equals(type) && (mods.isLoaded("appliedsoul") || mods.isLoaded("soulplied_energistics")))
                || (SOURCE.equals(type) && mods.isLoaded("arseng"));
    }

    private static final class Inventory implements StorageCell {
        private final ItemStack stack;
        private final ISaveProvider host;
        private final Kind kind;
        private final Map<AEKey, Long> stored = new LinkedHashMap<>();

        Inventory(ItemStack stack, ISaveProvider host, Kind kind) {
            this.stack = stack;
            this.host = host;
            this.kind = kind;
            if (kind == Kind.FLUIDS) {
                for (var entry : loadStored(stack).entrySet()) {
                    if (entry.getValue() > 0 && accepts(kind, entry.getKey())) {
                        stored.put(entry.getKey(), Math.min(fullAmount(), entry.getValue()));
                    }
                }
            }
        }

        @Override public CellState getStatus() {
            return kind == Kind.FLUIDS && stored.isEmpty() ? CellState.EMPTY : CellState.NOT_EMPTY;
        }
        @Override public double getIdleDrain() { return 0.5D; }
        @Override public boolean canFitInsideCell() { return kind == Kind.FLUIDS && stored.isEmpty(); }
        @Override public Component getDescription() { return stack.getHoverName(); }
        @Override public void persist() { /* Changes are written before notifying the host. */ }

        @Override
        public long insert(AEKey key, long amount, Actionable action, IActionSource source) {
            if (amount <= 0 || !accepts(kind, key) || kind == Kind.BUILD_MATERIALS) return 0;
            long current = stored.getOrDefault(key, 0L);
            long full = fullAmount();
            // Already full: accept and void the surplus, as the fluid tank does.
            if (current >= full) return amount;
            long accepted = Math.min(amount, full - current);
            if (action == Actionable.MODULATE) update(key, current + accepted);
            return accepted;
        }

        @Override
        public long extract(AEKey key, long amount, Actionable action, IActionSource source) {
            if (amount <= 0 || !accepts(kind, key)) return 0;
            if (kind == Kind.BUILD_MATERIALS) return amount;
            long current = stored.getOrDefault(key, 0L);
            if (current >= fullAmount()) return amount;
            long extracted = Math.min(amount, current);
            if (action == Actionable.MODULATE && extracted > 0) update(key, current - extracted);
            return extracted;
        }

        @Override
        public void getAvailableStacks(KeyCounter counter) {
            if (kind == Kind.BUILD_MATERIALS) {
                ModItems.POLISHED_CONCRETE.values().forEach(item -> counter.add(AEItemKey.of(item.get()), Integer.MAX_VALUE));
                ModItems.GLOWING_POLISHED_CONCRETE.values().forEach(item -> counter.add(AEItemKey.of(item.get()), Integer.MAX_VALUE));
                return;
            }
            long full = fullAmount();
            stored.forEach((key, amount) -> counter.add(key, amount >= full ? displayedCapacity(key) : amount));
        }

        private void update(AEKey key, long amount) {
            if (amount == 0) stored.remove(key);
            else stored.put(key, amount);
            saveStored(stack, stored);
            if (host != null) host.saveChanges();
        }
    }

    // 1.20.1 has no storage-cell data component, so the primed amounts live in NBT. Only fluid
    // keys are restored by id; optional channel keys (chemicals, souls, source) are re-primed on
    // the next insert because their key types are not resolvable without registry access.
    private static final String STORED_TAG = "XmtCellStored";

    private static Map<AEKey, Long> loadStored(ItemStack stack) {
        Map<AEKey, Long> result = new LinkedHashMap<>();
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(STORED_TAG, Tag.TAG_LIST)) {
            return result;
        }
        ListTag list = tag.getList(STORED_TAG, Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag entry = list.getCompound(index);
            ResourceLocation id;
            try {
                id = new ResourceLocation(entry.getString("Id"));
            } catch (RuntimeException invalid) {
                continue;
            }
            long amount = entry.getLong("Amount");
            if (amount <= 0) {
                continue;
            }
            net.minecraft.world.level.material.Fluid fluid =
                    net.minecraft.core.registries.BuiltInRegistries.FLUID.get(id);
            if (fluid != Fluids.EMPTY) {
                result.put(AEFluidKey.of(fluid), amount);
            }
        }
        return result;
    }

    private static void saveStored(ItemStack stack, Map<AEKey, Long> stored) {
        ListTag list = new ListTag();
        for (var entry : stored.entrySet()) {
            if (!(entry.getKey() instanceof AEFluidKey fluidKey)) {
                continue;
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", net.minecraft.core.registries.BuiltInRegistries.FLUID
                    .getKey(fluidKey.getFluid()).toString());
            tag.putLong("Amount", entry.getValue());
            list.add(tag);
        }
        if (list.isEmpty()) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(STORED_TAG);
            }
            return;
        }
        stack.getOrCreateTag().put(STORED_TAG, list);
    }
}
