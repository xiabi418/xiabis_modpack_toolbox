package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;

/** A GUI click on the compressed matter condenser screen. */
public record CondenserConfigPayload(int action) {
    public static final int TOGGLE_OUTPUT = 0;
    public static final int TOGGLE_MODE = 1;

    public static CondenserConfigPayload decode(FriendlyByteBuf buffer) {
        return new CondenserConfigPayload(buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.action);
    }
}
