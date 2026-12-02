package com.blockmobileads.col.adapter.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.blockmobileads.col.R;
import com.blockmobileads.col.domain.model.CustomRule;
import com.blockmobileads.col.domain.model.RuleType;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Collections;
import java.util.List;

/** Lista negra y blanca del usuario: añadir, quitar e importar archivos hosts. */
public final class RulesActivity extends BaseActivity {

    private RulesViewModel vm;
    private RuleAdapter adapter;
    private AlertDialog addDialog;
    private TextInputLayout addInputLayout;

    private final ActivityResultLauncher<String[]> importFile = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) vm.importFrom(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rules);
        vm = new ViewModelProvider(this).get(RulesViewModel.class);
        setupHeader(R.string.rules_title, this::showMenu);

        adapter = new RuleAdapter(this::confirmRemove);
        RecyclerView list = findViewById(R.id.rules_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        TabLayout tabs = findViewById(R.id.rules_tabs);
        TabLayout.Tab selected = tabs.getTabAt(vm.type() == RuleType.ALLOW ? 1 : 0);
        if (selected != null) selected.select();
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                vm.setType(tab.getPosition() == 1 ? RuleType.ALLOW : RuleType.BLOCK);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                // Solo interesa la pestaña que entra.
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                // Volver a tocar la pestaña activa no cambia nada.
            }
        });

        findViewById(R.id.rules_add).setOnClickListener(v -> showAddDialog());

        vm.state().observe(this, this::render);
        vm.messages().observe(this, e -> {
            Message m = e.take();
            if (m != null) snackbar(m.resolve(this));
        });
        vm.addResults().observe(this, e -> {
            RulesViewModel.AddResult r = e.take();
            if (r != null) onAddResult(r);
        });
        vm.setType(vm.type());
    }

    private void render(UiState<List<CustomRule>> s) {
        findViewById(R.id.rules_progress).setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        TextView empty = findViewById(R.id.rules_empty);
        switch (s.status) {
            case SUCCESS:
                adapter.submitList(s.data);
                empty.setVisibility(View.GONE);
                break;
            case EMPTY:
                adapter.submitList(Collections.emptyList());
                empty.setText(vm.type() == RuleType.ALLOW ? R.string.rules_empty_allow : R.string.rules_empty_block);
                empty.setVisibility(View.VISIBLE);
                break;
            case ERROR:
                Snackbar.make(findViewById(R.id.rules_root), s.messageRes, Snackbar.LENGTH_LONG)
                        .setAction(R.string.common_retry, v -> vm.load()).show();
                break;
            default:
                break;
        }
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.menu_rules);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() != R.id.action_import) return false;
            importFile.launch(new String[]{"text/*", "application/octet-stream"});
            return true;
        });
        menu.show();
    }

    private void showAddDialog() {
        View content = getLayoutInflater().inflate(R.layout.dialog_add_rule, null, false);
        addInputLayout = content.findViewById(R.id.rule_input_layout);
        TextInputEditText input = content.findViewById(R.id.rule_input);
        addDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.rules_add) + " · " + getString(RulesViewModel.listName(vm.type())))
                .setView(content)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_save, null)
                .create();
        // El botón no cierra el diálogo: se cierra cuando el caso de uso acepta el dominio.
        addDialog.setOnShowListener(d -> addDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> submit(input)));
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) return false;
            submit(input);
            return true;
        });
        addDialog.setOnDismissListener(d -> {
            addDialog = null;
            addInputLayout = null;
        });
        addDialog.show();
        input.requestFocus();
    }

    private void submit(TextInputEditText input) {
        addInputLayout.setError(null);
        vm.add(input.getText() == null ? "" : input.getText().toString());
    }

    private void onAddResult(RulesViewModel.AddResult r) {
        if (r.invalid) {
            if (addInputLayout != null) addInputLayout.setError(r.message.resolve(this));
            return;
        }
        if (addDialog != null) addDialog.dismiss();
        snackbar(r.message.resolve(this));
    }

    private void confirmRemove(CustomRule rule) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.rules_remove_title, rule.domain))
                .setMessage(R.string.rules_remove_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_remove, (d, w) -> vm.remove(rule))
                .show();
    }

    private void snackbar(String text) {
        Snackbar.make(findViewById(R.id.rules_root), text, Snackbar.LENGTH_LONG).show();
    }
}
