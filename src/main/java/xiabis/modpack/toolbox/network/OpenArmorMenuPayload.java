package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;

/** Client asks the server to open the omni armor marker menu for the armor it is wearing/holding. */
public record OpenArmorMenuPayload() {
    public static OpenArmorMenuPayload decode(FriendlyByteBuf buffer) {
        return new OpenArmorMenuPayload();
    }

    public void encode(FriendlyByteBuf buffer) {
    }
}
