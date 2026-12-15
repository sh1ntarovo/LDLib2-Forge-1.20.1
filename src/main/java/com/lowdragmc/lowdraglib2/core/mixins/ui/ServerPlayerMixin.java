package com.lowdragmc.lowdraglib2.core.mixins.ui;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.Local;
import com.lowdragmc.lowdraglib2.gui.factory.IContainerUIHolder;
import net.minecraft.world.MenuProvider;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib2.gui.event.ContainerMenuEvent;
import com.lowdragmc.lowdraglib2.gui.holder.IModularUIHolder;
import com.lowdragmc.lowdraglib2.networking.s2c.SPacketOpenModularUI;
import com.lowdragmc.lowdraglib2.utils.ByteBufUtil;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @ModifyExpressionValue(method = "openMenu", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/MenuProvider;createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu ldlib2$onOpenMenu(AbstractContainerMenu menu,
            @Share("ldlib2$menu") LocalRef<AbstractContainerMenu> captured) {
        if (menu != null) MinecraftForge.EVENT_BUS.post(new ContainerMenuEvent.Create((ServerPlayer)(Object)this, menu));
        captured.set(menu);
        return menu;
    }

    @WrapOperation(method = "openMenu", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void ldlib2$sendScreen(ServerGamePacketListenerImpl connection, Packet<?> packet, Operation<Void> original,
            @Share("ldlib2$menu") LocalRef<AbstractContainerMenu> captured,
            @Local(argsOnly = true) MenuProvider provider) {
        var menu = captured.get();
        if (menu instanceof IModularUIHolder holder && holder.hasModularUI() && packet instanceof ClientboundOpenScreenPacket open) {
            var player = (ServerPlayer)(Object)this;
            byte[] data = ByteBufUtil.writeCustomData(buffer -> {
                if (provider instanceof IContainerUIHolder factory) factory.writeClientSideData(menu, buffer);
                holder.writeInitialData(buffer);
            }, player.level().registryAccess());
            SPacketOpenModularUI.send(player, menu, open.getTitle(), data);
        } else original.call(connection, packet);
    }
}
