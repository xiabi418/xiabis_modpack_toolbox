package xiabis.modpack.toolbox.compat.mekanism;

/**
 * Capability wiring for the nuclear fuel synthesizer.
 *
 * <p>1.20.1 has no per-block-entity capability registration event, so the machine exposes its
 * Forge and Mekanism capabilities through {@code getCapability} on the block entity itself. This
 * class stays as the Mekanism-detection marker used by the mod constructor.
 */
public final class NuclearFuelCapabilities {
    private NuclearFuelCapabilities() {
    }
}
