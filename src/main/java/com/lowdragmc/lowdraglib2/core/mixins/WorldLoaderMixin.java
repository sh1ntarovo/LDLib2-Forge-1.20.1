package com.lowdragmc.lowdraglib2.core.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Pair;
import com.lowdragmc.lowdraglib2.Platform;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(WorldLoader.class)
public abstract class WorldLoaderMixin {
    @ModifyExpressionValue(method = "load", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/WorldLoader$PackConfig;createResourceManager()Lcom/mojang/datafixers/util/Pair;"))
    private static Pair<WorldDataConfiguration, CloseableResourceManager> ldlib2$loadResourceManager(
            Pair<WorldDataConfiguration, CloseableResourceManager> loaded) {
        Platform.RESOURCE_MANAGER = loaded.getSecond();
        return loaded;
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static <R> void ldlib2$clearResourceManager(CallbackInfoReturnable<CompletableFuture<R>> cir) {
        cir.getReturnValue().whenComplete((result, failure) -> Platform.RESOURCE_MANAGER = null);
    }
}
