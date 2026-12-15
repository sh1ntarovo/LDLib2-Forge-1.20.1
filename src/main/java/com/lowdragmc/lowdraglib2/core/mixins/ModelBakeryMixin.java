package com.lowdragmc.lowdraglib2.core.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.client.renderer.IBlockRendererProvider;
import com.lowdragmc.lowdraglib2.client.renderer.IItemRendererProvider;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import net.minecraft.client.renderer.block.model.BlockModel;
import java.io.IOException;
import java.util.Map;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

/**
 * @author KilaBash
 * @date 2022/05/28
 */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryMixin {

    @Shadow abstract UnbakedModel getModel(ResourceLocation modelPath);
    @Shadow protected abstract BlockModel loadBlockModel(ResourceLocation modelPath) throws IOException;
    @Shadow @Final private Map<ResourceLocation, UnbakedModel> unbakedCache;

    @WrapOperation(method = "getModel",
              at = @At(value = "INVOKE",
                       target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;[Ljava/lang/Object;)V"))
    protected void injectStateToModelLocation(Logger instance, String s, Object[] objects, Operation<Void> original) {
        ResourceLocation id = objects[0] instanceof ResourceLocation rl ? rl : null;
        if (id != null) {
            if (id.getPath().startsWith("block/")) {
                id = id.withPath(id.getPath().substring("block/".length()));
            } else if (id.getPath().startsWith("item/")) {
                id = id.withPath(id.getPath().substring("item/".length()));
            }
            if (BuiltInRegistries.ITEM.get(id) instanceof IItemRendererProvider) {
                return;
            }
        }
        original.call(instance, s, objects);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "cacheAndQueueDependencies", at = @At("HEAD"), argsOnly = true)
    private UnbakedModel ldlib2$useProceduralBlockModel(UnbakedModel model, ResourceLocation location) {
        if (location instanceof ModelResourceLocation modelLocation && !modelLocation.getVariant().equals("inventory")) {
            var block = BuiltInRegistries.BLOCK.get(new ResourceLocation(location.getNamespace(), location.getPath()));
            if (block instanceof IBlockRendererProvider) {
                // getModel drains the same loading queue we are inside; re-entering it would
                // load this block state again and report a spurious circular dependency.
                return unbakedCache.computeIfAbsent(LDLib2.id("block/renderer_model"), id -> {
                    try { return loadBlockModel(id); }
                    catch (IOException error) {
                        LDLib2.LOGGER.error("Could not load the procedural renderer model", error);
                        return unbakedCache.get(ModelBakery.MISSING_MODEL_LOCATION);
                    }
                });
            }
        }
        return model;
    }
}
