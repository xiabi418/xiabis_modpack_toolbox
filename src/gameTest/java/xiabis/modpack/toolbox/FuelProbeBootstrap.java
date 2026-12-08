package xiabis.modpack.toolbox;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Keeps ordinary development clients independent of JEI when the probe is disabled. */
@EventBusSubscriber(modid = XmtMod.MOD_ID, value = Dist.CLIENT)
public final class FuelProbeBootstrap {
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (Boolean.getBoolean("xmt.fuelProbe")) ClientFuelProbe.frame(event);
    }
}
