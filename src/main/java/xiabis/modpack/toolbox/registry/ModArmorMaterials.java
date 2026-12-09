package xiabis.modpack.toolbox.registry;

import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import xiabis.modpack.toolbox.XmtMod;

/**
 * Armor material of the omni armor. 1.20.1 models armor materials as an interface rather than a
 * record, so this is a small anonymous implementation; the real armor and toughness values are
 * applied as attribute modifiers by {@code ArmorSupport}.
 */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(ForgeRegistries.ARMOR_MATERIALS, XmtMod.MOD_ID);

    public static final RegistryObject<ArmorMaterial> OMNI_ARMOR =
            ARMOR_MATERIALS.register("omni_armor", () -> new ArmorMaterial() {
                @Override public int getDurabilityForType(ArmorItem.Type type) { return 640; }
                @Override public int getDefenseForType(ArmorItem.Type type) { return 0; }
                @Override public int getEnchantmentValue() { return 30; }
                @Override public net.minecraft.sounds.SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
                @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.DIAMOND); }
                @Override public String getName() { return XmtMod.MOD_ID + ":omni_armor"; }
                @Override public float getToughness() { return 0.0F; }
                @Override public float getKnockbackResistance() { return 0.0F; }
            });

    private ModArmorMaterials() {
    }
}
