package com.blockmobileads.col.adapter.vpn;

import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.VpnService;
import android.os.Handler;
import android.util.Log;

import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Reenvía las consultas permitidas al DNS de la red subyacente (Wi-Fi u operador), el mismo que usaría
 * el teléfono sin la app. No hay servidor propio ni de terceros.
 */
final class UpstreamResolver {
    private static final String TAG = "ShieldUpstream";
    private static final int DNS_PORT = 53;
    private static final int MAX_RESPONSE = 4096;

    private final VpnService vpn;
    private final ConnectivityManager connectivity;
    private volatile Network network;
    private volatile List<InetAddress> servers = Collections.emptyList();
    private boolean registered;

    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onLinkPropertiesChanged(Network n, LinkProperties lp) {
            network = n;
            servers = new ArrayList<>(lp.getDnsServers());
        }

        @Override
        public void onLost(Network n) {
            if (n.equals(network)) {
                network = null;
                servers = Collections.emptyList();
            }
        }
    };

    UpstreamResolver(VpnService vpn, ConnectivityManager connectivity) {
        this.vpn = vpn;
        this.connectivity = connectivity;
    }

    /** Sigue la mejor red con internet que no sea una VPN, es decir, la red por defecto del sistema. */
    void start(Handler handler) {
        NetworkRequest request = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build();
        connectivity.registerBestMatchingNetworkCallback(request, callback, handler);
        registered = true;
    }

    void stop() {
        if (!registered) return;
        connectivity.unregisterNetworkCallback(callback);
        registered = false;
    }

    /** Respuesta del primer servidor que conteste a tiempo; null si ninguno. */
    byte[] resolve(byte[] query) {
        Network current = network;
        for (InetAddress server : servers) {
            try (DatagramSocket socket = new DatagramSocket()) {
                // Sin protect() el socket volvería a entrar en el túnel.
                vpn.protect(socket);
                if (current != null) current.bindSocket(socket);
                socket.setSoTimeout(ShieldLimits.UPSTREAM_TIMEOUT_MS);
                socket.send(new DatagramPacket(query, query.length, server, DNS_PORT));
                byte[] buf = new byte[MAX_RESPONSE];
                DatagramPacket response = new DatagramPacket(buf, buf.length);
                socket.receive(response);
                return Arrays.copyOf(buf, response.getLength());
            } catch (IOException e) {
                Log.d(TAG, "Servidor DNS sin respuesta: " + e.getClass().getSimpleName());
            }
        }
        return null;
    }
}
