package com.lowdragmc.lowdraglib2.networking.compat;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.Objects;

public final class ByteBufCodecs {
    private ByteBufCodecs() { }
    private static FriendlyByteBuf friendly(ByteBuf buf) { return buf instanceof FriendlyByteBuf f ? f : new FriendlyByteBuf(buf); }
    public static final StreamCodec<ByteBuf, Integer> VAR_INT = StreamCodec.of((b,v)->friendly(b).writeVarInt(v), b->friendly(b).readVarInt());
    public static final StreamCodec<ByteBuf, Long> VAR_LONG = StreamCodec.of((b,v)->friendly(b).writeVarLong(v), b->friendly(b).readVarLong());
    public static final StreamCodec<ByteBuf, Float> FLOAT = StreamCodec.of(ByteBuf::writeFloat, ByteBuf::readFloat);
    public static final StreamCodec<ByteBuf, Double> DOUBLE = StreamCodec.of(ByteBuf::writeDouble, ByteBuf::readDouble);
    public static final StreamCodec<ByteBuf, Boolean> BOOL = StreamCodec.of(ByteBuf::writeBoolean, ByteBuf::readBoolean);
    public static final StreamCodec<ByteBuf, Byte> BYTE = StreamCodec.of((b,v)->b.writeByte(v), ByteBuf::readByte);
    public static final StreamCodec<ByteBuf, Short> SHORT = StreamCodec.of((b,v)->b.writeShort(v), ByteBuf::readShort);
    public static final StreamCodec<ByteBuf, String> STRING_UTF8 = StreamCodec.of((b,v)->friendly(b).writeUtf(v), b->friendly(b).readUtf());
    public static final StreamCodec<ByteBuf, Vector3f> VECTOR3F = StreamCodec.of((b,v)-> {b.writeFloat(v.x);b.writeFloat(v.y);b.writeFloat(v.z);}, b->new Vector3f(b.readFloat(),b.readFloat(),b.readFloat()));
    public static final StreamCodec<ByteBuf, Quaternionf> QUATERNIONF = StreamCodec.of((b,v)-> {b.writeFloat(v.x);b.writeFloat(v.y);b.writeFloat(v.z);b.writeFloat(v.w);}, b->new Quaternionf(b.readFloat(),b.readFloat(),b.readFloat(),b.readFloat()));
    public static final StreamCodec<ByteBuf, Tag> TRUSTED_TAG = StreamCodec.of((b,v)-> {
        CompoundTag wrapper = new CompoundTag();
        wrapper.putByte("kind", (byte)(v == null ? -1 : v.getId()));
        if (v != null && v.getId() != 0) wrapper.put("value", v);
        friendly(b).writeNbt(wrapper);
    }, b -> { CompoundTag wrapper=friendly(b).readNbt(); return wrapper == null || wrapper.getByte("kind") == -1 ? null : wrapper.getByte("kind") == 0 ? net.minecraft.nbt.EndTag.INSTANCE : wrapper.get("value"); });
    public static <V> StreamCodec<ByteBuf, V> fromCodec(Codec<V> codec) {
        return StreamCodec.of((b,v)->TRUSTED_TAG.encode(b,codec.encodeStart(NbtOps.INSTANCE,v).getOrThrow(false, m->{throw new IllegalArgumentException(m);})),
            b->codec.parse(NbtOps.INSTANCE,TRUSTED_TAG.decode(b)).getOrThrow(false, m->{throw new IllegalArgumentException(m);}));
    }
    public static <V> StreamCodec<RegistryFriendlyByteBuf, V> fromCodecWithRegistries(Codec<V> codec) {
        return StreamCodec.of((b,v)->TRUSTED_TAG.encode(b,codec.encodeStart(RegistryOps.create(NbtOps.INSTANCE,b.registryAccess()),v).getOrThrow(false,m->{throw new IllegalArgumentException(m);})),
            b->codec.parse(RegistryOps.create(NbtOps.INSTANCE,b.registryAccess()),TRUSTED_TAG.decode(b)).getOrThrow(false,m->{throw new IllegalArgumentException(m);}));
    }
    @SuppressWarnings("unchecked")
    private static <V> Registry<V> getRegistry(RegistryFriendlyByteBuf buf, ResourceKey<? extends Registry<V>> key) {
        return buf.registryAccess().registry(key).orElseGet(()->(Registry<V>)Objects.requireNonNull(BuiltInRegistries.REGISTRY.get(key.location()), "Missing registry " + key));
    }
    public static <V> StreamCodec<RegistryFriendlyByteBuf, V> registry(ResourceKey<? extends Registry<V>> key) {
        return StreamCodec.of((b,v)->b.writeResourceLocation(Objects.requireNonNull(getRegistry(b,key).getKey(v))),
            b->Objects.requireNonNull(getRegistry(b,key).get(b.readResourceLocation())));
    }
}
