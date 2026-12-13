package xiabis.modpack.toolbox;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import xiabis.modpack.toolbox.network.ModNetwork;
import xiabis.modpack.toolbox.registry.ModBlockEntities;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.registry.ModEnchantments;
import xiabis.modpack.toolbox.registry.ModMenus;
import xiabis.modpack.toolbox.registry.ModPotions;
import xiabis.modpack.toolbox.registry.ModRecipes;
import xiabis.modpack.toolbox.worldgen.ModWorldgen;

@Mod(XmtMod.MOD_ID)
public class XmtMod {
    public static final String MOD_ID = "xiabis_modpack_toolbox";
    /** Shared logger, used for the occasional diagnostic message. */
    public static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    public XmtMod() {
        // 1.20.1 Forge instantiates the mod with a no-argument constructor and exposes the mod
        // event bus through FMLJavaModLoadingContext.
        IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        // Read config/xmt_config before anything registers items: durability values are baked into
        // the item properties at registration time.
        xiabis.modpack.toolbox.config.XmtConfig.load();
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.CREATIVE_TABS.register(modBus);
        ModPotions.POTIONS.register(modBus);
        ModEnchantments.ENCHANTMENTS.register(modBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modBus);
        ModRecipes.RECIPE_TYPES.register(modBus);
        ModNetwork.register();
        ModWorldgen.register(modBus);
        modBus.addListener(XmtMod::commonSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (ModList.get().isLoaded("ae2")) {
                xiabis.modpack.toolbox.item.InfiniteCellItem.registerHandler();
            }
            if (!ModList.get().isLoaded("curios")) {
                return;
            }
            Item flask = ModItems.MAGIC_POISON_BOTTLE.get();
            if (flask instanceof ICurioItem curio) {
                CuriosApi.registerCurio(flask, curio);
            }
            Item armor = ModItems.OMNI_ARMOR.get();
            if (armor instanceof ICurioItem curio) {
                CuriosApi.registerCurio(armor, curio);
            }
        });
    }



    public static ResourceLocation id(String path) {
        return new net.minecraft.resources.ResourceLocation(MOD_ID, path);
    }
}
