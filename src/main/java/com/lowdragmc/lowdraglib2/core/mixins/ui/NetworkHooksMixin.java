package com.lowdragmc.lowdraglib2.core.mixins.ui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib2.gui.event.ContainerMenuEvent;
import com.lowdragmc.lowdraglib2.gui.holder.IModularUIHolder;
import com.lowdragmc.lowdraglib2.networking.s2c.SPacketOpenModularUI;
import com.lowdragmc.lowdraglib2.utils.ByteBufUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages;
import net.minecraftforge.network.simple.SimpleChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.util.function.Consumer;

/** Preserve Forge's lifecycle while constructing the menu exactly once before its initial data. */
@Mixin(value = NetworkHooks.class, remap = false)
public abstract class NetworkHooksMixin {
    private static final String OPEN = "openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;Ljava/util/function/Consumer;)V";

    @WrapOperation(method = OPEN, at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", remap = false))
    private static void ldlib2$writeInitial(Consumer<FriendlyByteBuf> writer, Object output, Operation<Void> original,
            @Local(argsOnly = true) ServerPlayer player, @Local(argsOnly = true) MenuProvider provider,
            @Share("ldlib2$menu") LocalRef<AbstractContainerMenu> captured,
            @Share("ldlib2$data") LocalRef<byte[]> initialData) {
        AbstractContainerMenu menu = provider.createMenu(player.containerCounter, player.getInventory(), player);
        captured.set(menu);
        if (menu != null) MinecraftForge.EVENT_BUS.post(new ContainerMenuEvent.Create(player, menu));
        if (menu instanceof IModularUIHolder holder && holder.hasModularUI()) {
            // Keep factory bytes before initial fields; leaving Forge's own buffer empty avoids its
            // 32600-byte limit. The send hook below substitutes the complete, fragmented payload.
            initialData.set(ByteBufUtil.writeCustomData(buffer -> {
                original.call(writer, buffer);
                holder.writeInitialData(buffer);
            }, player.level().registryAccess()));
        } else original.call(writer, output);
    }

    @WrapOperation(method = OPEN, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/MenuProvider;createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;", remap = true))
    private static AbstractContainerMenu ldlib2$reuseMenu(MenuProvider provider, int id, Inventory inventory, Player player,
            Operation<AbstractContainerMenu> original, @Share("ldlib2$menu") LocalRef<AbstractContainerMenu> captured) {
        return captured.get();
    }

    @WrapOperation(method = OPEN, at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/network/simple/SimpleChannel;sendTo(Ljava/lang/Object;Lnet/minecraft/network/Connection;Lnet/minecraftforge/network/NetworkDirection;)V", remap = false))
    private static void ldlib2$sendScreen(SimpleChannel channel, Object message, Connection connection, NetworkDirection direction,
            Operation<Void> original, @Local(argsOnly = true) ServerPlayer player,
            @Share("ldlib2$menu") LocalRef<AbstractContainerMenu> captured,
            @Share("ldlib2$data") LocalRef<byte[]> initialData) {
        byte[] data = initialData.get();
        if (data == null) {
            original.call(channel, message, connection, direction);
            return;
        }
        PlayMessages.OpenContainer open = (PlayMessages.OpenContainer) message;
        try { SPacketOpenModularUI.send(player, captured.get(), open.getName(), data); }
        finally { open.getAdditionalData().release(); }
    }
}
