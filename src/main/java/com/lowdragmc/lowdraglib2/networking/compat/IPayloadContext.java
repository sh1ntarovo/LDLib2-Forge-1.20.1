package com.lowdragmc.lowdraglib2.networking.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import java.util.concurrent.CompletableFuture;

public record IPayloadContext(Player player, NetworkEvent.Context context) {
    public CompletableFuture<Void> enqueueWork(Runnable action) { return context.enqueueWork(action); }
}
