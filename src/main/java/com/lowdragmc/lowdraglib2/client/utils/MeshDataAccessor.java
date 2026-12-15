package com.lowdragmc.lowdraglib2.client.utils;

import java.nio.ByteBuffer;

/** Overrides a rendered batch's element indices without rewriting its vertex data. */
public interface MeshDataAccessor {
    ByteBuffer getIndexBuffer();
    void setIndexBuffer(ByteBuffer indexBuffer);
}
