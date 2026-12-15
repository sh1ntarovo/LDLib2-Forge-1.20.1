package com.lowdragmc.lowdraglib2.networking.compat;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import java.util.Optional;

public final class RegistryLookupCompat {
    private RegistryLookupCompat() { }
    public static HolderLookup.Provider extractLookupProvider(RegistryOps<?> ops) {
        return new HolderLookup.Provider() {
            @SuppressWarnings("unchecked")
            public <T> Optional<HolderLookup.RegistryLookup<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                return ops.owner(key).filter(owner->owner instanceof HolderLookup.RegistryLookup<?>)
                    .map(owner->(HolderLookup.RegistryLookup<T>)owner);
            }
        };
    }
}
