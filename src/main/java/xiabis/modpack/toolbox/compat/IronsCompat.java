package xiabis.modpack.toolbox.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.fml.ModList;

/**
 * Reflection based access to the attributes Iron's Spellbooks registers. The dependency is
 * optional, so the fields are only resolved when the mod is present and every accessor is
 * nullable.
 */
public final class IronsCompat {
    private static final String ATTRIBUTE_REGISTRY =
            "io.redspace.ironsspellbooks.api.registry.AttributeRegistry";

    private static boolean resolved;
    private static Attribute spellPower;
    private static Attribute maxMana;
    private static Attribute cooldownReduction;
    private static Attribute manaRegen;

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        if (!ModList.get().isLoaded("irons_spellbooks")) {
            return;
        }
        try {
            Class<?> registry = Class.forName(ATTRIBUTE_REGISTRY);
            spellPower = attribute(registry, "SPELL_POWER");
            maxMana = attribute(registry, "MAX_MANA");
            cooldownReduction = attribute(registry, "COOLDOWN_REDUCTION");
            manaRegen = attribute(registry, "MANA_REGEN");
        } catch (ReflectiveOperationException | LinkageError exception) {
            spellPower = null;
            maxMana = null;
            cooldownReduction = null;
            manaRegen = null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Attribute holder(Class<?> registry, String name)
            throws ReflectiveOperationException {
        Field field = registry.getField(name);
        if (!Modifier.isStatic(field.getModifiers())) {
            return null;
        }
        Object value = field.get(null);
        return value instanceof Holder<?> holder ? (Attribute) holder : null;
    }

    /** True when every attribute this mod wants to touch exists. */
    public static boolean available() {
        resolve();
        return spellPower != null && maxMana != null && cooldownReduction != null && manaRegen != null;
    }

    public static Attribute spellPower() {
        resolve();
        return spellPower;
    }

    public static Attribute maxMana() {
        resolve();
        return maxMana;
    }

    public static Attribute cooldownReduction() {
        resolve();
        return cooldownReduction;
    }

    public static Attribute manaRegen() {
        resolve();
        return manaRegen;
    }

    private IronsCompat() {
    }
}
