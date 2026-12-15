package com.lowdragmc.lowdraglib2.networking.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

public final class ComponentSerialization {
    private ComponentSerialization() { }
    public static final Codec<Component> CODEC = Codec.PASSTHROUGH.comapFlatMap(dynamic -> {
        try {
            Component result = Component.Serializer.fromJson(dynamic.convert(JsonOps.INSTANCE).getValue());
            return result == null ? DataResult.error(()->"Invalid component") : DataResult.success(result);
        } catch (RuntimeException ex) { return DataResult.error(ex::getMessage); }
    }, value->new com.mojang.serialization.Dynamic<>(JsonOps.INSTANCE,Component.Serializer.toJsonTree(value)));
    public static final StreamCodec<FriendlyByteBuf, Component> STREAM_CODEC = StreamCodec.of(FriendlyByteBuf::writeComponent,FriendlyByteBuf::readComponent);
}
