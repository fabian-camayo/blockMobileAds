package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.model.ValidationError;
import com.blockmobileads.col.domain.model.ValidationException;
import com.blockmobileads.col.fakes.FixedTimeSource;
import com.blockmobileads.col.fakes.InMemoryCustomRuleRepository;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public final class SaveCustomRuleUseCaseTest {

    private final InMemoryCustomRuleRepository repo = new InMemoryCustomRuleRepository();
    private final SaveCustomRuleUseCase save = new SaveCustomRuleUseCase(repo, new FixedTimeSource());

    @Test
    public void savesNormalizedDomain() {
        CustomRule r = save.save("https://Tracker.Example.com/pixel?id=1", RuleType.BLOCK);
        assertEquals("tracker.example.com", r.domain);
        assertEquals("2026-12-01T15:00:00Z", r.createdAt);
        assertEquals(1, repo.loadByType(RuleType.BLOCK).size());
    }

    @Test
    public void invalidDomainIsAValidationError() {
        for (String bad : new String[]{"", "   ", "localhost", "no válido", "10.0.0.1"}) {
            try {
                save.save(bad, RuleType.BLOCK);
                fail("debería rechazar: " + bad);
            } catch (ValidationException e) {
                assertEquals(SaveCustomRuleUseCase.FIELD_DOMAIN, e.errors().get(0).field);
                assertEquals(ValidationError.DOMAIN_INVALID, e.errors().get(0).code);
            }
        }
        assertTrue(repo.loadAll().isEmpty());
    }

    @Test
    public void savingInTheOtherListMovesTheDomain() {
        save.save("example.com", RuleType.BLOCK);
        save.save("example.com", RuleType.ALLOW);
        assertTrue(repo.loadByType(RuleType.BLOCK).isEmpty());
        assertEquals(1, repo.loadByType(RuleType.ALLOW).size());
    }

    @Test
    public void deleteRemovesTheRule() {
        save.save("example.com", RuleType.BLOCK);
        new DeleteCustomRuleUseCase(repo).delete("example.com");
        assertTrue(repo.loadAll().isEmpty());
    }
}
