package com.lowdragmc.lowdraglib2.utils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Reads imported 1.21 stack records into the native 1.20.1 save format without dropping components. */
public final class LegacyStackTags {
    private LegacyStackTags() { }

    public static CompoundTag item(CompoundTag source) {
        CompoundTag result = source.copy();
        if (source.isEmpty()) return result;
        requireId(source, "id");
        boolean modern = source.contains("count") || source.contains("components") || !source.contains("Count");
        if (!modern) return result;
        int count = source.contains("count") ? positiveNumber(source, "count")
                : source.contains("Count", Tag.TAG_ANY_NUMERIC) ? source.getInt("Count") : 1;
        if (count < 1 || count > 127) throw new IllegalArgumentException("Item count cannot be represented in 1.20.1: " + count);
        result.putByte("Count", (byte) count);
        mergeComponents(source, result, "tag");
        result.remove("count");
        result.remove("components");
        return result;
    }

    public static CompoundTag fluid(CompoundTag source) {
        CompoundTag result = source.copy();
        if (source.isEmpty()) return result;
        if (!source.contains("id") && !source.contains("amount") && !source.contains("components")) {
            requireId(source, "FluidName");
            return result;
        }
        requireId(source, "id");
        result.putString("FluidName", source.getString("id"));
        result.putInt("Amount", positiveNumber(source, "amount"));
        mergeComponents(source, result, "Tag");
        result.remove("id");
        result.remove("amount");
        result.remove("components");
        return result;
    }

    private static void mergeComponents(CompoundTag source, CompoundTag result, String nativeKey) {
        if (!source.contains("components")) return;
        if (!source.contains("components", Tag.TAG_COMPOUND)) throw new IllegalArgumentException("components must be a compound");
        CompoundTag values = source.getCompound(nativeKey).copy();
        values.merge(LegacyComponents.toTag(source.getCompound("components")));
        if (!values.isEmpty()) result.put(nativeKey, values);
    }

    private static int positiveNumber(CompoundTag source, String key) {
        if (!(source.get(key) instanceof net.minecraft.nbt.NumericTag number))
            throw new IllegalArgumentException("Expected a positive integer " + key);
        double value = number.getAsDouble();
        if (!Double.isFinite(value) || value < 1 || value > Integer.MAX_VALUE || value != Math.rint(value))
            throw new IllegalArgumentException("Expected a positive integer " + key);
        return number.getAsInt();
    }

    private static void requireId(CompoundTag source, String key) {
        if (!source.contains(key, Tag.TAG_STRING) || ResourceLocation.tryParse(source.getString(key)) == null)
            throw new IllegalArgumentException("Invalid or missing stack " + key);
    }
}
