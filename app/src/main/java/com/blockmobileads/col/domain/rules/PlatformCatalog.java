package com.blockmobileads.col.domain.rules;

import com.blockmobileads.col.domain.model.Platform;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Paquetes de las apps objetivo y nombre de la lista incluida de cada plataforma. */
public final class PlatformCatalog {

    public static final String GENERAL_LIST = "general";

    private static final Map<String, Platform> PACKAGES;

    static {
        Map<String, Platform> m = new LinkedHashMap<>();
        m.put("com.google.android.youtube", Platform.YOUTUBE);
        m.put("com.instagram.android", Platform.INSTAGRAM);
        m.put("com.facebook.katana", Platform.FACEBOOK);
        m.put("com.facebook.lite", Platform.FACEBOOK);
        m.put("com.zhiliaoapp.musically", Platform.TIKTOK);
        m.put("com.ss.android.ugc.trill", Platform.TIKTOK);
        PACKAGES = Collections.unmodifiableMap(m);
    }

    private PlatformCatalog() {
    }

    public static Platform platformForPackage(String packageName) {
        return packageName == null ? null : PACKAGES.get(packageName);
    }

    public static Set<String> targetPackages() {
        return PACKAGES.keySet();
    }

    public static String listName(Platform platform) {
        return platform == Platform.OTHER ? GENERAL_LIST : platform.value();
    }
}
