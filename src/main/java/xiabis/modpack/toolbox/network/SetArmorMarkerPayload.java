package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/** Places a single item (usually a block item dragged out of JEI) into one marker slot. */
public record SetArmorMarkerPayload(int slot, ItemStack stack) {
    public static SetArmorMarkerPayload decode(FriendlyByteBuf buffer) {
        return new SetArmorMarkerPayload(buffer.readVarInt(), buffer.readItem());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.slot);
        buffer.writeItem(this.stack);
    }
}
