package com.lowdragmc.lowdraglib2.utils;

import com.lowdragmc.lowdraglib2.Platform;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.Tag;

/** Registry-aware LDLib serialization with native Forge capability serialization bridges. */
public interface INBTSerializable<T extends Tag> extends net.minecraftforge.common.util.INBTSerializable<T> {
    T serializeNBT(HolderLookup.Provider provider);
    void deserializeNBT(HolderLookup.Provider provider, T tag);
    @Override default T serializeNBT() { return serializeNBT(Platform.getFrozenRegistry()); }
    @Override default void deserializeNBT(T tag) { deserializeNBT(Platform.getFrozenRegistry(),tag); }
}
