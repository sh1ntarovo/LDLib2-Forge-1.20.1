package com.lowdragmc.lowdraglib2.client.utils;

import com.mojang.blaze3d.vertex.*;
import it.unimi.dsi.fastutil.ints.IntConsumer;
import org.apache.commons.lang3.mutable.MutableLong;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.jetbrains.annotations.Nullable;

public class MeshDataSortResult {
    public final Vector3f[] centroids;
    public final VertexFormat.IndexType indexType;
    public final VertexFormat.Mode mode;
    public final ByteBuffer indexBuffer;

    public MeshDataSortResult(Vector3f[] centroids, VertexFormat.IndexType indexType, VertexFormat.Mode mode) {
        this(centroids, indexType, mode, null);
    }

    public MeshDataSortResult(Vector3f[] centroids, VertexFormat.IndexType indexType,
                              VertexFormat.Mode mode, ByteBuffer indexBuffer) {
        this.centroids = centroids;
        this.indexType = indexType;
        this.mode = mode;
        this.indexBuffer = indexBuffer;
    }

    public void applyTo(BufferBuilder.RenderedBuffer meshData) {
        if (meshData instanceof MeshDataAccessor accessor) {
            accessor.setIndexBuffer(indexBuffer);
        }
    }

    @Nullable
    public ByteBuffer buildSortedIndexBuffer(BufferBuilder bufferBuilder, VertexSorting sorting) {
        int[] primitiveIndices = sorting.sort(this.centroids);
        
        return switch (mode) {
            case TRIANGLES -> buildTriangleIndexBuffer(bufferBuilder, primitiveIndices);
            case QUADS -> buildQuadIndexBuffer(bufferBuilder, primitiveIndices);
            case LINES -> buildExpandedLineIndexBuffer(primitiveIndices);
            case DEBUG_LINES -> buildLineIndexBuffer(bufferBuilder, primitiveIndices);
            default -> null;
        };
    }
    
    private ByteBuffer buildTriangleIndexBuffer(BufferBuilder bufferBuilder, int[] primitiveIndices) {
        ByteBuffer result = ByteBuffer.allocateDirect(primitiveIndices.length * 3 * this.indexType.bytes).order(ByteOrder.nativeOrder());
        long memoryAddress = MemoryUtil.memAddress(result);
        IntConsumer indexWriter = createIndexWriter(memoryAddress, this.indexType);
        
        for (int primitiveIndex : primitiveIndices) {
            int baseVertexIndex = primitiveIndex * 3;
            indexWriter.accept(baseVertexIndex);
            indexWriter.accept(baseVertexIndex + 1);
            indexWriter.accept(baseVertexIndex + 2);
        }
        
        return result;
    }
    
    private ByteBuffer buildQuadIndexBuffer(BufferBuilder bufferBuilder, int[] primitiveIndices) {
        ByteBuffer result = ByteBuffer.allocateDirect(primitiveIndices.length * 6 * this.indexType.bytes).order(ByteOrder.nativeOrder());
        long memoryAddress = MemoryUtil.memAddress(result);
        IntConsumer indexWriter = createIndexWriter(memoryAddress, this.indexType);
        
        for (int primitiveIndex : primitiveIndices) {
            int baseVertexIndex = primitiveIndex * 4;
            // 两个三角形：(0,1,2) 和 (2,3,0)
            indexWriter.accept(baseVertexIndex);
            indexWriter.accept(baseVertexIndex + 1);
            indexWriter.accept(baseVertexIndex + 2);
            indexWriter.accept(baseVertexIndex + 2);
            indexWriter.accept(baseVertexIndex + 3);
            indexWriter.accept(baseVertexIndex);
        }
        
        return result;
    }
    
    private ByteBuffer buildExpandedLineIndexBuffer(int[] primitiveIndices) {
        ByteBuffer result = ByteBuffer.allocateDirect(primitiveIndices.length * 6 * this.indexType.bytes).order(ByteOrder.nativeOrder());
        IntConsumer indexWriter = createIndexWriter(MemoryUtil.memAddress(result), this.indexType);
        for (int primitiveIndex : primitiveIndices) {
            int baseVertexIndex = primitiveIndex * 4;
            // Match RenderSystem's line index order, including the endpoint parity.
            indexWriter.accept(baseVertexIndex);
            indexWriter.accept(baseVertexIndex + 1);
            indexWriter.accept(baseVertexIndex + 2);
            indexWriter.accept(baseVertexIndex + 3);
            indexWriter.accept(baseVertexIndex + 2);
            indexWriter.accept(baseVertexIndex + 1);
        }
        return result;
    }

    private ByteBuffer buildLineIndexBuffer(BufferBuilder bufferBuilder, int[] primitiveIndices) {
        ByteBuffer result = ByteBuffer.allocateDirect(primitiveIndices.length * 2 * this.indexType.bytes).order(ByteOrder.nativeOrder());
        long memoryAddress = MemoryUtil.memAddress(result);
        IntConsumer indexWriter = createIndexWriter(memoryAddress, this.indexType);
        
        for (int primitiveIndex : primitiveIndices) {
            int baseVertexIndex = primitiveIndex * 2;
            indexWriter.accept(baseVertexIndex);
            indexWriter.accept(baseVertexIndex + 1);
        }
        
        return result;
    }
    
    private IntConsumer createIndexWriter(long index, VertexFormat.IndexType type) {
        MutableLong mutableLong = new MutableLong(index);
        
        return switch (type) {
            case SHORT -> value -> MemoryUtil.memPutShort(mutableLong.getAndAdd(2L), (short) value);
            case INT -> value -> MemoryUtil.memPutInt(mutableLong.getAndAdd(4L), value);
        };
    }
}
