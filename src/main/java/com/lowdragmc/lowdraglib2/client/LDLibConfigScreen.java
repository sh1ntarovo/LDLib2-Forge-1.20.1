package com.lowdragmc.lowdraglib2.client;

import com.lowdragmc.lowdraglib2.client.font.LDFontManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;
import java.util.ArrayList;
import java.util.List;

/** Forge 1.20.1 replacement for NeoForge's automatic configuration screen. */
public final class LDLibConfigScreen extends Screen {
    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private record Row(String name, ForgeConfigSpec.ConfigValue<?> value, EditBox field) {}
    private Component error = Component.empty();

    public LDLibConfigScreen(Screen parent) {
        super(Component.literal("LowDragLib2"));
        this.parent = parent;
    }

    @Override protected void init() {
        rows.clear();
        var config = LDLibClientConfig.INSTANCE;
        addSetting("fontRenderMode", config.fontRenderMode);
        addSetting("fontAtlasSize", config.fontAtlasSize);
        addSetting("sdfEmSize", config.sdfEmSize);
        addSetting("sdfSharpness", config.sdfSharpness);
        addSetting("sdfWeight", config.sdfWeight);
        addSetting("fontRasterMaxSize", config.fontRasterMaxSize);
        addSetting("fontRasterEvictSeconds", config.fontRasterEvictSeconds);
        addSetting("textLayoutCache", config.textLayoutCache);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
                .bounds(width / 2 - 102, height - 26, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(width / 2 + 2, height - 26, 100, 20).build());
    }

    private void addSetting(String name, ForgeConfigSpec.ConfigValue<?> value) {
        int spacing = Math.min(24, Math.max(16, (height - 72) / 8));
        var field = new EditBox(font, width / 2 + 10, 26 + rows.size() * spacing, 130, 16, Component.literal(name));
        field.setMaxLength(40);
        field.setValue(String.valueOf(value.get()));
        rows.add(new Row(name, value, field));
        addRenderableWidget(field);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void save() {
        var parsed = new ArrayList<Object>();
        try {
            for (var row : rows) {
                Object current = row.value.get();
                String text = row.field.getValue().trim();
                Object value;
                if (current instanceof Integer) value = Integer.valueOf(text);
                else if (current instanceof Double) value = Double.valueOf(text);
                else if (current instanceof Boolean) {
                    if (!text.equalsIgnoreCase("true") && !text.equalsIgnoreCase("false")) throw new IllegalArgumentException(row.name);
                    value = Boolean.valueOf(text);
                } else if (current instanceof Enum<?> e) value = Enum.valueOf((Class)e.getDeclaringClass(), text.toUpperCase(java.util.Locale.ROOT));
                else value = text;
                ForgeConfigSpec.ValueSpec spec = LDLibClientConfig.SPEC.getSpec().get(row.value.getPath());
                if (!spec.test(value)) throw new IllegalArgumentException(row.name);
                parsed.add(value);
            }
            for (int i = 0; i < rows.size(); i++) ((ForgeConfigSpec.ConfigValue)rows.get(i).value).set(parsed.get(i));
            LDLibClientConfig.SPEC.save();
            LDFontManager.INSTANCE.invalidate();
            onClose();
        } catch (RuntimeException invalid) {
            error = Component.literal("Invalid value: " + (invalid.getMessage() == null ? "check the fields" : invalid.getMessage()));
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        for (var row : rows) graphics.drawString(font, row.name, width / 2 - 145, row.field.getY() + 4, 0xFFFFFF);
        graphics.drawCenteredString(font, error, width / 2, height - 40, 0xFF7777);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
