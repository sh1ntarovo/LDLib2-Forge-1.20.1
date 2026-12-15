package com.lowdragmc.lowdraglib2.networking.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.Tag;

/** Carries the registry view alongside Forge's standard packet buffer. */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    private final RegistryAccess registryAccess;
    public RegistryFriendlyByteBuf(ByteBuf buffer, RegistryAccess registryAccess) {
        super(buffer);
        this.registryAccess = registryAccess;
    }
    public RegistryAccess registryAccess() { return registryAccess; }

    /** 1.20.1's wire NBT only accepts compounds; wrap arbitrary tag types losslessly. */
    public RegistryFriendlyByteBuf writeNbt(Tag tag) {
        ByteBufCodecs.TRUSTED_TAG.encode(this, tag);
        return this;
    }
    public Tag readAnyNbt(NbtAccounter accounter) {
        CompoundTag wrapper = super.readNbt(accounter);
        return wrapper == null || wrapper.getByte("kind") == -1 ? null : wrapper.getByte("kind") == 0 ? net.minecraft.nbt.EndTag.INSTANCE : wrapper.get("value");
    }
}
