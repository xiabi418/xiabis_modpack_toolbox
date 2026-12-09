package xiabis.modpack.toolbox.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import xiabis.modpack.toolbox.XmtMod;
import net.minecraftforge.fml.ModList;
import xiabis.modpack.toolbox.menu.CompressedCondenserMenu;
import xiabis.modpack.toolbox.menu.OmniGeneratorMenu;
import xiabis.modpack.toolbox.menu.FloorBuilderMenu;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, XmtMod.MOD_ID);

    public static final RegistryObject<MenuType<xiabis.modpack.toolbox.menu.NuclearFuelMenu>> NUCLEAR_FUEL = ModList.get().isLoaded("mekanism")
            ? MENUS.register("nuclear_fuel_synthesizer", () -> IForgeMenuType.create(xiabis.modpack.toolbox.menu.NuclearFuelMenu::new)) : null;

    public static final RegistryObject<MenuType<FloorBuilderMenu>> FLOOR_BUILDER =
            MENUS.register("floor_builder", () -> IForgeMenuType.create(
                    (id, inventory, buffer) -> new FloorBuilderMenu(id, inventory, buffer.readBlockPos())));

    public static final RegistryObject<MenuType<CompressedCondenserMenu>> COMPRESSED_CONDENSER = ModList.get().isLoaded("ae2")
            ? MENUS.register("compressed_condenser", () -> IForgeMenuType.create(CompressedCondenserMenu::fromBuffer))
            : null;

    public static final RegistryObject<MenuType<OmniGeneratorMenu>> OMNI_GENERATOR =
            MENUS.register("omni_generator",
                    () -> IForgeMenuType.create(OmniGeneratorMenu::new));

    public static final RegistryObject<MenuType<xiabis.modpack.toolbox.menu.OmniArmorMenu>> OMNI_ARMOR =
            MENUS.register("omni_armor", () -> IForgeMenuType.create(
                    (id, inventory, buffer) -> new xiabis.modpack.toolbox.menu.OmniArmorMenu(id, inventory,
                            xiabis.modpack.toolbox.util.ArmorSlotTarget.byOrdinal(buffer.readVarInt()))));

    public static final RegistryObject<MenuType<xiabis.modpack.toolbox.menu.OmniGreenhouseMenu>> OMNI_GREENHOUSE =
            MENUS.register("omni_greenhouse", () -> IForgeMenuType.create(
                    xiabis.modpack.toolbox.menu.OmniGreenhouseMenu::new));

    public static final RegistryObject<MenuType<xiabis.modpack.toolbox.menu.OmniDiggerMenu>> OMNI_DIGGER =
            MENUS.register("omni_digger", () -> IForgeMenuType.create(xiabis.modpack.toolbox.menu.OmniDiggerMenu::new));

    private ModMenus() {
    }
}
