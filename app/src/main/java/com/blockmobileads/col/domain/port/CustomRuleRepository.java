package com.blockmobileads.col.domain.port;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;

import java.util.List;

public interface CustomRuleRepository {
    List<CustomRule> loadAll();

    List<CustomRule> loadByType(RuleType type);

    /** Inserta o reemplaza por dominio: un dominio está en una sola lista. */
    void save(CustomRule rule);

    void delete(String domain);
}
