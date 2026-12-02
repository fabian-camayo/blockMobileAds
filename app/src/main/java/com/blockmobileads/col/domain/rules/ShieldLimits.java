package com.blockmobileads.col.domain.rules;

/** Único sitio de los números del escudo: direcciones del túnel, tiempos y límites. */
public final class ShieldLimits {
    /** Dirección de la interfaz TUN; red privada poco usada para no chocar con redes domésticas. */
    public static final String VPN_ADDRESS = "10.111.222.1";
    /** DNS virtual: es la única ruta del túnel, así solo el tráfico DNS entra en la VPN. */
    public static final String VPN_DNS = "10.111.222.2";
    public static final int VPN_MTU = 1500;

    public static final int UPSTREAM_TIMEOUT_MS = 5000;
    public static final int FORWARD_THREADS = 6;
    public static final int STATS_FLUSH_SECONDS = 10;
    public static final long LOOP_JOIN_TIMEOUT_MS = 500;

    public static final long SCREEN_EVENT_THROTTLE_MS = 400;
    public static final int SCREEN_MAX_NODES = 600;
    public static final long SCREEN_REPEAT_GUARD_MS = 2000;
    public static final long SWIPE_DURATION_MS = 250;

    public static final int MAX_DOMAIN_LENGTH = 253;
    public static final int MAX_LABEL_LENGTH = 63;

    public static final int IMPORT_MAX_BYTES = 5 * 1024 * 1024;
    public static final int IMPORT_MAX_LINES = 200_000;

    private ShieldLimits() {
    }
}
