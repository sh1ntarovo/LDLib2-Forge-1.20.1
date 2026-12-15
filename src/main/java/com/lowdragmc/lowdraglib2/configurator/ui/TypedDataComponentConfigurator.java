package com.lowdragmc.lowdraglib2.configurator.ui;

import com.lowdragmc.lowdraglib2.gui.ui.elements.TagField;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.Tag;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Edits a named NBT value, the Minecraft 1.20.1 equivalent of a typed data component. */
public class TypedDataComponentConfigurator extends ValueConfigurator<Map.Entry<String, Tag>> {
    public final TextField keyField = new TextField();
    public final TagField tagField = new TagField();
    public TypedDataComponentConfigurator(String name, Supplier<Map.Entry<String, Tag>> supplier,
            Consumer<Map.Entry<String, Tag>> consumer, Map.Entry<String, Tag> defaultValue, boolean forceUpdate) {
        super(name, supplier, consumer, defaultValue, forceUpdate);
        keyField.setText(value.getKey(), false);
        tagField.setValue(value.getValue(), false);
        keyField.setTextResponder(key -> updateValueActively(Map.entry(key, value.getValue().copy())));
        tagField.setTagResponder(tag -> updateValueActively(Map.entry(value.getKey(), tag == null ? EndTag.INSTANCE : tag.copy())));
        keyField.layout(layout -> layout.widthPercent(50));
        tagField.layout(layout -> layout.widthPercent(50));
        inlineContainer.addChildren(keyField, tagField);
    }
    @Override protected void onValueUpdatePassively(Map.Entry<String, Tag> next) {
        super.onValueUpdatePassively(next == null ? defaultValue : next);
        keyField.setText(value.getKey(), false);
        tagField.setValue(value.getValue(), false);
    }
}
