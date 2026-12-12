package xiabis.modpack.toolbox.compat;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fml.ModList;

/**
 * Wrench handlers that do not live on an item.
 *
 * <p>Most 1.20.1 machines run their wrench logic from a block or a static hook and only use the
 * wrench item as a marker, so proxying {@code Item#useOn} does nothing for them. AE2 is the clearest
 * case: {@code appeng.hooks.WrenchHook} owns the behaviour and the quartz wrench is just a token.
 * This class calls those entry points directly, through reflection so no optional mod is required at
 * compile time.
 */
public final class HookedWrenches {

    /** {@code WrenchHook.onPlayerUseBlock(Player, Level, InteractionHand, BlockHitResult)}. */
    private static final String AE2_WRENCH_HOOK = "appeng.hooks.WrenchHook";
    private static final String AE2_METHOD = "onPlayerUseBlock";

    private static Method ae2Hook;
    private static boolean ae2Resolved;

    /** Runs the mod-specific wrench action, or PASS when no installed mod handles it. */
    public static InteractionResult tryWrench(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        InteractionResult result = ae2(context, player);
        if (result.consumesAction()) {
            return result;
        }
        return InteractionResult.PASS;
    }

    /**
     * AE2 disassembles or rotates a machine when the held item is a wrench; the check is inside the
     * hook, so any item can be offered.
     */
    private static InteractionResult ae2(UseOnContext context, Player player) {
        Method method = ae2Hook();
        if (method == null) {
            return InteractionResult.PASS;
        }
        try {
            BlockHitResult hit = new BlockHitResult(
                    context.getClickLocation(),
                    context.getClickedFace(),
                    context.getClickedPos(),
                    context.isInside());
            Object value = method.invoke(null, player, context.getLevel(), context.getHand(), hit);
            return value instanceof InteractionResult interaction ? interaction : InteractionResult.PASS;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return InteractionResult.PASS;
        }
    }

    private static Method ae2Hook() {
        if (ae2Resolved) {
            return ae2Hook;
        }
        ae2Resolved = true;
        if (!ModList.get().isLoaded("ae2")) {
            return null;
        }
        try {
            Class<?> hook = Class.forName(AE2_WRENCH_HOOK);
            Method method = hook.getMethod(AE2_METHOD, Player.class, Level.class,
                    InteractionHand.class, BlockHitResult.class);
            ae2Hook = method;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            ae2Hook = null;
        }
        return ae2Hook;
    }

    private HookedWrenches() {
    }
}
