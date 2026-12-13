package com.floyd.backpack.service;

import com.floyd.backpack.entity.Backpack;
import com.floyd.backpack.entity.PlaceHolderItem;
import com.floyd.backpack.repository.BackpackSnapshot;
import com.floyd.core.inventory.BukkitItemStackSerializer;
import com.floyd.core.inventory.ItemStackSerializer;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@link Backpack} 与 {@link BackpackSnapshot} 之间的转换。
 * <p>
 * 序列化格式与旧 JSON 文件完全一致（{@link BukkitItemStackSerializer} 的 base64），因此历史数据
 * 迁移时无需任何格式转换。占位符物品只是 UI 展示，永不入库。
 *
 * @author floyd
 */
@Component
public class BackpackStateCodec {

    private final ItemStackSerializer serializer = new BukkitItemStackSerializer();

    /**
     * 从内存态背包构造持久化快照。调用方需持有背包锁。
     *
     * @param backpack 背包实例
     * @return 待写入快照
     */
    public BackpackSnapshot toSnapshot(Backpack backpack) {
        Map<Integer, String> items = new LinkedHashMap<>();
        int usableSlots = backpack.getUsableSlots();
        for (int slot = 0; slot < usableSlots; slot++) {
            ItemStack itemStack = backpack.getStoredItem(slot);
            if (itemStack == null || PlaceHolderItem.isPlaceholder(itemStack)) {
                continue;
            }
            items.put(slot, serializer.serialize(itemStack));
        }
        Map<Integer, String> overflow = new LinkedHashMap<>(backpack.getOverflowItems());
        return new BackpackSnapshot(backpack.getPlayerUuid(), backpack.getPlayerName(),
                backpack.getLevel(), backpack.getVersion(), items, overflow);
    }

    /**
     * 把快照恢复到已构造好的背包实例中。超出当前容量的槽位一律归入溢出，避免丢物品。
     *
     * @param backpack 目标背包（等级/容量已按快照设定）
     * @param snapshot 数据源
     */
    public void fill(Backpack backpack, BackpackSnapshot snapshot) {
        int usableSlots = backpack.getUsableSlots();
        Map<Integer, String> overflow = new LinkedHashMap<>(snapshot.overflowItems());
        snapshot.items().forEach((slot, base64) -> {
            if (slot < usableSlots) {
                ItemStack itemStack = serializer.deserialize(base64);
                if (itemStack != null) {
                    backpack.setStoredItem(slot, itemStack);
                }
            } else {
                // 配置的容量比库中数据小（例如下调 upgrade.levels），保留物品到溢出区
                overflow.putIfAbsent(slot, base64);
            }
        });
        backpack.getOverflowItems().putAll(overflow);
        backpack.setVersion(snapshot.version());
    }
}
