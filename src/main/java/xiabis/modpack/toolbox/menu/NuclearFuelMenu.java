package xiabis.modpack.toolbox.menu;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import xiabis.modpack.toolbox.block.NuclearFuelBlock;
import xiabis.modpack.toolbox.blockentity.NuclearFuelBlockEntity;
import xiabis.modpack.toolbox.fuel.FuelFaceMode;
import xiabis.modpack.toolbox.fuel.FuelFeed;
import xiabis.modpack.toolbox.fuel.FuelMode;
import xiabis.modpack.toolbox.network.FuelStatePayload;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModMenus;

public final class NuclearFuelMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = 8;
    private final NuclearFuelBlockEntity machine;
    private final BlockPos pos;
    private final Player player;
    private final IItemHandler materials;
    private long[] state = new long[FuelStatePayload.SIZE];
    private long[] lastSent;
    private int syncTicks;
    public NuclearFuelMenu(int id, Inventory inventory, NuclearFuelBlockEntity machine) { this(id, inventory, machine.getBlockPos(), machine); }
    public NuclearFuelMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos(), null);
    }
    private NuclearFuelMenu(int id, Inventory inventory, BlockPos pos, NuclearFuelBlockEntity machine) {
        super(ModMenus.NUCLEAR_FUEL.get(), id);
        this.machine = machine; this.pos = pos; this.player = inventory.player;
        materials = machine == null ? new ItemStackHandler(5) : machine.materials();
        IItemHandler upgrades = machine == null ? new ItemStackHandler(3) : machine.upgrades();
        for (int index = 0; index < 5; index++) addSlot(materialSlot(index, 12 + index * 40, 48));
        for (int index = 0; index < 3; index++) addSlot(new SlotItemHandler(upgrades, index, 238 + index * 22, 154));
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column + row * 9 + 9, 110 + column * 18, 242 + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 110 + column * 18, 300));
        if (machine != null) state = machine.menuState();
        layoutInputs();
    }
    public NuclearFuelBlockEntity machine() { return machine; }
    public long value(int index) { return state[index]; }
    public FuelMode mode() { return FuelMode.values()[Math.floorMod((int) value(0), 4)]; }
    public FuelFeed feed() { return FuelFeed.values()[Math.floorMod((int) value(1), 2)]; }
    public void updateState(long[] values) { if (values.length == FuelStatePayload.SIZE) { state = values.clone(); layoutInputs(); } }
    private Slot materialSlot(int index, int x, int y) {
        return new SlotItemHandler(materials, index, x, y) {
            @Override public int getMaxStackSize() { return 64; }
            @Override public int getMaxStackSize(ItemStack stack) { return stack.getMaxStackSize(); }
        };
    }
    private void layoutInputs() {
        int inputRow = 0; int storedSlot = 0;
        for (int index = 0; index < 5; index++) {
            Slot slot = slots.get(index);
            int x = value(22 + index) > 0 ? 12 : 12 + storedSlot++ * 20;
            int y = value(22 + index) > 0 ? 56 + inputRow++ * 18 : 186;
            if (slot.x != x || slot.y != y) {
                Slot moved = materialSlot(index, x, y);
                moved.index = index;
                slots.set(index, moved);
            }
        }
    }
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (machine != null && player instanceof ServerPlayer server && (++syncTicks % 5 == 0 || lastSent == null)) {
            long[] values = machine.menuState();
            state = values; layoutInputs();
            if (!Arrays.equals(lastSent, values)) { xiabis.modpack.toolbox.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> server), new FuelStatePayload(containerId, values)); lastSent = values; }
        }
    }
    public Direction guiDirection(int index) {
        Direction front = player.level().getBlockState(pos).hasProperty(NuclearFuelBlock.FACING)
                ? player.level().getBlockState(pos).getValue(NuclearFuelBlock.FACING) : Direction.NORTH;
        return switch (index) { case 0 -> Direction.UP; case 1 -> front.getCounterClockWise(); case 2 -> front;
            case 3 -> front.getClockWise(); case 4 -> front.getOpposite(); default -> Direction.DOWN; };
    }
    public FuelFaceMode face(int index) { return FuelFaceMode.byIndex((int) value(33 + guiDirection(index).get3DDataValue())); }
    @Override public boolean stillValid(Player player) { return stillValid(ContainerLevelAccess.create(player.level(), pos), player, ModBlocks.NUCLEAR_FUEL.get()); }
    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if (machine != null && slotId >= 0 && slotId < 5 && type == ClickType.PICKUP && (button == 0 || button == 1)
                && machine.materials().isItemValid(slotId, getCarried())) {
            ItemStack offered = getCarried().copyWithCount(button == 1 ? 1 : getCarried().getCount());
            int accepted = offered.getCount() - machine.materials().insertItem(slotId, offered, false).getCount();
            if (accepted > 0) { getCarried().shrink(accepted); broadcastChanges(); }
            return;
        }
        super.clicked(slotId, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(); ItemStack original = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (machine != null) {
            int before = stack.getCount();
            for (int material = 0; material < 5 && !stack.isEmpty(); material++) {
                ItemStack remainder = machine.materials().insertItem(material, stack, false);
                stack.setCount(remainder.getCount());
            }
            if (!stack.isEmpty()) moveItemStackTo(stack, 5, MACHINE_SLOTS, false);
            if (stack.getCount() == before) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) return ItemStack.EMPTY;
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return original;
    }
}
