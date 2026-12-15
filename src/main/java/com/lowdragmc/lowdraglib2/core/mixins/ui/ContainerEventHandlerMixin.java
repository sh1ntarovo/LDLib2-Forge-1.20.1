package com.lowdragmc.lowdraglib2.core.mixins.ui;

import com.lowdragmc.lowdraglib2.gui.holder.IModularUIHolder;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ContainerEventHandler.class)
public interface ContainerEventHandlerMixin extends GuiEventListener{

    @Shadow
    List<? extends GuiEventListener> children();

    /** @author LDLib2 backport @reason Route UI drag events before vanilla focused-child dispatch. */
    @org.spongepowered.asm.mixin.Overwrite
    default boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        for (var child : children()) {
            if (child instanceof IModularUIHolder holder) {
                var mui = holder.getModularUI();
                if (mui != null && mui.getWidget().mouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
            }
        }
        var self = (ContainerEventHandler) this;
        return self.getFocused() != null && self.isDragging() && button == 0 && self.getFocused().mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    default void mouseMoved(double mouseX, double mouseY) {
        for (var child : children()) {
            if (child instanceof IModularUIHolder holder) {
                var mui = holder.getModularUI();
                if (mui == null) continue;
                mui.getWidget().mouseMoved(mouseX, mouseY);
            }
        }
    }
}
