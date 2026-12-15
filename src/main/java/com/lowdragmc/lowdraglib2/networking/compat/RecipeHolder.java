package com.lowdragmc.lowdraglib2.networking.compat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.network.FriendlyByteBuf;

public record RecipeHolder<T extends Recipe<?>>(ResourceLocation id, T value) {
    public static final StreamCodec<FriendlyByteBuf, RecipeHolder<?>> STREAM_CODEC = StreamCodec.of((b,v)->{
        b.writeResourceLocation(v.id()); MinecraftCodecs.RECIPE_STREAM.encode(b,v.value());
    }, b->new RecipeHolder<>(b.readResourceLocation(),MinecraftCodecs.RECIPE_STREAM.decode(b)));
}
