package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Blocklist;
import com.blockmobileads.col.domain.model.BlocklistEntry;
import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.fakes.InMemoryCustomRuleRepository;
import com.blockmobileads.col.fakes.InMemoryPreferencesStore;
import com.blockmobileads.col.fakes.MapListSource;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public final class BuildBlocklistUseCaseTest {

    private final ShieldSettingsUseCase settings = new ShieldSettingsUseCase(new InMemoryPreferencesStore());
    private final InMemoryCustomRuleRepository rules = new InMemoryCustomRuleRepository();
    private final MapListSource lists = new MapListSource()
            .with("youtube", "# kind: ad", "0.0.0.0 doubleclick.net", "# kind: tracker", "app-measurement.com")
            .with("tiktok", "ads.tiktok.com")
            .with("general", "# kind: tracker", "0.0.0.0 app-measurement.com", "scorecardresearch.com");
    private final BuildBlocklistUseCase build = new BuildBlocklistUseCase(settings, lists, rules);

    @Test
    public void kindDirectiveSetsTypeOfFollowingLines() {
        Blocklist list = build.build();
        assertEquals(BlockKind.DNS_AD, list.blocked.match("doubleclick.net").kind);
        assertEquals(BlockKind.DNS_TRACKER, list.blocked.match("app-measurement.com").kind);
        assertEquals(BlockKind.DNS_AD, list.blocked.match("ads.tiktok.com").kind);
    }

    @Test
    public void platformListWinsAttributionOverGeneral() {
        assertEquals(Platform.YOUTUBE, build.build().blocked.match("app-measurement.com").platform);
    }

    @Test
    public void disabledPlatformDropsItsListButGeneralStays() {
        settings.setPlatformEnabled(Platform.YOUTUBE, false);
        Blocklist list = build.build();
        assertNull(list.blocked.match("doubleclick.net"));
        BlocklistEntry e = list.blocked.match("app-measurement.com");
        assertNotNull(e);
        assertEquals(Platform.OTHER, e.platform);
    }

    @Test
    public void userRulesEnterAsOtherAndAllowListIsSeparate() {
        rules.save(new CustomRule("mytracker.org", RuleType.BLOCK, "t"));
        rules.save(new CustomRule("doubleclick.net", RuleType.ALLOW, "t"));
        Blocklist list = build.build();
        assertEquals(Platform.OTHER, list.blocked.match("x.mytracker.org").platform);
        assertNotNull(list.allowed.match("doubleclick.net"));
    }
}
