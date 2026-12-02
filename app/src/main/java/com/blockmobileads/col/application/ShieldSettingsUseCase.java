package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ShieldSettings;
import com.blockmobileads.col.domain.port.PreferencesStore;

import java.util.EnumSet;
import java.util.Set;

/** Interruptor maestro y por plataforma. Por defecto el escudo está pausado y las cuatro plataformas encendidas. */
public final class ShieldSettingsUseCase {
    static final String KEY_ENABLED = "shield_enabled";
    static final String KEY_PLATFORM_PREFIX = "platform_";

    private final PreferencesStore prefs;

    public ShieldSettingsUseCase(PreferencesStore prefs) {
        this.prefs = prefs;
    }

    public ShieldSettings load() {
        Set<Platform> on = EnumSet.noneOf(Platform.class);
        for (Platform p : Platform.targets()) {
            if (Boolean.parseBoolean(prefs.get(KEY_PLATFORM_PREFIX + p.value(), "true"))) on.add(p);
        }
        return new ShieldSettings(Boolean.parseBoolean(prefs.get(KEY_ENABLED, "false")), on);
    }

    public void setEnabled(boolean enabled) {
        prefs.put(KEY_ENABLED, Boolean.toString(enabled));
    }

    public void setPlatformEnabled(Platform platform, boolean enabled) {
        if (platform == Platform.OTHER) throw new IllegalArgumentException("OTHER no se puede apagar");
        prefs.put(KEY_PLATFORM_PREFIX + platform.value(), Boolean.toString(enabled));
    }
}
