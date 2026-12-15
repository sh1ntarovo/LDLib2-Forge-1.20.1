package com.lowdragmc.lowdraglib2.syncdata.accessor.readonly;

import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.core.mixins.accessor.DelegatingOpsAccessor;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import com.lowdragmc.lowdraglib2.networking.compat.RegistryFriendlyByteBuf;
import net.minecraft.resources.RegistryOps;
import com.lowdragmc.lowdraglib2.networking.compat.RegistryLookupCompat;
import com.lowdragmc.lowdraglib2.utils.INBTSerializable;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("unchecked")
public class INBTSerializableReadOnlyAccessor implements IReadOnlyAccessor<net.minecraftforge.common.util.INBTSerializable<?>> {

    @Override
    public boolean test(Class<?> type) {
        return net.minecraftforge.common.util.INBTSerializable.class.isAssignableFrom(type);
    }

    @Override
    public <T> T readReadOnlyValue(DynamicOps<T> op, @NotNull net.minecraftforge.common.util.INBTSerializable<?> value) {
        HolderLookup.Provider registry = Platform.getFrozenRegistry();
        if (op instanceof RegistryOps<T> registryOps) {
            registry = RegistryLookupCompat.extractLookupProvider(registryOps);
        }
        var tag = value instanceof INBTSerializable<?> aware ? aware.serializeNBT(registry) : value.serializeNBT();
        return (op == NbtOps.INSTANCE || op instanceof DelegatingOpsAccessor<?> accessor && accessor.getDelegate() == NbtOps.INSTANCE) ? (T) tag : NbtOps.INSTANCE.convertTo(op, tag);
    }

    @Override
    public <T> void writeReadOnlyValue(DynamicOps<T> op, net.minecraftforge.common.util.INBTSerializable<?> value, T payload) {
        HolderLookup.Provider registry = Platform.getFrozenRegistry();
        if (op instanceof RegistryOps<T> registryOps) {
            registry = RegistryLookupCompat.extractLookupProvider(registryOps);
        }
        Tag tag = (op == NbtOps.INSTANCE || op instanceof DelegatingOpsAccessor<?> accessor && accessor.getDelegate() == NbtOps.INSTANCE) ?
                (Tag) payload : op.convertTo(NbtOps.INSTANCE, payload);
        if (value instanceof INBTSerializable aware) aware.deserializeNBT(registry, tag);
        else ((net.minecraftforge.common.util.INBTSerializable)value).deserializeNBT(tag);
    }

    @Override
    public void readReadOnlyValueToStream(RegistryFriendlyByteBuf buffer, @NotNull net.minecraftforge.common.util.INBTSerializable<?> value) {
        buffer.writeNbt(value instanceof INBTSerializable<?> aware ? aware.serializeNBT(buffer.registryAccess()) : value.serializeNBT());
    }

    @Override
    public void writeReadOnlyValueFromStream(RegistryFriendlyByteBuf buffer, @NotNull net.minecraftforge.common.util.INBTSerializable<?> value) {
        var nbt = buffer.readAnyNbt(NbtAccounter.UNLIMITED);
        if (nbt != null) {
            if (value instanceof INBTSerializable aware) aware.deserializeNBT(buffer.registryAccess(), nbt);
            else ((net.minecraftforge.common.util.INBTSerializable)value).deserializeNBT(nbt);
        }
    }

}
