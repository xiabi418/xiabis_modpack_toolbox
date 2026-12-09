package xiabis.modpack.toolbox.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import xiabis.modpack.toolbox.block.PolishedConcreteBlock;
import net.minecraft.world.item.DyeColor;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.item.OmniWeaponItem;
import xiabis.modpack.toolbox.menu.CompressedCondenserMenu;
import xiabis.modpack.toolbox.registry.ModBlocks;
import xiabis.modpack.toolbox.registry.ModItems;
import xiabis.modpack.toolbox.registry.ModMenus;

@EventBusSubscriber(modid = XmtMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientModEvents {
    public static final String CATEGORY = "key.categories.xiabis_modpack_toolbox";
    public static final KeyMapping OPEN_ARMOR_MENU = new KeyMapping(
            "key.xiabis_modpack_toolbox.open_armor_menu",
            InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_H,
            "key.categories.xiabis_modpack_toolbox");

    public static final KeyMapping OPEN_MENU = new KeyMapping(
            "key.xiabis.modpack_toolbox.open_menu",
            InputConstants.Type.KEYSYM,
            org.lwjgl.glfw.GLFW.GLFW_KEY_V,
            CATEGORY);

    /** 1.20.1 wants an ARGB int; the diffuse colours are the values the block model tints with. */
    private static int tint(PolishedConcreteBlock block) {
        float[] rgb = block.color().getTextureDiffuseColors();
        int r = (int) (rgb[0] * 255.0F) & 0xFF;
        int g = (int) (rgb[1] * 255.0F) & 0xFF;
        int b = (int) (rgb[2] * 255.0F) & 0xFF;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> tint((PolishedConcreteBlock) state.getBlock()),
                ModBlocks.POLISHED_CONCRETE.values().stream().map(net.minecraftforge.registries.RegistryObject::get)
                        .toArray(net.minecraft.world.level.block.Block[]::new));
        event.register((state, level, pos, tintIndex) -> tint((PolishedConcreteBlock) state.getBlock()),
                ModBlocks.GLOWING_POLISHED_CONCRETE.values().stream().map(net.minecraftforge.registries.RegistryObject::get)
                        .toArray(net.minecraft.world.level.block.Block[]::new));
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                    && blockItem.getBlock() instanceof PolishedConcreteBlock block) {
                return tint(block);
            }
            return -1;
        }, ModItems.POLISHED_CONCRETE.values().stream().map(net.minecraftforge.registries.RegistryObject::get)
                .toArray(net.minecraft.world.item.Item[]::new));
        event.register((stack, tintIndex) -> {
            if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                    && blockItem.getBlock() instanceof PolishedConcreteBlock block) {
                return tint(block);
            }
            return -1;
        }, ModItems.GLOWING_POLISHED_CONCRETE.values().stream().map(net.minecraftforge.registries.RegistryObject::get)
                .toArray(net.minecraft.world.item.Item[]::new));
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN_ARMOR_MENU);
        event.register(OPEN_MENU);
    }

    /** Forge 1.20.1 has no menu-screen registration event; register while the client starts. */
    private static void registerScreens() {
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.FLOOR_BUILDER.get(), FloorBuilderScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.OMNI_GENERATOR.get(), OmniGeneratorScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.OMNI_ARMOR.get(), OmniArmorScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.OMNI_DIGGER.get(), OmniDiggerScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.OMNI_GREENHOUSE.get(), OmniGreenhouseScreen::new);
        if (ModMenus.NUCLEAR_FUEL != null) net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.NUCLEAR_FUEL.get(), NuclearFuelScreen::new);
        if (ModMenus.COMPRESSED_CONDENSER != null) net.minecraft.client.gui.screens.MenuScreens.register(ModMenus.COMPRESSED_CONDENSER.get(), CompressedCondenserScreen::new);
    }

    /** The weapon is not a vanilla bow, so the draw predicates have to be registered by hand. */
    @SubscribeEvent
    public static void registerItemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(ClientModEvents::registerScreens);
        if (net.minecraftforge.fml.ModList.get().isLoaded("ae2")) {
            xiabis.modpack.toolbox.compat.ae2.Ae2CellIntegration.clientSetup(event);
        }
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.OMNI_WEAPON.get(),
                    new net.minecraft.resources.ResourceLocation("minecraft", "pull"),
                    (stack, level, entity, seed) -> {
                        if (entity == null || entity.getUseItem() != stack) {
                            return 0.0F;
                        }
                        int used = stack.getUseDuration() - entity.getUseItemRemainingTicks();
                        int full = OmniWeaponItem.fullChargeTicks(stack);
                        return Math.min(1.0F, (float) used / (float) full);
                    });
            ItemProperties.register(ModItems.OMNI_WEAPON.get(),
                    new net.minecraft.resources.ResourceLocation("minecraft", "pulling"),
                    (stack, level, entity, seed) ->
                            entity != null && entity.getUseItem() == stack ? 1.0F : 0.0F);
        });
    }

    private ClientModEvents() {
    }
}
