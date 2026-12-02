package com.blockmobileads.col.adapter.ui;

import android.app.Application;
import android.database.SQLException;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.AppGraph;
import com.blockmobileads.col.domain.model.StatsSummary;

public final class StatsViewModel extends AndroidViewModel {
    private final AppGraph graph;
    private final MutableLiveData<UiState<StatsSummary>> state = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Message>> messages = new MutableLiveData<>();

    public StatsViewModel(Application app) {
        super(app);
        graph = ((ShieldApplication) app).graph();
    }

    public LiveData<UiState<StatsSummary>> state() {
        return state;
    }

    public LiveData<UiEvent<Message>> messages() {
        return messages;
    }

    public void load() {
        if (state.getValue() == null) state.setValue(UiState.loading());
        graph.io().execute(() -> {
            try {
                StatsSummary summary = graph.computeStats().compute();
                UiState<StatsSummary> next = summary.total == 0 ? UiState.empty() : UiState.success(summary);
                graph.main().execute(() -> state.setValue(next));
            } catch (SQLException e) {
                graph.main().execute(() -> state.setValue(UiState.error(R.string.shield_load_error)));
            }
        });
    }

    public void reset() {
        graph.io().execute(() -> {
            graph.resetStats().reset();
            graph.main().execute(() -> {
                messages.setValue(new UiEvent<>(new Message(R.string.stats_reset_done)));
                load();
            });
        });
    }
}
