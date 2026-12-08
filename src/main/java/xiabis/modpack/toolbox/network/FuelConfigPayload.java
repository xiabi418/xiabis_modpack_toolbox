package xiabis.modpack.toolbox.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import xiabis.modpack.toolbox.XmtMod;

public record FuelConfigPayload(int action, int direction) implements CustomPacketPayload {
    public static final Type<FuelConfigPayload> TYPE = new Type<>(XmtMod.id("fuel_config"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FuelConfigPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FuelConfigPayload::action, ByteBufCodecs.VAR_INT, FuelConfigPayload::direction, FuelConfigPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
