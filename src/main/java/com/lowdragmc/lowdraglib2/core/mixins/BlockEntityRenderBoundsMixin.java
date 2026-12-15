package com.lowdragmc.lowdraglib2.core.mixins;
import com.lowdragmc.lowdraglib2.client.renderer.ForgeBlockEntityRenderBounds;
import com.lowdragmc.lowdraglib2.client.renderer.IBlockRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
/** 1.20.1 asks the block entity, rather than its renderer, for frustum-culling bounds. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityRenderBoundsMixin implements ForgeBlockEntityRenderBounds {
    @Override
    public AABB getRenderBoundingBox() {
        var entity = (BlockEntity)(Object)this;
        if (entity.getBlockState().getBlock() instanceof IBlockRendererProvider provider) {
            var renderer = provider.getRenderer(entity.getBlockState());
            if (renderer != null) return renderer.getRenderBoundingBox(entity);
        }
        return ((ForgeBlockEntityRenderBounds) (Object) this).ldlib2$getForgeRenderBoundingBox();
    }
}
