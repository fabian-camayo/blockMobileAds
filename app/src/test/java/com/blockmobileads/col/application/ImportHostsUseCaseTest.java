package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.ImportResult;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.fakes.FixedTimeSource;
import com.blockmobileads.col.fakes.InMemoryCustomRuleRepository;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public final class ImportHostsUseCaseTest {

    private final InMemoryCustomRuleRepository repo = new InMemoryCustomRuleRepository();
    private final ImportHostsUseCase importer = new ImportHostsUseCase(repo, new FixedTimeSource());

    @Test
    public void specExample() {
        List<String> lines = Arrays.asList("0.0.0.0 a.com", "# comentario", "b.com", "localhost", "no válido");
        ImportResult r = importer.importLines(lines, RuleType.BLOCK);
        assertEquals(2, r.added);
        assertEquals(2, r.skipped);
        assertEquals(2, repo.loadByType(RuleType.BLOCK).size());
    }

    @Test
    public void duplicatesInFileOrSameListAreSkipped() {
        repo.save(new CustomRule("a.com", RuleType.BLOCK, "t"));
        ImportResult r = importer.importLines(Arrays.asList("a.com", "b.com", "B.com"), RuleType.BLOCK);
        assertEquals(1, r.added);
        assertEquals(2, r.skipped);
    }

    @Test
    public void domainFromTheOtherListIsMoved() {
        repo.save(new CustomRule("a.com", RuleType.ALLOW, "t"));
        ImportResult r = importer.importLines(Arrays.asList("a.com"), RuleType.BLOCK);
        assertEquals(1, r.added);
        assertEquals(RuleType.BLOCK, repo.loadAll().get(0).type);
    }
}
