package xiabis.modpack.toolbox.compat.allthemodium.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.level.BlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xiabis.modpack.toolbox.XmtMod;

@Pseudo
@Mixin(targets = "com.thevortex.allthemodium.events.BlockBreak", remap = false)
abstract class AllTheModiumBlockBreakMixin {
    @Unique
    private static final TagKey<Block> XMT_ATM_ORES = TagKey.create(Registries.BLOCK, XmtMod.id("allthemodium_ores"));

    @Inject(method = "on(Lnet/minecraftforge/event/level/BlockEvent$BreakEvent;)V",
            at = @At("HEAD"), cancellable = true)
    private static void xmt$skipOreRestriction(BlockEvent.BreakEvent event, CallbackInfo callback) {
        if (event.getState().is(XMT_ATM_ORES)) {
            // Return from ATM's listener. The event itself still reaches protection mods.
            callback.cancel();
        }
    }
}
