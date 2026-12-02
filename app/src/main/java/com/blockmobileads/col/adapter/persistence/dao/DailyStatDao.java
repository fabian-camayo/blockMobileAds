package com.blockmobileads.col.adapter.persistence.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;

import com.blockmobileads.col.adapter.persistence.entity.DailyStatEntity;

import java.util.List;

@Dao
public abstract class DailyStatDao {
    @Query("UPDATE daily_stats SET count = count + :amount WHERE day = :day AND platform = :platform AND kind = :kind")
    abstract int increment(String day, String platform, String kind, long amount);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract long insert(DailyStatEntity row);

    /** Suma al contador del día o lo crea, en una sola transacción. */
    @Transaction
    public void add(String day, String platform, String kind, long amount) {
        if (increment(day, platform, kind, amount) > 0) return;
        DailyStatEntity row = new DailyStatEntity();
        row.day = day;
        row.platform = platform;
        row.kind = kind;
        row.count = amount;
        insert(row);
    }

    @Query("SELECT * FROM daily_stats")
    public abstract List<DailyStatEntity> loadAll();

    @Query("DELETE FROM daily_stats")
    public abstract void clear();
}
