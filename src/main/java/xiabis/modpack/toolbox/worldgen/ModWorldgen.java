package xiabis.modpack.toolbox.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;
import xiabis.modpack.toolbox.XmtMod;

/** Registers the codec referenced by the server-side dimension JSON files. */
public final class ModWorldgen {
    private ModWorldgen() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ModWorldgen::registerChunkGenerator);
    }

    private static void registerChunkGenerator(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.CHUNK_GENERATOR)) {
            event.register(Registries.CHUNK_GENERATOR,
                    helper -> helper.register(new net.minecraft.resources.ResourceLocation(XmtMod.MOD_ID, "private_dimension"),
                            com.mojang.serialization.Codec.unit(() -> null)));
        }
    }
}
