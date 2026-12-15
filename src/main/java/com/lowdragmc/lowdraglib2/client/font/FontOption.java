package com.lowdragmc.lowdraglib2.client.font;

import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** Reads modern font filters while using the settings available in Minecraft 1.20.1. */
public enum FontOption {
    UNIFORM, JAPANESE_VARIANTS;
    public record Filter(Map<FontOption, Boolean> requirements) {
        public boolean apply(Set<FontOption> active) {
            return requirements.entrySet().stream().allMatch(entry -> active.contains(entry.getKey()) == entry.getValue());
        }
        public static Filter parse(JsonObject provider) {
            var requirements = new EnumMap<FontOption, Boolean>(FontOption.class);
            if (provider.has("filter")) {
                var filter = provider.getAsJsonObject("filter");
                if (filter.has("uniform")) requirements.put(UNIFORM, filter.get("uniform").getAsBoolean());
                if (filter.has("jp")) requirements.put(JAPANESE_VARIANTS, filter.get("jp").getAsBoolean());
            }
            return new Filter(Map.copyOf(requirements));
        }
    }
}
