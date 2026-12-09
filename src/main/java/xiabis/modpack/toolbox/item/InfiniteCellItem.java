package xiabis.modpack.toolbox.item;

import appeng.api.config.Actionable;
import appeng.api.ids.AEComponents;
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

    private static final ResourceLocation CHEMICAL = ResourceLocation.fromNamespaceAndPath("appmek", "chemical");
    private static final ResourceLocation SOUL = ResourceLocation.fromNamespaceAndPath("soulplied_energistics", "soul");
    private static final ResourceLocation SOURCE = ResourceLocation.fromNamespaceAndPath("arseng", "source");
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
                for (GenericStack entry : stack.getOrDefault(AEComponents.STORAGE_CELL_INV, List.<GenericStack>of())) {
                    if (entry.amount() > 0 && accepts(kind, entry.what())) {
                        stored.put(entry.what(), Math.min(fullAmount(), entry.amount()));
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
            if (stored.isEmpty()) stack.remove(AEComponents.STORAGE_CELL_INV);
            else stack.set(AEComponents.STORAGE_CELL_INV,
                    stored.entrySet().stream().map(entry -> new GenericStack(entry.getKey(), entry.getValue())).toList());
            if (host != null) host.saveChanges();
        }
    }
}
