package xiabis.modpack.toolbox.network;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import xiabis.modpack.toolbox.XmtMod;
import xiabis.modpack.toolbox.blockentity.OmniGeneratorBlockEntity;
import xiabis.modpack.toolbox.item.OmniToolItem;
import xiabis.modpack.toolbox.menu.OmniGeneratorMenu;
import xiabis.modpack.toolbox.util.GeneratorFaceMode;
import xiabis.modpack.toolbox.util.ItemData;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(XmtMod.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private static int nextId;

    /** Convenience for client screens: 1.20.1 SimpleChannel has no sendToServer shortcut. */
    public static void sendToServer(Object message) {
        xiabis.modpack.toolbox.network.ModNetwork.sendToServer(message);
    }

    public static void register() {
        CHANNEL.messageBuilder(SetToolModePayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetToolModePayload::encode).decoder(SetToolModePayload::decode)
                .consumerMainThread((msg, ctx) -> handle(msg, ctx)).add();
        CHANNEL.messageBuilder(CondenserConfigPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CondenserConfigPayload::encode).decoder(CondenserConfigPayload::decode)
                .consumerMainThread(ModNetwork::handleCondenserConfig).add();
        CHANNEL.messageBuilder(GeneratorConfigPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GeneratorConfigPayload::encode).decoder(GeneratorConfigPayload::decode)
                .consumerMainThread(ModNetwork::handleGeneratorConfig).add();
        CHANNEL.messageBuilder(GreenhouseConfigPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GreenhouseConfigPayload::encode).decoder(GreenhouseConfigPayload::decode)
                .consumerMainThread(ModNetwork::handleGreenhouseConfig).add();
        CHANNEL.messageBuilder(OpenArmorMenuPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenArmorMenuPayload::encode).decoder(OpenArmorMenuPayload::decode)
                .consumerMainThread(ModNetwork::handleOpenArmorMenu).add();
        CHANNEL.messageBuilder(SetArmorMarkerPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetArmorMarkerPayload::encode).decoder(SetArmorMarkerPayload::decode)
                .consumerMainThread(ModNetwork::handleSetArmorMarker).add();
        CHANNEL.messageBuilder(FuelConfigPayload.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FuelConfigPayload::encode).decoder(FuelConfigPayload::decode)
                .consumerMainThread(ModNetwork::handleFuelConfig).add();
        CHANNEL.messageBuilder(FuelStatePayload.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(FuelStatePayload::encode).decoder(FuelStatePayload::decode)
                .consumerMainThread(ModNetwork::handleFuelState).add();
    }

    private static void handleFuelState(FuelStatePayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null && player.containerMenu instanceof xiabis.modpack.toolbox.menu.NuclearFuelMenu menu
                    && menu.containerId == payload.containerId()) {
                menu.updateState(payload.values());
            }
        });
        context.setPacketHandled(true);
    }

    private static void handle(SetToolModePayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            Player player = context.getSender();
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (stack.getItem() instanceof OmniToolItem) {
                    ItemData.setToolMode(stack, payload.mode());
                    ItemData.setSilkMode(stack, payload.silk());
                    if (player.level() instanceof ServerLevel serverLevel) {
                        OmniToolItem.applyState(stack, serverLevel.registryAccess());
                    }
                    player.getInventory().setChanged();
                    return;
                }
            }
        });
        context.setPacketHandled(true);
    }

    private static void handleFuelConfig(FuelConfigPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (!(context.getSender().containerMenu instanceof xiabis.modpack.toolbox.menu.NuclearFuelMenu menu)
                    || menu.machine() == null || !menu.stillValid(context.getSender())) return;
            var machine = menu.machine();
            int direction = payload.direction() < 0 ? -1 : 1;
            switch (payload.action()) {
                case 0 -> {
                    var values = xiabis.modpack.toolbox.fuel.FuelMode.values();
                    for (int step = 1; step <= values.length; step++) {
                        var mode = values[Math.floorMod(machine.mode().ordinal() + step * direction, values.length)];
                        if (!mode.requiresExtras() || net.minecraftforge.fml.ModList.get().isLoaded("mekanism_extras")) { machine.setMode(mode); break; }
                    }
                }
                case 1 -> machine.setFeed(machine.feed() == xiabis.modpack.toolbox.fuel.FuelFeed.RAW
                        ? xiabis.modpack.toolbox.fuel.FuelFeed.CHEMICAL : xiabis.modpack.toolbox.fuel.FuelFeed.RAW);
                case 2 -> { if (machine.mode().supportsLiquid()) machine.setLiquid(!machine.liquid()); }
                case 3 -> machine.setEnabled(!machine.enabled());
                case 4 -> machine.setActiveInput(!machine.activeInput());
                case 5 -> machine.setActiveOutput(!machine.activeOutput());
                case 12, 13, 14, 15, 16 -> machine.transferCarried(menu, payload.action());
                case 17 -> machine.setProductionRate(payload.direction());
                default -> {
                    int side = payload.action() - 6;
                    if (side < 0 || side >= 6) return;
                    var worldSide = menu.guiDirection(side);
                    machine.setFace(worldSide, machine.face(worldSide).next(direction));
                }
            }
            machine.refreshPlan();
            menu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }

    private static void handleCondenserConfig(CondenserConfigPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender().containerMenu instanceof xiabis.modpack.toolbox.menu.CompressedCondenserMenu menu
                    && menu.condenser() != null) {
                switch (payload.action()) {
                    case CondenserConfigPayload.TOGGLE_OUTPUT -> menu.condenser().toggleOutput();
                    case CondenserConfigPayload.TOGGLE_MODE -> menu.condenser().toggleMode();
                    default -> { return; }
                }
                menu.broadcastChanges();
            }
        });
        context.setPacketHandled(true);
    }
    private static void handleGeneratorConfig(GeneratorConfigPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (!(context.getSender().containerMenu instanceof OmniGeneratorMenu menu)) {
                return;
            }
            OmniGeneratorBlockEntity generator = menu.generator();
            if (generator == null) {
                return;
            }
            int direction = payload.value() < 0 ? -1 : 1;
            switch (payload.action()) {
                case GeneratorConfigPayload.ACTION_ACTIVE_OUTPUT ->
                        generator.setActiveOutput(!generator.activeOutput());
                case GeneratorConfigPayload.ACTION_ACTIVE_INPUT ->
                        generator.setActiveInput(!generator.activeInput());
                case GeneratorConfigPayload.ACTION_ENERGY_TYPE ->
                        generator.setEnergyType(generator.energyType().next(direction));
                default -> {
                    int guiFace = payload.action() - GeneratorConfigPayload.ACTION_FACE_BASE;
                    if (guiFace < 0 || guiFace > 5) {
                        return;
                    }
                    java.util.Objects.requireNonNull(menu.guiDirection(guiFace));
                    GeneratorFaceMode mode = generator.faceMode(menu.guiDirection(guiFace));
                    generator.setFaceMode(menu.guiDirection(guiFace), mode.next(direction));
                }
            }
            generator.setChanged();
            menu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }

    private static void handleGreenhouseConfig(GreenhouseConfigPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (!(context.getSender().containerMenu instanceof xiabis.modpack.toolbox.menu.OmniGreenhouseMenu menu)) {
                return;
            }
            xiabis.modpack.toolbox.blockentity.OmniGreenhouseBlockEntity greenhouse = menu.greenhouse();
            if (greenhouse == null) {
                return;
            }
            int direction = payload.value() < 0 ? -1 : 1;
            switch (payload.action()) {
                case GreenhouseConfigPayload.ACTION_ACTIVE_OUTPUT ->
                        greenhouse.setActiveOutput(!greenhouse.activeOutput());
                case GreenhouseConfigPayload.ACTION_ACTIVE_INPUT ->
                        greenhouse.setActiveInput(!greenhouse.activeInput());
                default -> {
                    int guiFace = payload.action() - GreenhouseConfigPayload.ACTION_FACE_BASE;
                    if (guiFace < 0 || guiFace > 5) {
                        return;
                    }
                    net.minecraft.core.Direction side = menu.guiDirection(guiFace);
                    xiabis.modpack.toolbox.util.GreenhouseFaceMode mode = greenhouse.faceMode(side);
                    greenhouse.setFaceMode(side, mode.next(direction));
                }
            }
            greenhouse.setChanged();
            menu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }

    private static void handleOpenArmorMenu(OpenArmorMenuPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (!(context.getSender() instanceof net.minecraft.server.level.ServerPlayer)) {
                return;
            }
            net.minecraft.server.level.ServerPlayer player = context.getSender();
            if (!xiabis.modpack.toolbox.util.ArmorSupport.hasArmor(player)) {
                return;
            }
            xiabis.modpack.toolbox.util.ArmorSlotTarget target =
                    xiabis.modpack.toolbox.util.ArmorSupport.resolveTarget(player);
            player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, ignored) -> new xiabis.modpack.toolbox.menu.OmniArmorMenu(id, inventory, target),
                    net.minecraft.network.chat.Component
                            .translatable("gui.xiabis_modpack_toolbox.omni_armor.title")));
        });
        context.setPacketHandled(true);
    }

    private static void handleSetArmorMarker(SetArmorMarkerPayload payload, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender().containerMenu instanceof xiabis.modpack.toolbox.menu.OmniArmorMenu menu) {
                menu.setMarker(payload.slot(), payload.stack().copyWithCount(1));
            }
        });
        context.setPacketHandled(true);
    }

    private ModNetwork() {
    }
}
