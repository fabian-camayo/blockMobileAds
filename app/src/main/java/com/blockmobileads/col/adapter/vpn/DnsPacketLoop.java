package com.blockmobileads.col.adapter.vpn;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;
import android.util.Log;

import com.blockmobileads.col.domain.model.BlockDecision;
import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Lee paquetes del TUN y responde las consultas DNS. El descriptor es no bloqueante y el hilo espera en
 * {@code poll} junto a una tubería: cerrar un TUN no despierta un {@code read} bloqueado en todos los kernels.
 */
final class DnsPacketLoop implements Runnable {
    private static final String TAG = "ShieldDns";
    private static final int DNS_PORT = 53;
    private static final int MAX_PACKET = 32767;

    interface Filter {
        BlockDecision decide(String host);
    }

    interface Listener {
        /** El TUN dejó de funcionar sin que nadie pidiera parar. */
        void onLoopFailed();
    }

    private final FileDescriptor tun;
    private final UpstreamResolver resolver;
    private final Filter filter;
    private final BlockCounter counter;
    private final Listener listener;
    private final FileDescriptor[] stopPipe;
    private final ExecutorService forwarders = Executors.newFixedThreadPool(ShieldLimits.FORWARD_THREADS);
    private final Object writeLock = new Object();
    private volatile boolean running = true;

    DnsPacketLoop(FileDescriptor tun, UpstreamResolver resolver, Filter filter, BlockCounter counter,
                  Listener listener) throws ErrnoException {
        this.tun = tun;
        this.resolver = resolver;
        this.filter = filter;
        this.counter = counter;
        this.listener = listener;
        this.stopPipe = Os.pipe();
    }

    @Override
    public void run() {
        StructPollfd tunPoll = pollFor(tun);
        StructPollfd stopPoll = pollFor(stopPipe[0]);
        byte[] buf = new byte[MAX_PACKET];
        try {
            while (running) {
                tunPoll.revents = 0;
                stopPoll.revents = 0;
                if (!poll(tunPoll, stopPoll)) continue;
                if (stopPoll.revents != 0) break;
                if ((tunPoll.revents & (OsConstants.POLLERR | OsConstants.POLLHUP)) != 0) throw new IOException("TUN cerrado");
                if ((tunPoll.revents & OsConstants.POLLIN) != 0) drain(buf);
            }
        } catch (ErrnoException | IOException e) {
            if (running) {
                Log.w(TAG, "El túnel falló", e);
                listener.onLoopFailed();
            }
        } finally {
            running = false;
            forwarders.shutdownNow();
            closePipe();
        }
    }

    void stop() {
        running = false;
        try {
            Os.write(stopPipe[1], new byte[]{1}, 0, 1);
        } catch (ErrnoException | InterruptedIOException e) {
            Log.w(TAG, "No se pudo despertar el lector", e);
        }
    }

    /** false si poll fue interrumpido por una señal y hay que repetir. */
    private boolean poll(StructPollfd tunPoll, StructPollfd stopPoll) throws ErrnoException {
        try {
            Os.poll(new StructPollfd[]{tunPoll, stopPoll}, -1);
            return true;
        } catch (ErrnoException e) {
            if (e.errno == OsConstants.EINTR) return false;
            throw e;
        }
    }

    private void drain(byte[] buf) throws ErrnoException, InterruptedIOException {
        while (running) {
            int n;
            try {
                n = Os.read(tun, buf, 0, buf.length);
            } catch (ErrnoException e) {
                if (e.errno == OsConstants.EAGAIN) return;
                throw e;
            }
            if (n <= 0) return;
            handle(buf, n);
        }
    }

    private void handle(byte[] buf, int length) {
        Ipv4UdpPacket packet = Ipv4UdpPacket.parse(buf, length);
        if (packet == null || packet.destinationPort != DNS_PORT) return;
        String name = DnsMessage.questionName(packet.payload);
        if (name == null) return;

        BlockDecision decision = filter.decide(name);
        if (decision.blocked) {
            counter.add(decision.platform, decision.kind);
            write(Ipv4UdpPacket.buildReply(packet, DnsMessage.nxdomain(packet.payload)));
            return;
        }
        try {
            forwarders.execute(() -> forward(packet));
        } catch (RejectedExecutionException e) {
            Log.d(TAG, "Reenvío descartado: el bucle se está cerrando");
        }
    }

    private void forward(Ipv4UdpPacket packet) {
        byte[] response = resolver.resolve(packet.payload);
        if (response != null && running) write(Ipv4UdpPacket.buildReply(packet, response));
    }

    private void write(byte[] packet) {
        synchronized (writeLock) {
            try {
                Os.write(tun, packet, 0, packet.length);
            } catch (ErrnoException | InterruptedIOException e) {
                Log.d(TAG, "Respuesta descartada: " + e.getMessage());
            }
        }
    }

    private void closePipe() {
        for (FileDescriptor fd : stopPipe) {
            try {
                Os.close(fd);
            } catch (ErrnoException e) {
                Log.d(TAG, "Tubería ya cerrada: " + e.getMessage());
            }
        }
    }

    private static StructPollfd pollFor(FileDescriptor fd) {
        StructPollfd p = new StructPollfd();
        p.fd = fd;
        p.events = (short) OsConstants.POLLIN;
        return p;
    }
}
