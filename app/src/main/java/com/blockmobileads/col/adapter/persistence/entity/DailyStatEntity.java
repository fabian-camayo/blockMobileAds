package com.blockmobileads.col.adapter.persistence.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;

@Entity(tableName = "daily_stats", primaryKeys = {"day", "platform", "kind"})
public class DailyStatEntity {
    @NonNull
    public String day = "";

    @NonNull
    public String platform = "";

    @NonNull
    public String kind = "";

    public long count;
}
