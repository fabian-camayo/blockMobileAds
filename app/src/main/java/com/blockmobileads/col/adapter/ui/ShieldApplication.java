package com.blockmobileads.col.adapter.ui;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.os.StrictMode;

import com.blockmobileads.col.adapter.AppGraph;

public final class ShieldApplication extends Application {
    private AppGraph graph;

    @Override
    public void onCreate() {
        super.onCreate();
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            // Solo en depuración: avisa en el log si una pantalla toca disco en el hilo principal.
            StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads().detectDiskWrites().penaltyLog().build());
        }
        graph = new AppGraph(this);
    }

    public AppGraph graph() {
        return graph;
    }
}
