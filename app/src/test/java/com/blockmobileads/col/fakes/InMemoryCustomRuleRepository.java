package com.blockmobileads.col.fakes;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.port.CustomRuleRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Mismo contrato que Room: un dominio está en una sola lista y guardar lo reemplaza. */
public final class InMemoryCustomRuleRepository implements CustomRuleRepository {
    private final Map<String, CustomRule> rules = new TreeMap<>();

    @Override
    public List<CustomRule> loadAll() {
        return new ArrayList<>(rules.values());
    }

    @Override
    public List<CustomRule> loadByType(RuleType type) {
        List<CustomRule> out = new ArrayList<>();
        for (CustomRule r : rules.values()) if (r.type == type) out.add(r);
        return out;
    }

    @Override
    public void save(CustomRule rule) {
        rules.put(rule.domain, rule);
    }

    @Override
    public void delete(String domain) {
        rules.remove(domain);
    }
}
