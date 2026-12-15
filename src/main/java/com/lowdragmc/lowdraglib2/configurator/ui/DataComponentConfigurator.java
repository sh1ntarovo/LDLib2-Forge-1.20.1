package com.lowdragmc.lowdraglib2.configurator.ui;

import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import lombok.Getter;
import net.minecraft.nbt.CompoundTag;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Item and fluid custom-data editor. Minecraft 1.20.1 stores these values in NBT. */
public class DataComponentConfigurator extends ConfiguratorGroup {
    public final Button resetButton = new Button();
    @Getter private CompoundTag prototype;
    private final Supplier<CompoundTag> supplier;
    private final Consumer<CompoundTag> consumer;
    private final boolean forceUpdate;

    public DataComponentConfigurator(CompoundTag prototype, Supplier<CompoundTag> supplier,
                                     Consumer<CompoundTag> consumer, boolean forceUpdate) {
        super("configurator.data_component");
        this.supplier = supplier;
        this.consumer = consumer;
        this.forceUpdate = forceUpdate;
        resetButton.setText("configurator.reset_prototype").setOnClick(event -> {
            resetPrototype();
            event.stopPropagation();
        });
        inlineContainer.addChild(resetButton);
        setPrototype(prototype);
    }

    public void resetPrototype() {
        consumer.accept(prototype.copy());
        notifyChanges();
    }

    public DataComponentConfigurator setPrototype(CompoundTag prototype) {
        this.prototype = prototype == null ? new CompoundTag() : prototype.copy();
        removeAllConfigurators();
        var editor = new TagConfigurator("NBT", () -> {
            var tag = supplier.get();
            return tag == null ? new CompoundTag() : tag.copy();
        }, tag -> {
            if (tag instanceof CompoundTag compound) consumer.accept(compound.copy());
        }, this.prototype.copy(), forceUpdate);
        editor.tagField.setTagValidator(tag -> tag instanceof CompoundTag);
        addConfigurator(editor);
        return this;
    }
}
