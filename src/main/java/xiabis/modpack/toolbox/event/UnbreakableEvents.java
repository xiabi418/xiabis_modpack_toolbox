package xiabis.modpack.toolbox.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.util.UnbreakableSupport;

/**
 * Keeps the unbreakable component in step with the mod's unbreakable enchantment.
 *
 * <p>No single event fires when an enchantment is removed, and grindstones, anvils, disenchanting
 * mods and creative-mode edits all take different paths. Rather than hook each one, this class
 * re-checks the stacks at the moments they can change and lets
 * {@link UnbreakableSupport#sync(ItemStack)} decide. The check is idempotent and cheap: it only
 * touches a stack whose component and enchantment disagree.
 */
@EventBusSubscriber(modid = XmtMod.MOD_ID)
public final class UnbreakableEvents {

    /** Covers grindstone output, anvil output and anything else that rewrites the slots. */
    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        var inventory = event.getEntity().getInventory();
        for (ItemStack stack : inventory.items) {
            UnbreakableSupport.sync(stack);
        }
        for (ItemStack stack : inventory.offhand) {
            UnbreakableSupport.sync(stack);
        }
        for (ItemStack stack : inventory.armor) {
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

    /** A crafted stack keeps a consistent component from the first tick. */
    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        UnbreakableSupport.sync(event.getCrafting());
    }

    private UnbreakableEvents() {
    }
}
