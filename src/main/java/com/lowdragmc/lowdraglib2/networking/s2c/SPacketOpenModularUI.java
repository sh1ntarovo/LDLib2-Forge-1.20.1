package com.lowdragmc.lowdraglib2.networking.s2c;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.networking.compat.*;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/** Carries factory extra data followed by initial field state, opening only after all fragments arrive. */
public record SPacketOpenModularUI(int transferId, int windowId, ResourceLocation menuType, Component title,
                                   int totalLength, int offset, byte[] fragment) implements CustomPacketPayload {
    public static final Type<SPacketOpenModularUI> TYPE = new Type<>(LDLib2.id("open_modular_ui"));
    private static final AtomicInteger TRANSFER_IDS = new AtomicInteger();
    public static final StreamCodec<RegistryFriendlyByteBuf, SPacketOpenModularUI> CODEC = StreamCodec.ofMember(
            SPacketOpenModularUI::write, SPacketOpenModularUI::read);

    public static void send(ServerPlayer player, AbstractContainerMenu menu, Component title, byte[] data) {
        MenuPayloadAssembler.validateSize(data.length);
        int transferId = TRANSFER_IDS.incrementAndGet();
        ResourceLocation type = BuiltInRegistries.MENU.getKey(menu.getType());
        if (type == null) throw new IllegalArgumentException("Unregistered Modular UI menu type");
        for (int offset = 0; offset < data.length || offset == 0; offset += MenuPayloadAssembler.FRAGMENT_BYTES) {
            int end = Math.min(data.length, offset + MenuPayloadAssembler.FRAGMENT_BYTES);
            PacketDistributor.sendToPlayer(player, new SPacketOpenModularUI(transferId, menu.containerId, type,
                    title, data.length, offset, Arrays.copyOfRange(data, offset, end)));
        }
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(transferId);
        buffer.writeVarInt(windowId);
        buffer.writeResourceLocation(menuType);
        buffer.writeComponent(title);
        buffer.writeVarInt(totalLength);
        buffer.writeVarInt(offset);
        buffer.writeByteArray(fragment);
    }

    private static SPacketOpenModularUI read(RegistryFriendlyByteBuf buffer) {
        int transfer = buffer.readVarInt();
        int window = buffer.readVarInt();
        ResourceLocation type = buffer.readResourceLocation();
        Component title = buffer.readComponent();
        int length = buffer.readVarInt();
        MenuPayloadAssembler.validateSize(length);
        int offset = buffer.readVarInt();
        return new SPacketOpenModularUI(transfer, window, type, title, length, offset,
                buffer.readByteArray(MenuPayloadAssembler.FRAGMENT_BYTES));
    }

    public static void execute(SPacketOpenModularUI packet, IPayloadContext context) {
        ClientHandler.accept(packet);
    }

    @Override public Type<SPacketOpenModularUI> type() { return TYPE; }

    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = LDLib2.MOD_ID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
    public static final class ClientHandler {
        private static final MenuPayloadAssembler ASSEMBLER = new MenuPayloadAssembler();
        private static SPacketOpenModularUI first;

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void disconnected(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            ASSEMBLER.reset();
            first = null;
        }

        private static void accept(SPacketOpenModularUI packet) {
            if (packet.offset == 0) first = packet;
            if (first == null || first.transferId != packet.transferId || first.windowId != packet.windowId
                    || !first.menuType.equals(packet.menuType) || !first.title.equals(packet.title))
                throw new IllegalArgumentException("Inconsistent Modular UI fragment metadata");
            byte[] data = ASSEMBLER.accept(packet.transferId, packet.totalLength, packet.offset, packet.fragment);
            if (data == null) return;
            first = null;
            open(packet, data);
        }

        @SuppressWarnings("unchecked")
        private static void open(SPacketOpenModularUI packet, byte[] data) {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft.player == null) return;
            var type = (net.minecraft.world.inventory.MenuType<AbstractContainerMenu>) BuiltInRegistries.MENU.get(packet.menuType);
            net.minecraft.client.gui.screens.MenuScreens.getScreenFactory(type, minecraft, packet.windowId, packet.title)
                    .ifPresent(factory -> {
                        var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(data), minecraft.player.level().registryAccess());
                        try {
                            // MenuTypeMixin posts Create and reads initial state before the screen is constructed.
                            var menu = type.create(packet.windowId, minecraft.player.getInventory(), buffer);
                            var screen = factory.create(menu, minecraft.player.getInventory(), packet.title);
                            minecraft.player.containerMenu = screen.getMenu();
                            minecraft.setScreen(screen);
                        } finally { buffer.release(); }
                    });
        }
    }
}
