package com.floyd.backpack.migration;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 解析旧版文件存储的背包 JSON：{@code {"_level":3,"0":"<base64>","53":"<base64>"}}。
 * <p>
 * 纯字符串解析，不触碰 Bukkit，便于单元测试。
 *
 * @author floyd
 */
public final class LegacyBackpackJson {

    private static final String LEVEL_KEY = "_level";

    private LegacyBackpackJson() {
    }

    /**
     * 解析旧 JSON 文本。
     *
     * @param json 文件内容
     * @return 解析结果：等级 + 槽位到 base64 的映射
     * @throws IllegalArgumentException 当文本不是合法 JSON 对象时
     */
    public static LegacyBackpackData parse(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Legacy backpack JSON is blank");
        }
        JsonElement root;
        try {
            root = JsonParser.parseString(json);
        } catch (JsonSyntaxException e) {
            throw new IllegalArgumentException("Legacy backpack JSON is malformed", e);
        }
        if (root == null || !root.isJsonObject()) {
            throw new IllegalArgumentException("Legacy backpack JSON is not a JSON object");
        }
        JsonObject object = root.getAsJsonObject();
        int level = 1;
        JsonElement levelElement = object.get(LEVEL_KEY);
        if (levelElement != null && levelElement.isJsonPrimitive()
                && levelElement.getAsJsonPrimitive().isNumber()) {
            level = levelElement.getAsInt();
        }

        Map<Integer, String> slots = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String key = entry.getKey();
            if (LEVEL_KEY.equals(key)) {
                continue;
            }
            int slot = parseSlot(key);
            JsonElement value = entry.getValue();
            if (value == null || !value.isJsonPrimitive()) {
                continue;
            }
            slots.put(slot, value.getAsString());
        }
        return new LegacyBackpackData(level, slots);
    }

    private static int parseSlot(String key) {
        try {
            int slot = Integer.parseInt(key.trim());
            if (slot < 0) {
                throw new IllegalArgumentException("Legacy backpack slot must not be negative: " + key);
            }
            return slot;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Legacy backpack JSON has a non numeric slot key: " + key, e);
        }
    }

    /**
     * 旧 JSON 解析结果。
     *
     * @param level 背包等级（缺失时为 1）
     * @param slots 槽位 → base64
     */
    public record LegacyBackpackData(int level, Map<Integer, String> slots) {
        public LegacyBackpackData {
            slots = slots == null ? Map.of() : Map.copyOf(slots);
        }
    }
}
