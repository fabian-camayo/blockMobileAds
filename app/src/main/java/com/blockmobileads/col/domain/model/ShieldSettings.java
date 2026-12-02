package com.blockmobileads.col.domain.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public final class ShieldSettings {
    public final boolean enabled;
    public final Set<Platform> platforms;

    public ShieldSettings(boolean enabled, Set<Platform> platforms) {
        this.enabled = enabled;
        this.platforms = Collections.unmodifiableSet(platforms.isEmpty()
                ? EnumSet.noneOf(Platform.class) : EnumSet.copyOf(platforms));
    }

    public boolean isActiveFor(Platform platform) {
        return enabled && platforms.contains(platform);
    }
}
