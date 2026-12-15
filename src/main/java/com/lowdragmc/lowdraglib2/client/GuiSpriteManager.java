package com.lowdragmc.lowdraglib2.client;

import com.google.gson.JsonParser;
import com.lowdragmc.lowdraglib2.LDLib2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.TextureAtlasHolder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** A dedicated GUI atlas restores sprite search and stretch/tile/nine-slice rendering. */
public final class GuiSpriteManager extends TextureAtlasHolder {
    private static GuiSpriteManager instance;
    private final Map<ResourceLocation, GuiSpriteScaling> scaling = new HashMap<>();
    private GuiSpriteManager() {
        super(Minecraft.getInstance().getTextureManager(), LDLib2.id("textures/atlas/gui.png"), LDLib2.id("gui"));
    }
    public static GuiSpriteManager getInstance() {
        if (instance == null) instance = new GuiSpriteManager();
        return instance;
    }
    @Override public TextureAtlasSprite getSprite(ResourceLocation id) { return super.getSprite(id); }
    public void clearScaling(ResourceManager resources) { scaling.clear(); }
    public Set<ResourceLocation> spriteIds() {
        var ids = new LinkedHashSet<ResourceLocation>();
        for (var path : Minecraft.getInstance().getResourceManager().listResources("textures/gui/sprites", id -> id.getPath().endsWith(".png")).keySet()) {
            ids.add(new ResourceLocation(path.getNamespace(), path.getPath().substring("textures/gui/sprites/".length(), path.getPath().length() - 4)));
        }
        for (var name : new String[]{"toast/recipe_book", "toast/advancement", "toast/system", "widget/button", "widget/button_disabled", "widget/button_highlighted"}) {
            ids.add(new ResourceLocation(name));
        }
        return ids;
    }
    public GuiSpriteScaling getSpriteScaling(TextureAtlasSprite sprite) {
        return scaling.computeIfAbsent(sprite.contents().name(), this::readScaling);
    }
    private GuiSpriteScaling readScaling(ResourceLocation id) {
        var path = new ResourceLocation(id.getNamespace(), "textures/gui/sprites/" + id.getPath() + ".png.mcmeta");
        var resource = Minecraft.getInstance().getResourceManager().getResource(path);
        if (resource.isPresent()) {
            try (var reader = resource.get().openAsReader()) {
                var json = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("gui");
                if (json != null && json.has("scaling")) {
                    var value = json.getAsJsonObject("scaling");
                    var type = value.has("type") ? value.get("type").getAsString() : "stretch";
                    if (type.equals("tile")) return new GuiSpriteScaling.Tile(Math.max(1, value.get("width").getAsInt()), Math.max(1, value.get("height").getAsInt()));
                    if (type.equals("nine_slice")) {
                        int width = value.get("width").getAsInt(), height = value.get("height").getAsInt();
                        var border = value.get("border");
                        GuiSpriteScaling.Border b;
                        if (border.isJsonPrimitive()) {
                            int edge = border.getAsInt();
                            b = new GuiSpriteScaling.Border(edge, edge, edge, edge);
                        } else {
                            var edges = border.getAsJsonObject();
                            b = new GuiSpriteScaling.Border(edges.get("left").getAsInt(), edges.get("right").getAsInt(), edges.get("top").getAsInt(), edges.get("bottom").getAsInt());
                        }
                        if (width > b.left() + b.right() && height > b.top() + b.bottom()) return new GuiSpriteScaling.NineSlice(width, height, b);
                    }
                }
            } catch (Exception error) { LDLib2.LOGGER.warn("Invalid GUI sprite metadata {}", path, error); }
        }
        if (id.getNamespace().equals("minecraft") && id.getPath().startsWith("widget/button")) {
            return new GuiSpriteScaling.NineSlice(200, 20, new GuiSpriteScaling.Border(2, 2, 2, 2));
        }
        return new GuiSpriteScaling.Stretch();
    }
}
