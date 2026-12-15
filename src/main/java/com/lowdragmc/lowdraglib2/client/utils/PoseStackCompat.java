package com.lowdragmc.lowdraglib2.client.utils;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The matrix overload added after 1.20 also transforms normals. */
public final class PoseStackCompat {
    private PoseStackCompat() {}

    public static void mulPose(PoseStack stack, Matrix4f transform) {
        stack.mulPoseMatrix(transform);
        if ((transform.properties() & Matrix4f.PROPERTY_TRANSLATION) == 0) {
            var normalTransform = new Matrix3f(transform);
            if ((transform.properties() & Matrix4f.PROPERTY_ORTHONORMAL) == 0) {
                normalTransform.invert().transpose();
            }
            stack.last().normal().mul(normalTransform);
        }
    }

    /** 1.21's pose-aware consumer normalizes after a non-orthogonal transformation. */
    public static VertexConsumer normal(VertexConsumer consumer, Matrix3f transform, float x, float y, float z) {
        var normal = transform.transform(new Vector3f(x, y, z));
        if (normal.lengthSquared() > 0) normal.normalize();
        return consumer.normal(normal.x(), normal.y(), normal.z());
    }
}
