package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.model.ValidationError;
import com.blockmobileads.col.domain.model.ValidationException;
import com.blockmobileads.col.domain.port.CustomRuleRepository;
import com.blockmobileads.col.domain.port.TimeSource;
import com.blockmobileads.col.domain.rules.DomainNames;

import java.util.Collections;

/** Guarda un dominio en la lista negra o blanca; si ya estaba en la otra, lo mueve. */
public final class SaveCustomRuleUseCase {
    public static final String FIELD_DOMAIN = "domain";

    private final CustomRuleRepository rules;
    private final TimeSource time;

    public SaveCustomRuleUseCase(CustomRuleRepository rules, TimeSource time) {
        this.rules = rules;
        this.time = time;
    }

    public CustomRule save(String rawDomain, RuleType type) {
        String domain = DomainNames.normalize(rawDomain);
        if (!DomainNames.isValid(domain)) {
            throw new ValidationException(Collections.singletonList(
                    new ValidationError(FIELD_DOMAIN, ValidationError.DOMAIN_INVALID)));
        }
        CustomRule rule = new CustomRule(domain, type, time.nowIso());
        rules.save(rule);
        return rule;
    }
}
