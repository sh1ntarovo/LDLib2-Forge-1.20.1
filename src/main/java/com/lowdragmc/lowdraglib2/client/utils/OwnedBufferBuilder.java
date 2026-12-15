package com.lowdragmc.lowdraglib2.client.utils;

import com.lowdragmc.lowdraglib2.core.mixins.accessor.BufferBuilderMixin;
import com.mojang.blaze3d.vertex.BufferBuilder;
import org.lwjgl.system.MemoryUtil;

/**
 * A scene-owned 1.20 builder with the explicit lifetime supplied by ByteBufferBuilder in 1.21.
 * Close only after all rendered views have been uploaded/released; never wrap shared builders.
 */
public final class OwnedBufferBuilder extends BufferBuilder implements AutoCloseable {
    private boolean closed;

    public OwnedBufferBuilder(int size) {
        super(size);
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        discard();
        // MemoryTracker.create/resize use this allocator without installing a GC cleaner.
        var allocation = ((BufferBuilderMixin) (Object) this).ldlib2$getBuffer();
        MemoryUtil.getAllocator(false).free(MemoryUtil.memAddress0(allocation));
    }
}
