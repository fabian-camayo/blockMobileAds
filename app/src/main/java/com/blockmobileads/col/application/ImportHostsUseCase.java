package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.ImportResult;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.port.CustomRuleRepository;
import com.blockmobileads.col.domain.port.TimeSource;
import com.blockmobileads.col.domain.rules.HostsParser;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Importa un archivo hosts a una lista. Se descarta una línea con contenido que no da ningún dominio
 * y un dominio que ya estaba en esa misma lista o se repite en el archivo.
 */
public final class ImportHostsUseCase {
    private final CustomRuleRepository rules;
    private final TimeSource time;

    public ImportHostsUseCase(CustomRuleRepository rules, TimeSource time) {
        this.rules = rules;
        this.time = time;
    }

    public ImportResult importLines(List<String> lines, RuleType type) {
        Set<String> known = new HashSet<>();
        for (CustomRule r : rules.loadByType(type)) known.add(r.domain);

        String now = time.nowIso();
        int added = 0;
        int skipped = 0;
        for (String line : lines) {
            if (!HostsParser.isContent(line)) continue;
            List<String> domains = HostsParser.parseLine(line);
            if (domains.isEmpty()) {
                skipped++;
                continue;
            }
            for (String domain : domains) {
                if (known.add(domain)) {
                    rules.save(new CustomRule(domain, type, now));
                    added++;
                } else {
                    skipped++;
                }
            }
        }
        return new ImportResult(added, skipped);
    }
}
