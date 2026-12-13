package com.floyd.backpack.migration;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LegacyBackpackJson} 解析测试。
 *
 * @author floyd
 */
public class LegacyBackpackJsonTest {

    @Test
    public void testParse_ReadsLevelAndSlots() {
        LegacyBackpackJson.LegacyBackpackData data = LegacyBackpackJson.parse(
                "{\"_level\":3,\"0\":\"AAA\",\"53\":\"BBB\"}");

        assertEquals(3, data.level());
        assertEquals(2, data.slots().size());
        assertEquals("AAA", data.slots().get(0));
        assertEquals("BBB", data.slots().get(53));
    }

    @Test
    public void testParse_DefaultsLevelToOneWhenMissing() {
        LegacyBackpackJson.LegacyBackpackData data = LegacyBackpackJson.parse("{\"0\":\"AAA\"}");

        assertEquals(1, data.level());
        assertEquals(1, data.slots().size());
    }

    @Test
    public void testParse_EmptyObject() {
        LegacyBackpackJson.LegacyBackpackData data = LegacyBackpackJson.parse("{}");

        assertEquals(1, data.level());
        assertTrue(data.slots().isEmpty());
    }

    @Test
    public void testParse_RejectsNonNumericSlot() {
        assertThrows(IllegalArgumentException.class, () -> LegacyBackpackJson.parse("{\"abc\":\"AAA\"}"));
    }

    @Test
    public void testParse_RejectsMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> LegacyBackpackJson.parse("not-json"));
    }

    @Test
    public void testParse_RejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> LegacyBackpackJson.parse("  "));
    }

    @Test
    public void testParse_RejectsNonObjectJson() {
        assertThrows(IllegalArgumentException.class, () -> LegacyBackpackJson.parse("[1,2,3]"));
    }
}
