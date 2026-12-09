package xiabis.modpack.toolbox.network;

import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A GUI click on the omni greenhouse screen.
 *
 * <p>{@code action}: 0 = toggle active output, 1 = toggle active input, 2..7 = cycle the face mode of
 * GUI face {@code action - 2}. {@code value} is +1 for a left click and -1 for a right click.</p>
 */
public record GreenhouseConfigPayload(int action, int value) {
    public static final int ACTION_ACTIVE_OUTPUT = 0;
    public static final int ACTION_ACTIVE_INPUT = 1;
    public static final int ACTION_FACE_BASE = 2;

    public static GreenhouseConfigPayload face(int guiFaceIndex, int direction) {
        return new GreenhouseConfigPayload(ACTION_FACE_BASE + guiFaceIndex, direction);
    }

    public static String faceLetter(Direction direction) {
        return switch (direction) {
            case UP -> "U";
            case DOWN -> "D";
            case NORTH -> "N";
            case SOUTH -> "S";
            case WEST -> "W";
            case EAST -> "E";
        };
    }

    public static GreenhouseConfigPayload decode(FriendlyByteBuf buffer) {
        return new GreenhouseConfigPayload(buffer.readVarInt(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(this.action);
        buffer.writeVarInt(this.value);
    }
}
