package com.blockmobileads.col.adapter.ui;

import android.app.Application;
import android.database.SQLException;
import android.net.Uri;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.AppGraph;
import com.blockmobileads.col.adapter.vpn.ShieldControl;
import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.ImportResult;
import com.blockmobileads.col.domain.model.RuleType;
import com.blockmobileads.col.domain.model.ValidationException;
import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class RulesViewModel extends AndroidViewModel {

    /** Resultado de añadir un dominio: el diálogo se cierra solo si no hay error. */
    public static final class AddResult {
        public final boolean invalid;
        public final Message message;

        AddResult(boolean invalid, Message message) {
            this.invalid = invalid;
            this.message = message;
        }
    }

    private final AppGraph graph;
    private final MutableLiveData<UiState<List<CustomRule>>> state = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<Message>> messages = new MutableLiveData<>();
    private final MutableLiveData<UiEvent<AddResult>> addResults = new MutableLiveData<>();
    private RuleType type = RuleType.BLOCK;

    public RulesViewModel(Application app) {
        super(app);
        graph = ((ShieldApplication) app).graph();
    }

    public LiveData<UiState<List<CustomRule>>> state() {
        return state;
    }

    public LiveData<UiEvent<Message>> messages() {
        return messages;
    }

    public LiveData<UiEvent<AddResult>> addResults() {
        return addResults;
    }

    public RuleType type() {
        return type;
    }

    public void setType(RuleType type) {
        if (this.type == type && state.getValue() != null) return;
        this.type = type;
        state.setValue(UiState.loading());
        load();
    }

    public void load() {
        RuleType current = type;
        graph.io().execute(() -> {
            try {
                List<CustomRule> rules = graph.customRuleRepository().loadByType(current);
                UiState<List<CustomRule>> next = rules.isEmpty() ? UiState.empty() : UiState.success(rules);
                graph.main().execute(() -> {
                    if (current == type) state.setValue(next);
                });
            } catch (SQLException e) {
                graph.main().execute(() -> state.setValue(UiState.error(R.string.rules_load_error)));
            }
        });
    }

    public void add(String rawDomain) {
        RuleType current = type;
        graph.io().execute(() -> {
            AddResult result;
            try {
                CustomRule rule = graph.saveCustomRule().save(rawDomain, current);
                result = new AddResult(false, new Message(R.string.rules_saved, rule.domain,
                        getApplication().getString(listName(current))));
            } catch (ValidationException e) {
                result = new AddResult(true, new Message(R.string.rules_domain_invalid));
            }
            AddResult done = result;
            graph.main().execute(() -> {
                addResults.setValue(new UiEvent<>(done));
                if (!done.invalid) changed();
            });
        });
    }

    public void remove(CustomRule rule) {
        graph.io().execute(() -> {
            graph.deleteCustomRule().delete(rule.domain);
            graph.main().execute(() -> {
                messages.setValue(new UiEvent<>(new Message(R.string.rules_removed, rule.domain)));
                changed();
            });
        });
    }

    /** Lee un archivo elegido con el selector del sistema; el límite evita cargar en memoria un archivo enorme. */
    public void importFrom(Uri uri) {
        RuleType current = type;
        state.setValue(UiState.loading());
        graph.io().execute(() -> {
            Message message;
            try {
                List<String> lines = readLines(uri);
                ImportResult r = lines == null ? null : graph.importHosts().importLines(lines, current);
                message = r == null
                        ? new Message(R.string.rules_import_too_big)
                        : new Message(R.string.rules_import_result, r.added, r.skipped);
            } catch (IOException | SecurityException e) {
                message = new Message(R.string.rules_import_error);
            }
            Message done = message;
            graph.main().execute(() -> {
                messages.setValue(new UiEvent<>(done));
                changed();
            });
        });
    }

    private void changed() {
        ShieldControl.reload(getApplication());
        load();
    }

    /** null si el archivo supera el límite de tamaño o de líneas. */
    private List<String> readLines(Uri uri) throws IOException {
        InputStream in = getApplication().getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("Sin contenido: " + uri);
        List<String> lines = new ArrayList<>();
        long bytes = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                bytes += line.length() + 1;
                if (bytes > ShieldLimits.IMPORT_MAX_BYTES || lines.size() >= ShieldLimits.IMPORT_MAX_LINES) return null;
                lines.add(line);
            }
        }
        return lines;
    }

    static int listName(RuleType type) {
        return type == RuleType.ALLOW ? R.string.rules_tab_allow : R.string.rules_tab_block;
    }
}
