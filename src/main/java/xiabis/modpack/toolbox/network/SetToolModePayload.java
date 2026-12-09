package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;

/** Client tells the server which omni tool mode was selected. */
public record SetToolModePayload(int mode, boolean silk) {
    public static SetToolModePayload decode(FriendlyByteBuf buffer) {
        return new SetToolModePayload(buffer.readVarInt(), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.mode);
        buffer.writeBoolean(this.silk);
    }
}
