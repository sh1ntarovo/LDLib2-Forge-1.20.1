package com.lowdragmc.lowdraglib2.core.mixins.accessor;
import com.lowdragmc.lowdraglib2.client.utils.MeshDataAccessor;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.nio.ByteBuffer;

/** Forge 1.20 stores vertices and indices together; keep sorted indices separately. */
@Mixin(BufferBuilder.RenderedBuffer.class)
public abstract class RenderedBufferMixin implements MeshDataAccessor {
    @Unique private ByteBuffer ldlib2$indices;
    @Override public ByteBuffer getIndexBuffer() { return ldlib2$indices; }
    @Override public void setIndexBuffer(ByteBuffer indices) { ldlib2$indices = indices; }

    @Inject(method = "indexBuffer", at = @At("HEAD"), cancellable = true)
    private void ldlib2$sortedIndices(CallbackInfoReturnable<ByteBuffer> cir) {
        if (ldlib2$indices != null) cir.setReturnValue(ldlib2$indices.duplicate().order(ldlib2$indices.order()));
    }

    @Inject(method = "drawState", at = @At("RETURN"), cancellable = true)
    private void ldlib2$sortedDrawState(CallbackInfoReturnable<BufferBuilder.DrawState> cir) {
        if (ldlib2$indices != null) {
            var original = cir.getReturnValue();
            cir.setReturnValue(new BufferBuilder.DrawState(original.format(), original.vertexCount(),
                    ldlib2$indices.remaining() / original.indexType().bytes, original.mode(),
                    original.indexType(), original.indexOnly(), false));
        }
    }
}
