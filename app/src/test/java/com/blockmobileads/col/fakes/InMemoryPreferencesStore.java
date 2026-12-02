package com.blockmobileads.col.fakes;

import com.blockmobileads.col.domain.port.PreferencesStore;

import java.util.HashMap;
import java.util.Map;

public final class InMemoryPreferencesStore implements PreferencesStore {
    private final Map<String, String> values = new HashMap<>();

    @Override
    public String get(String key, String def) {
        return values.getOrDefault(key, def);
    }

    @Override
    public void put(String key, String value) {
        if (value == null) {
            values.remove(key);
        } else {
            values.put(key, value);
        }
    }
}
