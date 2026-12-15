package com.lowdragmc.lowdraglib2.core.mixins.accessor;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.nio.ByteBuffer;

/** Access the current allocation, including any replacement made when the builder grows. */
@Mixin(BufferBuilder.class)
public interface BufferBuilderMixin {
    @Accessor("buffer")
    ByteBuffer ldlib2$getBuffer();
}
