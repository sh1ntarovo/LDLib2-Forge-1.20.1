package com.lowdragmc.lowdraglib2.client;

/** GUI sprite metadata used by modern resource packs, backported to Forge 1.20.1. */
public sealed interface GuiSpriteScaling permits GuiSpriteScaling.Stretch, GuiSpriteScaling.Tile, GuiSpriteScaling.NineSlice {
    record Stretch() implements GuiSpriteScaling {}
    record Tile(int width, int height) implements GuiSpriteScaling {}
    record Border(int left, int right, int top, int bottom) {}
    record NineSlice(int width, int height, Border border) implements GuiSpriteScaling {}
}
