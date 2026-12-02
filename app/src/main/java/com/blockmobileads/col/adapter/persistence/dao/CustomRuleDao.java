package com.blockmobileads.col.adapter.persistence.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.blockmobileads.col.adapter.persistence.entity.CustomRuleEntity;

import java.util.List;

@Dao
public interface CustomRuleDao {
    @Query("SELECT * FROM custom_rules ORDER BY domain")
    List<CustomRuleEntity> loadAll();

    @Query("SELECT * FROM custom_rules WHERE type = :type ORDER BY domain")
    List<CustomRuleEntity> loadByType(String type);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(CustomRuleEntity rule);

    @Query("DELETE FROM custom_rules WHERE domain = :domain")
    void delete(String domain);
}
