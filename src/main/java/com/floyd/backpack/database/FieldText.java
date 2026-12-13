package com.floyd.backpack.database;

import com.floyd.core.database.DatabaseType;
import com.floyd.core.database.fields.Field;

/**
 * 大文本列：MySQL 为 {@code TEXT}，SQLite / PostgreSQL 为 {@code TEXT}。
 * <p>
 * 物品的 base64 数据可能较长（潜影盒等），因此用 TEXT 而不是 {@code VARCHAR(255)}。
 *
 * @author floyd
 */
public class FieldText extends Field<String> {

    private String value;

    public FieldText(String name) {
        super(name);
    }

    @Override
    public String getSqlTypeStr() {
        return "TEXT";
    }

    @Override
    public String getSqlTypeStr(DatabaseType type) {
        return "TEXT";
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
