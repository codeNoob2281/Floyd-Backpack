package com.floyd.backpack.repository;

/**
 * 一次保存的结果。
 * <p>
 * {@code saved = false} 表示乐观锁冲突：库中版本已不是加载时的版本，本次写入被整事务回滚，
 * 调用方不应重试覆盖，而应从库中重新读取。
 *
 * @param saved   是否写入成功
 * @param version 写入成功后的新版本号；失败时为 -1
 * @author floyd
 */
public record SaveOutcome(boolean saved, long version) {

    public static SaveOutcome saved(long version) {
        return new SaveOutcome(true, version);
    }

    public static SaveOutcome stale() {
        return new SaveOutcome(false, -1L);
    }

    /**
     * 是否为乐观锁冲突。
     *
     * @return {@code true} 表示版本冲突未写入
     */
    public boolean isStale() {
        return !saved;
    }
}
