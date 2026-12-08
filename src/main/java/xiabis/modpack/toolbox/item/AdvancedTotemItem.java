package xiabis.modpack.toolbox.item;

import net.minecraft.world.item.Item;
import xiabis.modpack.toolbox.config.XmtConfig;

/** A durable totem that uses the standard death-rescue effects through the mod event hook. */
public final class AdvancedTotemItem extends Item {
    /** Maximum number of uses (durability), taken from {@code advanced_totem.toml}. */
    public static int durability() {
        return XmtConfig.totemMaxUses();
    }

    public AdvancedTotemItem(Properties properties) {
        super(properties);
    }
}
