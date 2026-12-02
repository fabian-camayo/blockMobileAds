package com.blockmobileads.col.adapter.ui;

import android.app.Application;
import android.database.SQLException;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.AppGraph;
import com.blockmobileads.col.adapter.vpn.PrivateDnsStatus;
import com.blockmobileads.col.adapter.vpn.ShieldControl;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ShieldSettings;
import com.blockmobileads.col.domain.model.StatsSummary;

public final class ShieldViewModel extends AndroidViewModel {

    /** Lo que muestra la pantalla principal. */
    public static final class Dashboard {
        public ShieldSettings settings;
        public StatsSummary stats;
        public int listSize;
        /** Host del DNS privado en modo estricto; null si no hay que avisar. */
        public String strictPrivateDns;
    }

    private final AppGraph graph;
    private final MutableLiveData<UiState<Dashboard>> state = new MutableLiveData<>();

    public ShieldViewModel(Application app) {
        super(app);
        graph = ((ShieldApplication) app).graph();
    }

    public LiveData<UiState<Dashboard>> state() {
        return state;
    }

    public void load() {
        if (state.getValue() == null) state.setValue(UiState.loading());
        graph.io().execute(() -> {
            try {
                Dashboard d = new Dashboard();
                d.settings = graph.shieldSettings().load();
                d.stats = graph.computeStats().compute();
                d.listSize = graph.buildBlocklist().build().size();
                d.strictPrivateDns = PrivateDnsStatus.strictModeHost(getApplication());
                graph.main().execute(() -> state.setValue(UiState.success(d)));
            } catch (SQLException e) {
                graph.main().execute(() -> state.setValue(UiState.error(R.string.shield_load_error)));
            }
        });
    }

    /** Llamar solo con el consentimiento VPN ya concedido. */
    public void startShield() {
        graph.shieldSettings().setEnabled(true);
        ShieldControl.start(getApplication());
        load();
    }

    public void pauseShield() {
        graph.shieldSettings().setEnabled(false);
        ShieldControl.stop(getApplication());
        load();
    }

    public void setPlatformEnabled(Platform platform, boolean enabled) {
        graph.shieldSettings().setPlatformEnabled(platform, enabled);
        ShieldControl.reload(getApplication());
        load();
    }
}
