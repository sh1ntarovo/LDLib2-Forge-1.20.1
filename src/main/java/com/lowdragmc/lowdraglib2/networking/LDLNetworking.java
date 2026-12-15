package com.lowdragmc.lowdraglib2.networking;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.networking.both.*;
import com.lowdragmc.lowdraglib2.networking.s2c.SPacketAutoSyncBlockEntity;
import com.lowdragmc.lowdraglib2.networking.s2c.SPacketOpenModularUI;
import com.lowdragmc.lowdraglib2.networking.compat.*;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/** Native Forge 47 transport. Resource IDs make add-on registration independent of mod load order. */
public final class LDLNetworking {
    private static final String PROTOCOL = "ldlib2-forge-1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(LDLib2.id("main"),
            () -> PROTOCOL, LDLNetworking::acceptsVersion, LDLNetworking::acceptsVersion);
    private static final Map<ResourceLocation, Registration<?>> REGISTRATIONS = new ConcurrentHashMap<>();
    private static boolean registered;
    static {
        CHANNEL.registerMessage(0,Envelope.class,(message,buf)->{
            var payload=message.payload();
            buf.writeResourceLocation(payload.type().id());
            registration(payload.type().id()).encode(new RegistryFriendlyByteBuf(buf,Platform.getFrozenRegistry()),payload);
        },buf->{
            var id=buf.readResourceLocation();
            return new Envelope(registration(id).codec().decode(new RegistryFriendlyByteBuf(buf,Platform.getFrozenRegistry())));
        },(message,supplier)->{
            var context=supplier.get();
            var registration=registration(message.payload().type().id());
            if(registration.direction()!=null && registration.direction()!=context.getDirection())
                throw new IllegalStateException("Wrong direction for payload " + message.payload().type().id());
            context.enqueueWork(()->{
                Player player=context.getDirection().getReceptionSide().isServer() ? context.getSender() : ClientPlayer.get();
                if(player!=null)registration.handle(message.payload(),new IPayloadContext(player,context));
            });
            context.setPacketHandled(true);
        });
    }
    private static boolean acceptsVersion(String version) {
        return PROTOCOL.equals(version) || NetworkRegistry.ABSENT.equals(version) || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }
    private static Registration<?> registration(ResourceLocation id) {
        var registration=REGISTRATIONS.get(id);
        if(registration==null)throw new IllegalArgumentException("Unregistered LDLib payload: " + id);
        return registration;
    }
    public static PayloadRegistrar registrar(String namespace) {return new PayloadRegistrar(namespace);}
    public static synchronized void registerPayloads() {
        if(registered)return;
        registered=true;
        var registrar=registrar(LDLib2.MOD_ID);
        registrar.playToClient(SPacketOpenModularUI.TYPE,SPacketOpenModularUI.CODEC,SPacketOpenModularUI::execute);
        registrar.playToClient(SPacketAutoSyncBlockEntity.TYPE,SPacketAutoSyncBlockEntity.CODEC,SPacketAutoSyncBlockEntity::execute);
        registrar.playBidirectional(PacketUIRPCEvent.TYPE,PacketUIRPCEvent.CODEC,PacketUIRPCEvent::execute);
        registrar.playBidirectional(PacketUIRPCEventReturn.TYPE,PacketUIRPCEventReturn.CODEC,PacketUIRPCEventReturn::execute);
        registrar.playBidirectional(PacketRPCBlockEntity.TYPE,PacketRPCBlockEntity.CODEC,PacketRPCBlockEntity::execute);
        registrar.playBidirectional(PacketModularUISync.TYPE,PacketModularUISync.CODEC,PacketModularUISync::execute);
        registrar.playBidirectional(PacketRPCPacket.TYPE,PacketRPCPacket.CODEC,PacketRPCPacket::execute);
    }
    public static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type,StreamCodec<RegistryFriendlyByteBuf,T> codec,
            BiConsumer<T,IPayloadContext> handler,NetworkDirection direction) {
        if(REGISTRATIONS.putIfAbsent(type.id(),new Registration<>(codec,handler,direction))!=null)
            throw new IllegalArgumentException("Duplicate payload registration: " + type.id());
    }
    public record Envelope(CustomPacketPayload payload) { }
    private record Registration<T extends CustomPacketPayload>(StreamCodec<RegistryFriendlyByteBuf,T> codec,BiConsumer<T,IPayloadContext> handler,NetworkDirection direction) {
        @SuppressWarnings("unchecked") void encode(RegistryFriendlyByteBuf buf,CustomPacketPayload payload){codec.encode(buf,(T)payload);}
        @SuppressWarnings("unchecked") void handle(CustomPacketPayload payload,IPayloadContext context){handler.accept((T)payload,context);}
    }
    private static final class ClientPlayer {
        private static Player get() {return net.minecraft.client.Minecraft.getInstance().player;}
    }
}
