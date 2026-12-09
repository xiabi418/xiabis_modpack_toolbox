package xiabis.modpack.toolbox.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * Optional Apotheosis integration. The loot category mapping is data driven
 * ({@code data/apotheosis/data_maps/item/loot_category_overrides.json}); this class only seeds a
 * default socket count so gems can be inserted into the omni items.
 */
public final class ApotheosisCompat {
    public static final int DEFAULT_SOCKETS = 4;

    private static boolean resolved;
    private static boolean available;

    public static void applyDefaults(ItemStack stack) {
        if (!available()) {
            return;
        }
        // 1.20.1 Apotheosis stores the socket count in the stack's NBT.
        if (stack.getOrCreateTag().getInt("affix_sockets") < DEFAULT_SOCKETS) {
            stack.getOrCreateTag().putInt("affix_sockets", DEFAULT_SOCKETS);
        }
    }

    private static boolean available() {
        if (!resolved) {
            resolved = true;
            available = ModList.get() != null && ModList.get().isLoaded("apotheosis");
        }
        return available;
    }

    private ApotheosisCompat() {
    }
}
