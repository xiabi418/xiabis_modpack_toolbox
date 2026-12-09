package xiabis.modpack.toolbox.item;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

import xiabis.modpack.toolbox.blockentity.OmniFluidTankBlockEntity;

public final class OmniFluidTankBlockItem extends BlockItem {
    public OmniFluidTankBlockItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        // 1.20.1 keeps the block entity payload in the stack's "BlockEntityTag" NBT.
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("BlockEntityTag", Tag.TAG_COMPOUND)) return;
        CompoundTag blockEntity = tag.getCompound("BlockEntityTag");
        if (!blockEntity.contains("Fluids", Tag.TAG_LIST)) return;

        ListTag entries = blockEntity.getList("Fluids", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            Fluid fluid;
            try {
                fluid = BuiltInRegistries.FLUID.get(
                        new net.minecraft.resources.ResourceLocation(entry.getString("Id")));
            } catch (RuntimeException ignored) {
                continue;
            }
            if (fluid == net.minecraft.world.level.material.Fluids.EMPTY) continue;
            int capacity = OmniFluidTankBlockEntity.capacity();
            int amount = Math.min(capacity, Math.max(0, entry.getInt("Amount")));
            if (amount <= 0) continue;
            Component name = new FluidStack(fluid, 1).getDisplayName();
            String quantity = amount >= capacity
                    ? "无限"
                    : amount + "mb/" + capacity + "mb";
            tooltip.add(Component.empty().append(name).append(" ").append(quantity)
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
