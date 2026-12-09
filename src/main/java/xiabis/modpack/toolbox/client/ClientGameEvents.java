package xiabis.modpack.toolbox.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.item.OmniToolItem;

@EventBusSubscriber(modid = XmtMod.MOD_ID, value = Dist.CLIENT)
public final class ClientGameEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        HighlightCache.tick(minecraft);
        while (ClientModEvents.OPEN_ARMOR_MENU.consumeClick()) {
            if (xiabis.modpack.toolbox.util.ArmorSupport.hasArmor(minecraft.player)) {
                net.minecraftforge.network.PacketDistributor
                        .sendToServer(new xiabis.modpack.toolbox.network.OpenArmorMenuPayload());
            }
        }
        while (ClientModEvents.OPEN_MENU.consumeClick()) {
            ItemStack stack = minecraft.player.getMainHandItem();
            if (stack.getItem() instanceof OmniToolItem) {
                minecraft.setScreen(new OmniToolScreen(stack));
            }
        }
    }

    private ClientGameEvents() {
    }
}
