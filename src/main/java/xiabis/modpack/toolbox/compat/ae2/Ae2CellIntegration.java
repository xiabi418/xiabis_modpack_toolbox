package xiabis.modpack.toolbox.compat.ae2;

import appeng.api.client.StorageCellModels;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import xiabis.modpack.toolbox.registry.ModItems;

public final class Ae2CellIntegration {
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            StorageCellModels.registerModel(ModItems.INFINITY_BUILD_MATERIALS_CELL.get(),
                    new net.minecraft.resources.ResourceLocation("xiabis_modpack_toolbox", "block/drive/infinity_build_materials_cell"));
            StorageCellModels.registerModel(ModItems.INFINITY_FLUID_CELL.get(),
                    new net.minecraft.resources.ResourceLocation("xiabis_modpack_toolbox", "block/drive/infinity_fluid_cell"));
        });
    }

    private Ae2CellIntegration() {}
}
