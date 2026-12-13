package xiabis.modpack.toolbox.registry;

import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.enchantment.UnbreakableEnchantment;

public final class ModEnchantments {
    public static final DeferredRegister<Enchantment> ENCHANTMENTS =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, XmtMod.MOD_ID);

    public static final RegistryObject<Enchantment> UNBREAKABLE =
            ENCHANTMENTS.register("unbreakable", UnbreakableEnchantment::new);

    private ModEnchantments() {
    }
}
