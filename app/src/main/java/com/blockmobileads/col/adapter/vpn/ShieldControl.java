package com.blockmobileads.col.adapter.vpn;

import android.content.Context;
import android.content.Intent;
import android.net.VpnService;

import androidx.lifecycle.LiveData;

/** Única puerta de la UI hacia el servicio VPN. */
public final class ShieldControl {

    private ShieldControl() {
    }

    /** Intent del diálogo de consentimiento del sistema, o null si ya se concedió. */
    public static Intent consentIntent(Context context) {
        return VpnService.prepare(context);
    }

    public static void start(Context context) {
        context.startService(intent(context, ShieldVpnService.ACTION_START));
    }

    public static void stop(Context context) {
        if (isRunning()) context.startService(intent(context, ShieldVpnService.ACTION_STOP));
    }

    /** Pide a la VPN que vuelva a leer interruptores y listas, sin desconectarse. */
    public static void reload(Context context) {
        if (isRunning()) context.startService(intent(context, ShieldVpnService.ACTION_RELOAD));
    }

    public static LiveData<Boolean> running() {
        return ShieldVpnService.running();
    }

    /** true una sola vez tras una parada que el usuario no pidió. */
    public static boolean consumeUnexpectedStop() {
        return ShieldVpnService.consumeUnexpectedStop();
    }

    public static boolean isRunning() {
        return Boolean.TRUE.equals(ShieldVpnService.running().getValue());
    }

    private static Intent intent(Context context, String action) {
        return new Intent(context, ShieldVpnService.class).setAction(action);
    }
}
