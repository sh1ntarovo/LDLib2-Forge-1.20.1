package com.lowdragmc.lowdraglib2.utils.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import org.jetbrains.annotations.Nullable;

public record BlockPosFace(BlockPos pos, Direction facing) {

    @Override
    public boolean equals(@Nullable Object other) {
        if (other instanceof BlockPosFace face) {
            return pos.equals(face.pos()) && face.facing() == facing;
        }
        return false;
    }

}
