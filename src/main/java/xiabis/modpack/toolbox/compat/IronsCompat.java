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
            spellPower = holder(registry, "SPELL_POWER");
            maxMana = holder(registry, "MAX_MANA");
            cooldownReduction = holder(registry, "COOLDOWN_REDUCTION");
            manaRegen = holder(registry, "MANA_REGEN");
        } catch (ReflectiveOperationException | LinkageError exception) {
            spellPower = null;
            maxMana = null;
            cooldownReduction = null;
            manaRegen = null;
        }
    }

    /**
     * 1.20.1 Iron's Spellbooks exposes the attributes as {@code RegistryObject<Attribute>}, while
     * later versions hand out the attribute (or a holder) directly. Resolve every shape.
     */
    private static Attribute holder(Class<?> registry, String name)
            throws ReflectiveOperationException {
        Field field = registry.getField(name);
        if (!Modifier.isStatic(field.getModifiers())) {
            return null;
        }
        Object value = field.get(null);
        if (value instanceof Attribute attribute) {
            return attribute;
        }
        if (value instanceof net.minecraftforge.registries.RegistryObject<?> object) {
            Object resolved = object.get();
            return resolved instanceof Attribute attribute ? attribute : null;
        }
        if (value instanceof net.minecraft.core.Holder<?> holder) {
            return holder.value() instanceof Attribute attribute ? attribute : null;
        }
        return null;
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
