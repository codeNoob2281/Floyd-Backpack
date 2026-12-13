package com.floyd.backpack.repository;

/**
 * 乐观锁冲突：库中版本已不是加载时的版本，通常是另一台服务器先写入了该玩家数据。
 * <p>
 * 在事务内抛出以触发整事务回滚，由 {@link BackpackRepository#save} 捕获并转成
 * {@link SaveOutcome#stale()}。
 *
 * @author floyd
 */
public class StaleBackpackException extends RuntimeException {

    private final String playerUuid;

    public StaleBackpackException(String playerUuid) {
        super("Stale backpack snapshot for player [" + playerUuid + "], the row was written by another instance");
        this.playerUuid = playerUuid;
    }

    public String getPlayerUuid() {
        return playerUuid;
    }
}
