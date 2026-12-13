package com.floyd.backpack.repository.entity;

import com.floyd.core.database.orm.annotation.Id;
import com.floyd.core.database.orm.annotation.IdStrategy;
import com.floyd.core.database.orm.annotation.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 背包物品行：一个槽位一行，{@code overflow} 区分正常槽位与降级溢出槽位。
 * <p>
 * 主键是数据库自增值，不参与业务：每次保存整体删除重插，代理主键只用于定位行。
 *
 * @author floyd
 */
@Getter
@Setter
@NoArgsConstructor
@Table("floyd_backpack_item")
public class BackpackItemEntity {

    /**
     * 自增主键，由数据库分配，业务不读取。
     */
    @Id(strategy = IdStrategy.AUTO)
    private Long id;

    /**
     * 所属玩家 UUID。
     */
    private String playerUuid;

    /**
     * 全局槽位序号（0..515）。
     */
    private Integer slotIndex;

    /**
     * 是否为降级溢出物品。
     */
    private Boolean overflow;

    /**
     * 物品序列化数据（base64），与旧 JSON 文件完全一致。
     */
    private String itemData;
}
