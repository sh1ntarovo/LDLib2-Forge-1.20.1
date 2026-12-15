package com.lowdragmc.lowdraglib2.networking.compat;

import com.lowdragmc.lowdraglib2.networking.LDLNetworking;
import net.minecraftforge.network.NetworkDirection;
import java.util.function.BiConsumer;

/** Allows add-on mods to register resource-identified messages on the LDLib Forge transport. */
public final class PayloadRegistrar {
    private final String namespace;
    public PayloadRegistrar(String namespace) {this.namespace=namespace;}
    public PayloadRegistrar optional() {return this;}
    public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<T,IPayloadContext> handler) {
        register(type,codec,handler,NetworkDirection.PLAY_TO_CLIENT);
    }
    public <T extends CustomPacketPayload> void playToServer(CustomPacketPayload.Type<T> type,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<T,IPayloadContext> handler) {
        register(type,codec,handler,NetworkDirection.PLAY_TO_SERVER);
    }
    public <T extends CustomPacketPayload> void playBidirectional(CustomPacketPayload.Type<T> type,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<T,IPayloadContext> handler) {
        register(type,codec,handler,null);
    }
    private <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type,StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<T,IPayloadContext> handler,NetworkDirection direction) {
        if(!namespace.equals(type.id().getNamespace()))throw new IllegalArgumentException("Packet namespace does not match registrar: " + type.id());
        LDLNetworking.register(type,codec,handler,direction);
    }
}
