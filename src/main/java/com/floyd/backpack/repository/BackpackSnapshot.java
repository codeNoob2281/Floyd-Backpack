package com.floyd.backpack.repository;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一次完整的背包持久化快照：元数据 + 正常槽位物品 + 降级溢出物品。
 * <p>
 * 值是物品的 base64 序列化结果（与旧 JSON 文件一致），键是全局槽位序号。
 * 构造时做不可变拷贝，避免调用方后续改动内存态影响待写入的数据。
 *
 * @param playerUuid    玩家 UUID 字符串
 * @param playerName    玩家名
 * @param level         背包等级
 * @param version       当前乐观锁版本号（库中值；首次落库前为 0）
 * @param items         正常槽位：槽位 → base64
 * @param overflowItems 溢出槽位：槽位 → base64
 * @author floyd
 */
public record BackpackSnapshot(String playerUuid,
                               String playerName,
                               int level,
                               long version,
                               Map<Integer, String> items,
                               Map<Integer, String> overflowItems) {

    public BackpackSnapshot {
        items = immutableCopy(items);
        overflowItems = immutableCopy(overflowItems);
    }

    private static Map<Integer, String> immutableCopy(Map<Integer, String> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    /**
     * 物品总行数（正常 + 溢出）。
     *
     * @return 非空物品行数
     */
    public int itemCount() {
        return items.size() + overflowItems.size();
    }
}
