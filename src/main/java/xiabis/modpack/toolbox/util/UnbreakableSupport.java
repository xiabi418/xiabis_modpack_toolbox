package xiabis.modpack.toolbox.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import xiabis.modpack.toolbox.registry.ModEnchantments;

/**
 * Keeps the vanilla {@code Unbreakable} tag in sync with the mod's unbreakable enchantment.
 *
 * <p>The tag is what actually stops durability loss, while the enchantment is what the player sees
 * and what grindstones, anvils and other mods know how to remove. Binding them here means the effect
 * appears when the enchantment is applied and disappears the moment the enchantment is gone, without
 * needing to hook every removal path.
 */
public final class UnbreakableSupport {
    /** Vanilla's tag name; 1.20.1 has no DataComponents, so this is a plain NBT byte. */
    public static final String UNBREAKABLE_TAG = "Unbreakable";

    /** Brings the tag in line with the enchantment. Returns true when the stack changed. */
    public static boolean sync(ItemStack stack) {
        if (stack.isEmpty() || ModEnchantments.UNBREAKABLE == null) {
            return false;
        }
        boolean enchanted = EnchantmentHelper.getItemEnchantmentLevel(
                ModEnchantments.UNBREAKABLE.get(), stack) > 0;
        CompoundTag tag = stack.getTag();
        boolean tagged = tag != null && tag.contains(UNBREAKABLE_TAG);
        if (enchanted == tagged) {
            return false;
        }
        if (enchanted) {
            stack.getOrCreateTag().putBoolean(UNBREAKABLE_TAG, true);
        } else if (tag != null) {
            tag.remove(UNBREAKABLE_TAG);
            // Leave no empty tag behind: an empty compound makes the stack look modified.
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
        return true;
    }

    /** True when the stack carries the enchantment. */
    public static boolean has(ItemStack stack) {
        return ModEnchantments.UNBREAKABLE != null && !stack.isEmpty()
                && EnchantmentHelper.getItemEnchantmentLevel(ModEnchantments.UNBREAKABLE.get(), stack) > 0;
    }

    private UnbreakableSupport() {
    }
}
