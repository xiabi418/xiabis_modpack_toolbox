package xiabis.modpack.toolbox.worldgen;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Per-player "where did I come from" bookmarks for the private dimensions.
 *
 * <p>1.20.1 has no data attachments, so the map lives in the player's persistent NBT, which already
 * survives death and dimension changes.
 */
public record DimensionReturnPoint(ResourceLocation dimension, double x, double y, double z, float yaw,
                                   float pitch) {
    private static final String TAG = "XmtReturnPoints";

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", this.x);
        tag.putDouble("y", this.y);
        tag.putDouble("z", this.z);
        tag.putFloat("yaw", this.yaw);
        tag.putFloat("pitch", this.pitch);
        return tag;
    }

    private static DimensionReturnPoint load(ResourceLocation dimension, CompoundTag tag) {
        return new DimensionReturnPoint(dimension, tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"),
                tag.getFloat("yaw"), tag.getFloat("pitch"));
    }

    public static DimensionReturnPoint capture(ServerPlayer player) {
        return new DimensionReturnPoint(player.serverLevel().dimension().location(), player.getX(), player.getY(),
                player.getZ(), player.getYRot(), player.getXRot());
    }

    public void remember(ServerPlayer player, ResourceKey<Level> arrival) {
        CompoundTag root = player.getPersistentData().getCompound(TAG).copy();
        root.put(arrival.location().toString(), save());
        player.getPersistentData().put(TAG, root);
    }

    public static DimensionReturnPoint forCurrentDimension(ServerPlayer player) {
        CompoundTag root = player.getPersistentData().getCompound(TAG);
        String key = player.serverLevel().dimension().location().toString();
        if (!root.contains(key)) {
            return null;
        }
        return load(new net.minecraft.resources.ResourceLocation(key.replace('/', ':')), root.getCompound(key));
    }

    public boolean teleport(ServerPlayer player) {
        ServerLevel destination = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (destination == null) {
            return false;
        }
        player.teleportTo(destination, x, y, z, yaw, pitch);
        return player.serverLevel() == destination;
    }
}
