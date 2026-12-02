package com.blockmobileads.col.domain.model;

/** Agrupación de bloqueos. OTHER reúne la lista general y las reglas del usuario. */
public enum Platform {
    YOUTUBE("youtube"),
    INSTAGRAM("instagram"),
    FACEBOOK("facebook"),
    TIKTOK("tiktok"),
    OTHER("other");

    private final String value;

    Platform(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    /** Las cuatro plataformas que el usuario puede encender o apagar. */
    public static Platform[] targets() {
        return new Platform[]{YOUTUBE, INSTAGRAM, FACEBOOK, TIKTOK};
    }

    public static Platform fromValue(String value) {
        for (Platform p : values()) {
            if (p.value.equals(value)) return p;
        }
        return OTHER;
    }
}
