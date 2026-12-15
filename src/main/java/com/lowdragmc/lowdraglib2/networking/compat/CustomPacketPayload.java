package com.lowdragmc.lowdraglib2.networking.compat;

import net.minecraft.resources.ResourceLocation;

/** Identifies an LDLib message; transport and registration are handled by Forge SimpleChannel. */
public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();
    record Type<T extends CustomPacketPayload>(ResourceLocation id) { }
}
