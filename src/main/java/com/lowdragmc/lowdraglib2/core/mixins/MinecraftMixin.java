package com.lowdragmc.lowdraglib2.core.mixins;
import com.lowdragmc.lowdraglib2.client.window.OsWindowManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class MinecraftMixin implements com.lowdragmc.lowdraglib2.client.utils.MinecraftAccessor {
    @org.spongepowered.asm.mixin.Unique private long ldlib2$clientTickCount;
    @Override public long ldlib2$getClientTickCount() { return ldlib2$clientTickCount; }
    @Inject(method = "tick", at = @At("TAIL"))
    private void ldlib2$countTick(CallbackInfo ci) { ldlib2$clientTickCount++; }

    @Inject(method = "close", at = @At("HEAD"))
    private void ldlib2$closeWindows(CallbackInfo ci) { OsWindowManager.onGameShuttingDown(); }
}
