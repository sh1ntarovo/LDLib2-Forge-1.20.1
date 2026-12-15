package com.lowdragmc.lowdraglib2.networking.compat;

import com.lowdragmc.lowdraglib2.networking.LDLNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/** Forge 47 packet targets used by the LDLib2 API. */
public final class PacketDistributor {
    private PacketDistributor() { }
    public static void sendToServer(CustomPacketPayload packet) { LDLNetworking.CHANNEL.sendToServer(new LDLNetworking.Envelope(packet)); }
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
        LDLNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->player),new LDLNetworking.Envelope(packet));
    }
    public static void sendToAllPlayers(CustomPacketPayload packet) {
        LDLNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(),new LDLNetworking.Envelope(packet));
    }
    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos chunk, CustomPacketPayload packet) {
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(chunk,false)) sendToPlayer(player,packet);
    }
    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload packet) {
        LDLNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(()->entity),new LDLNetworking.Envelope(packet));
    }
    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload packet) {
        LDLNetworking.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->entity),new LDLNetworking.Envelope(packet));
    }
}
