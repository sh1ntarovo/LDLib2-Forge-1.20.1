package com.lowdragmc.lowdraglib2.utils;

import net.minecraft.nbt.*;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class LegacyStackTagsTest {
    private static CompoundTag fixture(String name) throws Exception {
        try (var stream = LegacyStackTagsTest.class.getResourceAsStream("/forge-migration/" + name + ".snbt")) {
            assertNotNull(stream, name);
            return TagParser.parseTag(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test
    void modernItemMatchesNativeGoldenFixtureIncludingTypedCustomNbt() throws Exception {
        var source = fixture("item-1.21");
        var before = source.copy();
        assertEquals(fixture("item-1.20"), LegacyStackTags.item(source));
        assertEquals(before, source, "import must not mutate the source asset");
    }

    @Test
    void modernFluidMatchesNativeGoldenFixtureIncludingAmountAndArrays() throws Exception {
        assertEquals(fixture("fluid-1.20"), LegacyStackTags.fluid(fixture("fluid-1.21")));
    }

    @Test
    void existingNativeSavesAndEmptyStacksStayUnchanged() throws Exception {
        var item = fixture("item-1.20");
        var fluid = fixture("fluid-1.20");
        assertEquals(item, LegacyStackTags.item(item));
        assertNotSame(item, LegacyStackTags.item(item));
        assertEquals(fluid, LegacyStackTags.fluid(fluid));
        assertEquals(new CompoundTag(), LegacyStackTags.item(new CompoundTag()));
        assertEquals(new CompoundTag(), LegacyStackTags.fluid(new CompoundTag()));
    }

    @Test
    void modernItemDefaultsToOneAndBooleanNbtFlagsArePreserved() throws Exception {
        var source = TagParser.parseTag("{id:'minecraft:stone',components:{'minecraft:unbreakable':{show_in_tooltip:1b}}}");
        var result = LegacyStackTags.item(source);
        assertEquals(1, result.getByte("Count"));
        assertTrue(result.getCompound("tag").getBoolean("Unbreakable"));
        assertEquals(0, result.getCompound("tag").getInt("HideFlags"));
    }

    @Test
    void malformedOrUnrepresentableImportsFailExplicitly() throws Exception {
        for (String snbt : new String[]{"{id:'minecraft:stone',count:128}", "{id:'minecraft:stone',count:1.5d}",
                "{id:'minecraft:stone',count:4294967297L}", "{id:'minecraft:stone',components:{'example:unknown':42}}"}) {
            var tag = TagParser.parseTag(snbt);
            assertThrows(IllegalArgumentException.class, () -> LegacyStackTags.item(tag), snbt);
        }
        var missingAmount = TagParser.parseTag("{id:'minecraft:water'}");
        assertThrows(IllegalArgumentException.class, () -> LegacyStackTags.fluid(missingAmount));
    }
}
