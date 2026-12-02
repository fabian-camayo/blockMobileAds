package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.port.CustomRuleRepository;

public final class DeleteCustomRuleUseCase {
    private final CustomRuleRepository rules;

    public DeleteCustomRuleUseCase(CustomRuleRepository rules) {
        this.rules = rules;
    }

    public void delete(String domain) {
        rules.delete(domain);
    }
}
