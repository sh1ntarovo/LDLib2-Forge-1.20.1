package com.lowdragmc.lowdraglib2.core.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.lowdragmc.lowdraglib2.client.renderer.IBlockRendererProvider;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.20.1 loads block states inside ModelBakery, before caching their dependencies. */
@Mixin(ModelBakery.class)
public abstract class BlockStateModelLoaderMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
        target = "Lorg/slf4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V", remap = false))
    private void ldlib2$suppressProceduralModelWarning(Logger logger, String message, Object first, Object second, Operation<Void> original) {
        if (second instanceof ModelResourceLocation model &&
            BuiltInRegistries.BLOCK.get(new ResourceLocation(model.getNamespace(), model.getPath())) instanceof IBlockRendererProvider) return;
        original.call(logger, message, first, second);
    }
}
