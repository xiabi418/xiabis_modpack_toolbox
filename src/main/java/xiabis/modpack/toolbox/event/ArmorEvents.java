package xiabis.modpack.toolbox.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.TickEvent;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.util.ArmorSupport;

/**
 * Server side effects of the omni armor: the armor / toughness bonus, the immunity to every damage
 * source except {@code /kill} and the removal of darkness / blindness.
 */
@EventBusSubscriber(modid = XmtMod.MOD_ID)
public final class ArmorEvents {
    private ArmorEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean worn = ArmorSupport.worn(player);
        ArmorSupport.applyCurioAttributes(player, worn);
        if (worn) {
            ArmorSupport.clearBlindingEffects(player);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!ArmorSupport.worn(player)) {
            return;
        }
        // "/kill" and only "/kill": everything else is blocked by design.
        if (event.getSource().is(DamageTypes.GENERIC_KILL)) {
            return;
        }
        event.setCanceled(true);
    }
}
