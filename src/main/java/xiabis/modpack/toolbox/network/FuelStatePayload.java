package xiabis.modpack.toolbox.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import xiabis.modpack.toolbox.XmtMod;

/** Full-width counters avoid the signed 16-bit truncation of vanilla container data. */
public record FuelStatePayload(int containerId, long[] values) implements CustomPacketPayload {
    public static final int SIZE = 48;
    public static final Type<FuelStatePayload> TYPE = new Type<>(XmtMod.id("fuel_state"));
    public FuelStatePayload {
        if (values.length != SIZE) throw new IllegalArgumentException("Invalid fuel menu state");
        values = values.clone();
    }
    @Override public long[] values() { return values.clone(); }
    public static final StreamCodec<RegistryFriendlyByteBuf, FuelStatePayload> CODEC = new StreamCodec<>() {
        @Override public FuelStatePayload decode(RegistryFriendlyByteBuf buffer) {
            int id = buffer.readVarInt();
            long[] values = new long[SIZE];
            for (int index = 0; index < SIZE; index++) values[index] = buffer.readVarLong();
            return new FuelStatePayload(id, values);
        }
        @Override public void encode(RegistryFriendlyByteBuf buffer, FuelStatePayload payload) {
            buffer.writeVarInt(payload.containerId);
            for (long value : payload.values) buffer.writeVarLong(value);
        }
    };
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
