package com.blockmobileads.col.adapter;

import android.content.Context;
import android.content.SharedPreferences;

import com.blockmobileads.col.domain.port.PreferencesStore;

public final class PreferencesStoreAdapter implements PreferencesStore {
    private final SharedPreferences prefs;

    public PreferencesStoreAdapter(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences("shield_prefs", Context.MODE_PRIVATE);
    }

    @Override
    public String get(String key, String def) {
        return prefs.getString(key, def);
    }

    @Override
    public void put(String key, String value) {
        if (value == null) {
            prefs.edit().remove(key).apply();
        } else {
            prefs.edit().putString(key, value).apply();
        }
    }
}
