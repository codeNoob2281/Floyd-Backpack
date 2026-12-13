package com.floyd.backpack.database;

import com.floyd.core.database.DatabaseType;
import com.floyd.core.database.fields.Field;

/**
 * 固定长度字符串列（{@code VARCHAR(n)}），三种方言一致。
 * <p>
 * {@code FieldString} 在 MySQL 下固定渲染为 {@code VARCHAR(255)}，做主键或长字符串列时过于浪费，
 * 因此这里提供一个可指定长度的实现。自定义字段必须覆写带方言参数的
 * {@link #getSqlTypeStr(DatabaseType)}，否则在无 Bukkit 单例（单元测试）下会 NPE。
 *
 * @author floyd
 */
public class FieldVarchar extends Field<String> {

    private final int length;
    private String value;

    public FieldVarchar(String name, int length) {
        super(name);
        if (length < 1) {
            throw new IllegalArgumentException("VARCHAR length must be positive, got " + length);
        }
        this.length = length;
    }

    public int getLength() {
        return length;
    }

    @Override
    public String getSqlTypeStr() {
        return "VARCHAR(" + length + ")";
    }

    @Override
    public String getSqlTypeStr(DatabaseType type) {
        return getSqlTypeStr();
    }

    @Override
    public String getUnifyTypeStr() {
        return "STRING";
    }

    @Override
    public String getValue() {
        return value;
    }

    @Override
    public Field<String> setValue(String value) {
        this.value = value;
        return this;
    }
}
