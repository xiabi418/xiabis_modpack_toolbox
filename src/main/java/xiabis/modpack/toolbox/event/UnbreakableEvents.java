package xiabis.modpack.toolbox.event;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.util.UnbreakableSupport;

/**
 * Keeps the vanilla Unbreakable tag in step with the mod's unbreakable enchantment.
 *
 * <p>There is no single event that fires when an enchantment is removed, and grindstones, anvils,
 * disenchanting mods and creative-mode edits all take different paths. Rather than hook each one,
 * this class re-checks the stacks at the moments they can change and lets
 * {@link UnbreakableSupport#sync(ItemStack)} decide. The check is idempotent and cheap: it only
 * touches a stack whose tag and enchantment disagree.
 */
@Mod.EventBusSubscriber(modid = XmtMod.MOD_ID)
public final class UnbreakableEvents {

    /** Covers grindstone output, anvil output and anything else that rewrites the slots. */
    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        for (ItemStack stack : event.getEntity().getInventory().items) {
            UnbreakableSupport.sync(stack);
        }
        for (ItemStack stack : event.getEntity().getInventory().offhand) {
            UnbreakableSupport.sync(stack);
        }
        for (ItemStack stack : event.getEntity().getInventory().armor) {
            UnbreakableSupport.sync(stack);
        }
    }

    /** Anvils are the other common removal path; sync both sides of the trade. */
    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        UnbreakableSupport.sync(event.getLeft());
        UnbreakableSupport.sync(event.getRight());
        ItemStack output = event.getOutput();
        if (!output.isEmpty()) {
            UnbreakableSupport.sync(output);
        }
    }

    /** A player who picks up or crafts a book keeps a consistent stack from the first tick. */
    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        UnbreakableSupport.sync(event.getCrafting());
    }

    private UnbreakableEvents() {
    }
}
