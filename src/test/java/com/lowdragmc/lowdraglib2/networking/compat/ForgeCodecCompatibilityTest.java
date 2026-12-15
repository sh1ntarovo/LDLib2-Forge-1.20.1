package com.lowdragmc.lowdraglib2.networking.compat;

import com.mojang.serialization.Codec;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class ForgeCodecCompatibilityTest {
    @Test
    void arbitraryTagsRetainTheirTypeAndNullDistinction() {
        var list = new ListTag();
        list.add(FloatTag.valueOf(2.5f));
        var compound = new CompoundTag();
        compound.putString("name", "Photon 中文");
        compound.put("values", list);
        Tag[] values = {null, EndTag.INSTANCE, ByteTag.valueOf((byte) 3), IntTag.valueOf(-50),
                StringTag.valueOf("text"), list, compound, new LongArrayTag(new long[]{1, Long.MAX_VALUE})};
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            for (Tag value : values) buffer.writeNbt(value);
            for (Tag value : values) assertEquals(value, buffer.readAnyNbt(NbtAccounter.UNLIMITED));
            assertEquals(0, buffer.readableBytes());
        } finally { buffer.release(); }
    }

    @Test
    void nativeCompoundPacketsKeepTheForgeNbtWireFormat() {
        var compound = new CompoundTag();
        compound.putInt("id", 42);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buffer.writeNbt(compound);
            assertEquals(compound, buffer.readNbt());
            assertEquals(0, buffer.readableBytes());
        } finally { buffer.release(); }
    }

    @Test
    void registryAwareCodecsRetainNestedCollections() {
        var codec = ByteBufCodecs.fromCodecWithRegistries(Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()));
        var value = Map.of("left", List.of(-1, 0, Integer.MAX_VALUE), "right", List.<Integer>of());
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            codec.encode(buffer, value);
            assertEquals(value, codec.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally { buffer.release(); }
    }
}
