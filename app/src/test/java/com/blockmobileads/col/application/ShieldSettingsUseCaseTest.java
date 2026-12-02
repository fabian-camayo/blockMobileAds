package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ShieldSettings;
import com.blockmobileads.col.fakes.InMemoryPreferencesStore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class ShieldSettingsUseCaseTest {

    private final ShieldSettingsUseCase settings = new ShieldSettingsUseCase(new InMemoryPreferencesStore());

    @Test
    public void defaultsArePausedWithAllPlatformsOn() {
        ShieldSettings s = settings.load();
        assertFalse(s.enabled);
        assertEquals(4, s.platforms.size());
        assertFalse(s.isActiveFor(Platform.YOUTUBE));
    }

    @Test
    public void togglesPersist() {
        settings.setEnabled(true);
        settings.setPlatformEnabled(Platform.TIKTOK, false);
        ShieldSettings s = settings.load();
        assertTrue(s.isActiveFor(Platform.YOUTUBE));
        assertFalse(s.isActiveFor(Platform.TIKTOK));
    }

    @Test(expected = IllegalArgumentException.class)
    public void otherCannotBeTurnedOff() {
        settings.setPlatformEnabled(Platform.OTHER, false);
    }
}
