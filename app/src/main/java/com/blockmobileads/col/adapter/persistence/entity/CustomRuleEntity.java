package com.blockmobileads.col.adapter.persistence.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "custom_rules")
public class CustomRuleEntity {
    @PrimaryKey
    @NonNull
    public String domain = "";

    @NonNull
    public String type = "";

    @ColumnInfo(name = "created_at")
    @NonNull
    public String createdAt = "";
}
