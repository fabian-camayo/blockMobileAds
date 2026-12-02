package com.blockmobileads.col.domain.port;

public interface PreferencesStore {
    String get(String key, String def);

    void put(String key, String value);
}
