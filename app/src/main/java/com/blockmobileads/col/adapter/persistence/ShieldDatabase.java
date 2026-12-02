package com.blockmobileads.col.adapter.persistence;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.blockmobileads.col.adapter.persistence.dao.CustomRuleDao;
import com.blockmobileads.col.adapter.persistence.dao.DailyStatDao;
import com.blockmobileads.col.adapter.persistence.entity.CustomRuleEntity;
import com.blockmobileads.col.adapter.persistence.entity.DailyStatEntity;

@Database(entities = {CustomRuleEntity.class, DailyStatEntity.class}, version = 1, exportSchema = true)
public abstract class ShieldDatabase extends RoomDatabase {
    public abstract CustomRuleDao customRuleDao();

    public abstract DailyStatDao dailyStatDao();
}
