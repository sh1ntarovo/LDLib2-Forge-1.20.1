package com.lowdragmc.lowdraglib2.client.renderer;

import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.extensions.IForgeBlockEntity;

/** Keeps the Forge default-method call outside the class merged by Mixin. */
public interface ForgeBlockEntityRenderBounds extends IForgeBlockEntity {
    default AABB ldlib2$getForgeRenderBoundingBox() {
        // Calling interface.super inside a BlockEntity mixin makes Mixin rebind
        // the owner to BlockEntity while retaining an InterfaceMethodref. This
        // ordinary interface preserves the valid invokespecial and Forge's
        // chest, beacon, collision-shape and missing-world fallback behavior.
        return IForgeBlockEntity.super.getRenderBoundingBox();
    }
}
