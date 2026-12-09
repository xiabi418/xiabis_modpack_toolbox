package xiabis.modpack.toolbox.registry;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import xiabis.modpack.toolbox.XmtMod;

/**
 * Armor material of the omni armor.
 *
 * <p>1.20.1 does not register armor materials at all: they are plain objects handed to the
 * {@link ArmorItem} constructor, and the real armor / toughness values are applied as attribute
 * modifiers by {@code ArmorSupport}.
 */
public final class ModArmorMaterials {
    public static final ArmorMaterial OMNI_ARMOR = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 640; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return 0; }
        @Override public int getEnchantmentValue() { return 30; }
        @Override public net.minecraft.sounds.SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.DIAMOND); }
        @Override public String getName() { return XmtMod.MOD_ID + ":omni_armor"; }
        @Override public float getToughness() { return 0.0F; }
        @Override public float getKnockbackResistance() { return 0.0F; }
    };

    private ModArmorMaterials() {
    }
}
