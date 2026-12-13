package xiabis.modpack.toolbox.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

/**
 * The "unbreakable" enchantment.
 *
 * <p>It applies to any item that can hold enchantments and has durability, which is exactly the
 * vanilla {@link EnchantmentCategory#BREAKABLE} category. The actual effect is the vanilla
 * {@code Unbreakable} tag, kept in sync with the enchantment level by {@code UnbreakableSupport}:
 * when the enchantment disappears (grindstone, anvil, curse removal) the tag goes with it.
 */
public class UnbreakableEnchantment extends Enchantment {
    public UnbreakableEnchantment() {
        super(Rarity.VERY_RARE, EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
    }

    @Override
    public int getMinLevel() {
        return 1;
    }

    @Override
    public int getMaxLevel() {
        return 1;
    }

    @Override
    public int getMinCost(int level) {
        return 25;
    }

    @Override
    public int getMaxCost(int level) {
        return 75;
    }

    /** Any damageable, enchantable item may take it; that is what the category already allows. */
    @Override
    public boolean canEnchant(ItemStack stack) {
        return stack.isDamageableItem();
    }

    @Override
    public boolean isTreasureOnly() {
        return true;
    }

    @Override
    public boolean isDiscoverable() {
        return false;
    }

    @Override
    public boolean isTradeable() {
        return false;
    }
}
