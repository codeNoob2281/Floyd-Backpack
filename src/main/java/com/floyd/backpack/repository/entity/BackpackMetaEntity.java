package com.floyd.backpack.repository.entity;

import com.floyd.core.database.orm.annotation.Id;
import com.floyd.core.database.orm.annotation.IdStrategy;
import com.floyd.core.database.orm.annotation.Table;
import com.floyd.core.database.orm.annotation.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 背包元数据行：一名玩家一行，持有等级与乐观锁版本号。
 *
 * @author floyd
 */
@Getter
@Setter
@NoArgsConstructor
@Table("floyd_backpack")
public class BackpackMetaEntity {

    /**
     * 玩家 UUID，自然主键，由调用方赋值。
     */
    @Id(strategy = IdStrategy.INPUT)
    private String playerUuid;

    /**
     * 玩家名，用于日志与运维排查（以库中最后写入为准）。
     */
    private String playerName;

    /**
     * 背包等级。
     */
    private int level;

    /**
     * 乐观锁版本号，首次落库写 1，此后每次成功更新 +1。
     */
    @Version
    private long version;

    /**
     * 最后写入时间，epoch 毫秒。
     */
    private long updatedAt;
}
