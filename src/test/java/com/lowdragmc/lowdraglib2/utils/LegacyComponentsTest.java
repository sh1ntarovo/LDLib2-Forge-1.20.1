package com.lowdragmc.lowdraglib2.utils;

import com.google.gson.JsonParser;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LegacyComponentsTest {
    @Test
    void convertsNamesLoreEnchantmentsAndTooltipFlagsToNativeItemTags() {
        var json = JsonParser.parseString("""
                {"minecraft:custom_name":{"text":"Emitter"}, "minecraft:lore":[{"text":"Line"}],
                 "minecraft:enchantments":{"levels":{"minecraft:unbreaking":3},"show_in_tooltip":false},
                 "minecraft:unbreakable":{"show_in_tooltip":false}, "minecraft:damage":7,
                 "minecraft:custom_data":{"effect":"photon:flame"}}
                """).getAsJsonObject();
        var tag = LegacyComponents.toTag(json);
        assertEquals("{\"text\":\"Emitter\"}", tag.getCompound("display").getString("Name"));
        assertEquals("{\"text\":\"Line\"}", tag.getCompound("display").getList("Lore", Tag.TAG_STRING).getString(0));
        var enchantment = tag.getList("Enchantments", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals("minecraft:unbreaking", enchantment.getString("id"));
        assertEquals(3, enchantment.getShort("lvl"));
        assertEquals(5, tag.getInt("HideFlags"));
        assertTrue(tag.getBoolean("Unbreakable"));
        assertEquals(7, tag.getInt("Damage"));
        assertEquals("photon:flame", tag.getString("effect"));
    }

    @Test
    void unsupportedComponentsProduceAnExplicitErrorInsteadOfLosingData() {
        var value = JsonParser.parseString("{\"example:custom_component\":42}").getAsJsonObject();
        var error = assertThrows(IllegalArgumentException.class, () -> LegacyComponents.toTag(value));
        assertTrue(error.getMessage().contains("example:custom_component"));
    }
}
