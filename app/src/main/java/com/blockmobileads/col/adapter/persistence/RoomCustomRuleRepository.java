package com.blockmobileads.col.adapter.persistence;

import com.blockmobileads.col.adapter.persistence.dao.CustomRuleDao;
import com.blockmobileads.col.adapter.persistence.entity.CustomRuleEntity;
import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.port.CustomRuleRepository;

import java.util.ArrayList;
import java.util.List;

public final class RoomCustomRuleRepository implements CustomRuleRepository {
    private final CustomRuleDao dao;

    public RoomCustomRuleRepository(CustomRuleDao dao) {
        this.dao = dao;
    }

    @Override
    public List<CustomRule> loadAll() {
        return toDomain(dao.loadAll());
    }

    @Override
    public List<CustomRule> loadByType(RuleType type) {
        return toDomain(dao.loadByType(type.value()));
    }

    @Override
    public void save(CustomRule rule) {
        CustomRuleEntity e = new CustomRuleEntity();
        e.domain = rule.domain;
        e.type = rule.type.value();
        e.createdAt = rule.createdAt;
        dao.upsert(e);
    }

    @Override
    public void delete(String domain) {
        dao.delete(domain);
    }

    private static List<CustomRule> toDomain(List<CustomRuleEntity> rows) {
        List<CustomRule> out = new ArrayList<>(rows.size());
        for (CustomRuleEntity e : rows) out.add(new CustomRule(e.domain, RuleType.fromValue(e.type), e.createdAt));
        return out;
    }
}
