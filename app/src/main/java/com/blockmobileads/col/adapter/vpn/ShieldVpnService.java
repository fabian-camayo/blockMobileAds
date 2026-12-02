package com.blockmobileads.col.adapter.vpn;

import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.VpnService;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.AppGraph;
import com.blockmobileads.col.adapter.ui.ShieldActivity;
import com.blockmobileads.col.adapter.ui.ShieldApplication;
import com.blockmobileads.col.domain.model.BlockDecision;
import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Blocklist;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * VPN local que solo enruta la IP del DNS virtual: el resto del tráfico no entra en el túnel.
 * No es servicio en primer plano: mientras la VPN está establecida el sistema lo mantiene enlazado.
 */
public final class ShieldVpnService extends VpnService implements DnsPacketLoop.Filter, DnsPacketLoop.Listener {
    static final String ACTION_START = "com.blockmobileads.col.vpn.START";
    static final String ACTION_STOP = "com.blockmobileads.col.vpn.STOP";
    static final String ACTION_RELOAD = "com.blockmobileads.col.vpn.RELOAD";

    private static final String TAG = "ShieldVpn";
    private static final MutableLiveData<Boolean> RUNNING = new MutableLiveData<>(false);
    /** La última parada no la pidió el usuario: otra VPN tomó el control, se revocó el permiso o falló el túnel. */
    private static volatile boolean unexpectedStop;

    private final BlockCounter counter = new BlockCounter();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private AppGraph graph;
    private volatile Blocklist blocklist = Blocklist.EMPTY;
    private ParcelFileDescriptor tun;
    private DnsPacketLoop loop;
    private Thread loopThread;
    private UpstreamResolver resolver;
    private ScheduledExecutorService flusher;

    static LiveData<Boolean> running() {
        return RUNNING;
    }

    static boolean consumeUnexpectedStop() {
        boolean value = unexpectedStop;
        unexpectedStop = false;
        return value;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        graph = ((ShieldApplication) getApplication()).graph();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopShield(true);
            return START_NOT_STICKY;
        }
        if (ACTION_RELOAD.equals(action)) {
            if (tun != null) {
                reloadBlocklist();
            } else {
                stopSelf(startId);
            }
            return START_NOT_STICKY;
        }
        // ACTION_START, o el arranque del sistema por «VPN siempre activa» (acción android.net.VpnService).
        startShield();
        return START_STICKY;
    }

    @Override
    public void onRevoke() {
        unexpectedStop = true;
        stopShield(true);
    }

    @Override
    public void onDestroy() {
        if (tun != null) stopShield(false);
        super.onDestroy();
    }

    @Override
    public BlockDecision decide(String host) {
        return graph.evaluateDnsQuery().evaluate(blocklist, true, host);
    }

    @Override
    public void onLoopFailed() {
        mainHandler.post(() -> {
            unexpectedStop = true;
            stopShield(true);
        });
    }

    private void startShield() {
        if (tun != null) {
            reloadBlocklist();
            return;
        }
        ParcelFileDescriptor fd = configure().establish();
        if (fd == null) {
            // Sin consentimiento vigente (revocado, u otra VPN siempre activa).
            unexpectedStop = true;
            graph.shieldSettings().setEnabled(false);
            // Avisa a la UI aunque el valor no cambie: el interruptor tiene que volver a apagado.
            RUNNING.setValue(false);
            stopSelf();
            return;
        }
        tun = fd;
        graph.shieldSettings().setEnabled(true);
        resolver = new UpstreamResolver(this, getSystemService(ConnectivityManager.class));
        resolver.start(mainHandler);
        try {
            loop = new DnsPacketLoop(fd.getFileDescriptor(), resolver, this, counter, this);
        } catch (ErrnoException e) {
            Log.e(TAG, "No se pudo crear la tubería del lector", e);
            stopShield(true);
            return;
        }
        loopThread = new Thread(loop, "shield-dns");
        loopThread.start();
        flusher = Executors.newSingleThreadScheduledExecutor();
        flusher.scheduleWithFixedDelay(this::flushStats,
                ShieldLimits.STATS_FLUSH_SECONDS, ShieldLimits.STATS_FLUSH_SECONDS, TimeUnit.SECONDS);
        reloadBlocklist();
        VpnNotifications.show(this);
        RUNNING.setValue(true);
    }

    private Builder configure() {
        Builder builder = new Builder()
                .setSession(getString(R.string.app_name))
                .addAddress(ShieldLimits.VPN_ADDRESS, 32)
                .addDnsServer(ShieldLimits.VPN_DNS)
                .addRoute(ShieldLimits.VPN_DNS, 32)
                .setMtu(ShieldLimits.VPN_MTU)
                .setBlocking(false)
                .setMetered(false)
                .setUnderlyingNetworks(null)
                .setConfigureIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, ShieldActivity.class), PendingIntent.FLAG_IMMUTABLE));
        try {
            // Las consultas propias (reenvío) salen por la red real aunque protect() fallara.
            builder.addDisallowedApplication(getPackageName());
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException("El paquete propio siempre existe", e);
        }
        return builder;
    }

    private void reloadBlocklist() {
        graph.io().execute(() -> blocklist = graph.buildBlocklist().build());
    }

    private void flushStats() {
        Map<Platform, Map<BlockKind, Long>> counts = counter.drain();
        if (!counts.isEmpty()) graph.io().execute(() -> graph.recordBlocks().record(counts));
    }

    /** El lector debe soltar el descriptor antes de cerrarlo: un número de fd reutilizado recibiría escrituras ajenas. */
    private void awaitLoopThread() {
        try {
            loopThread.join(ShieldLimits.LOOP_JOIN_TIMEOUT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        loopThread = null;
    }

    /** @param pause true si el usuario (o el sistema al revocar) apaga el escudo; false si Android destruye el servicio. */
    private void stopShield(boolean pause) {
        if (pause) graph.shieldSettings().setEnabled(false);
        if (loop != null) {
            loop.stop();
            loop = null;
            awaitLoopThread();
        }
        if (flusher != null) {
            flusher.shutdown();
            flusher = null;
        }
        flushStats();
        if (resolver != null) {
            resolver.stop();
            resolver = null;
        }
        if (tun != null) {
            try {
                tun.close();
            } catch (IOException e) {
                Log.w(TAG, "No se pudo cerrar el túnel", e);
            }
            tun = null;
        }
        blocklist = Blocklist.EMPTY;
        VpnNotifications.hide(this);
        RUNNING.setValue(false);
        stopSelf();
    }
}
