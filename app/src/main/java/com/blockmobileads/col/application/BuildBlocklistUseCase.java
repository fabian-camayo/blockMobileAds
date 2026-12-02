package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Blocklist;
import com.blockmobileads.col.domain.model.BlocklistEntry;
import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.model.ShieldSettings;
import com.blockmobileads.col.domain.port.BuiltInListSource;
import com.blockmobileads.col.domain.port.CustomRuleRepository;
import com.blockmobileads.col.domain.rules.DomainMatcher;
import com.blockmobileads.col.domain.rules.HostsParser;
import com.blockmobileads.col.domain.rules.PlatformCatalog;

import java.util.Locale;

/**
 * Reúne las listas incluidas de las plataformas encendidas, la lista general y las reglas del usuario.
 * Las plataformas entran antes que la general para que un dominio repetido se atribuya a su plataforma.
 */
public final class BuildBlocklistUseCase {
    private static final String KIND_DIRECTIVE = "# kind:";

    private final ShieldSettingsUseCase settings;
    private final BuiltInListSource lists;
    private final CustomRuleRepository rules;

    public BuildBlocklistUseCase(ShieldSettingsUseCase settings, BuiltInListSource lists, CustomRuleRepository rules) {
        this.settings = settings;
        this.lists = lists;
        this.rules = rules;
    }

    public Blocklist build() {
        ShieldSettings s = settings.load();
        DomainMatcher<BlocklistEntry> blocked = new DomainMatcher<>();
        DomainMatcher<Boolean> allowed = new DomainMatcher<>();

        for (Platform p : Platform.targets()) {
            if (s.platforms.contains(p)) addList(blocked, p);
        }
        addList(blocked, Platform.OTHER);

        BlocklistEntry userEntry = new BlocklistEntry(Platform.OTHER, BlockKind.DNS_AD);
        for (CustomRule rule : rules.loadAll()) {
            if (rule.type == RuleType.ALLOW) {
                allowed.put(rule.domain, Boolean.TRUE);
            } else {
                blocked.put(rule.domain, userEntry);
            }
        }
        return new Blocklist(blocked, allowed);
    }

    private void addList(DomainMatcher<BlocklistEntry> target, Platform platform) {
        BlocklistEntry ads = new BlocklistEntry(platform, BlockKind.DNS_AD);
        BlocklistEntry trackers = new BlocklistEntry(platform, BlockKind.DNS_TRACKER);
        BlocklistEntry current = ads;
        for (String line : lists.lines(PlatformCatalog.listName(platform))) {
            String trimmed = line.trim().toLowerCase(Locale.ROOT);
            if (trimmed.startsWith(KIND_DIRECTIVE)) {
                current = trimmed.substring(KIND_DIRECTIVE.length()).trim().equals("tracker") ? trackers : ads;
                continue;
            }
            for (String domain : HostsParser.parseLine(line)) target.putIfAbsent(domain, current);
        }
    }
}
