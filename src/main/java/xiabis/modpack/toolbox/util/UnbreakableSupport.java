package xiabis.modpack.toolbox.util;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.component.Unbreakable;

/**
 * Keeps the vanilla {@code unbreakable} component in sync with the mod's unbreakable enchantment.
 *
 * <p>On 1.21.1 the effect lives in {@link DataComponents#UNBREAKABLE}, while the enchantment is what
 * the player sees and what grindstones and anvils know how to remove. Binding them here means the
 * component appears when the enchantment is applied and disappears the moment it is gone, without
 * hooking every removal path.
 */
public final class UnbreakableSupport {
    private static final String ENCHANTMENT_ID = "unbreakable";

    /** Brings the component in line with the enchantment. Returns true when the stack changed. */
    public static boolean sync(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        boolean enchanted = has(stack);
        boolean marked = stack.has(DataComponents.UNBREAKABLE);
        if (enchanted == marked) {
            return false;
        }
        if (enchanted) {
            stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        } else {
            stack.remove(DataComponents.UNBREAKABLE);
        }
        return true;
    }

    /** True when the stack carries the mod's unbreakable enchantment. */
    public static boolean has(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ItemEnchantments enchantments = stack.getOrDefault(
                DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            var key = holder.unwrapKey();
            if (key.isPresent() && key.get().location().getPath().equals(ENCHANTMENT_ID)
                    && key.get().location().getNamespace().equals("xiabis_modpack_toolbox")) {
                return true;
            }
        }
        // The enchanted book stores its payload in a separate component.
        ItemEnchantments stored = stack.getOrDefault(
                DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> holder : stored.keySet()) {
            var key = holder.unwrapKey();
            if (key.isPresent() && key.get().location().getPath().equals(ENCHANTMENT_ID)
                    && key.get().location().getNamespace().equals("xiabis_modpack_toolbox")) {
                return true;
            }
        }
        return false;
    }

    private UnbreakableSupport() {
    }
}
