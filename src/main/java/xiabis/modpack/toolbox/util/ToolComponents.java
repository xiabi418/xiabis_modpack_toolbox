package xiabis.modpack.toolbox.util;

import xiabis.modpack.toolbox.config.XmtConfig;

/**
 * Mining numbers for the omni tool. 1.20.1 has no {@code tool} item component, so the item overrides
 * {@code getDestroySpeed} / {@code isCorrectToolForDrops} instead.
 */
public final class ToolComponents {
    /**
     * Fallback speed baked into the item. The real digging speed is driven by
     * {@code PlayerEvent.BreakSpeed}, which makes every block take the same time no matter
     * how hard it is, so this value is only used when no player is involved.
     */
    public static final float MINING_SPEED = 9.0F;

    /**
     * Vanilla progress per tick is {@code digSpeed / hardness / 30} (when the block is
     * harvestable), so {@code digSpeed = hardness * 30 / breakTicks} yields the configured break
     * time for any block. Read per call so config edits apply without reloading the class.
     */
    public static float speedPerHardness() {
        return 30.0F / XmtConfig.toolBreakTicks();
    }

    private ToolComponents() {
    }
}
