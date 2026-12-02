package com.blockmobileads.col.adapter.vpn;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;

/** En modo estricto el sistema resuelve con DNS sobre TLS contra un host fijo y no usa el DNS de la VPN. */
public final class PrivateDnsStatus {

    private PrivateDnsStatus() {
    }

    /** Host del DNS privado en modo estricto, o null si está en automático o desactivado. */
    public static String strictModeHost(Context context) {
        ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
        Network network = cm.getActiveNetwork();
        if (network == null) return null;
        LinkProperties lp = cm.getLinkProperties(network);
        return lp == null ? null : lp.getPrivateDnsServerName();
    }
}
