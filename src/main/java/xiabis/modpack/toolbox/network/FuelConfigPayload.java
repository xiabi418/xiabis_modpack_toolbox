package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;

/** A GUI click on the nuclear fuel synthesizer screen. */
public record FuelConfigPayload(int action, int direction) {
    public static FuelConfigPayload decode(FriendlyByteBuf buffer) {
        return new FuelConfigPayload(buffer.readVarInt(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.action);
        buffer.writeVarInt(this.direction);
    }
}
