package xiabis.modpack.toolbox.network;

import net.minecraft.network.FriendlyByteBuf;

/** Full-width counters avoid the signed 16-bit truncation of vanilla container data. */
public record FuelStatePayload(int containerId, long[] values) {
    public static final int SIZE = 48;

    public FuelStatePayload {
        if (values.length != SIZE) throw new IllegalArgumentException("Invalid fuel menu state");
        values = values.clone();
    }

    @Override
    public long[] values() {
        return values.clone();
    }

    public static FuelStatePayload decode(FriendlyByteBuf buffer) {
        int id = buffer.readVarInt();
        long[] values = new long[SIZE];
        for (int index = 0; index < SIZE; index++) {
            values[index] = buffer.readVarLong();
        }
        return new FuelStatePayload(id, values);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.containerId);
        for (long value : this.values) {
            buffer.writeVarLong(value);
        }
    }
}
