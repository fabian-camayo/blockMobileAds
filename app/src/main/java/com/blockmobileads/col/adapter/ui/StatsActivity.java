package com.blockmobileads.col.adapter.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.blockmobileads.col.R;
import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.PlatformStats;
import com.blockmobileads.col.domain.model.StatsSummary;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Map;

/** Bloqueos de hoy y totales, por plataforma y por tipo. */
public final class StatsActivity extends BaseActivity {

    private StatsViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        vm = new ViewModelProvider(this).get(StatsViewModel.class);
        setupHeader(R.string.stats_title, this::showMenu);

        vm.state().observe(this, this::render);
        vm.messages().observe(this, e -> {
            Message m = e.take();
            if (m != null) Snackbar.make(findViewById(R.id.stats_root), m.resolve(this), Snackbar.LENGTH_SHORT).show();
        });
        vm.load();
    }

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.menu_stats);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() != R.id.action_reset_stats) return false;
            confirmReset();
            return true;
        });
        menu.show();
    }

    private void confirmReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.stats_reset_confirm_title)
                .setMessage(R.string.stats_reset_confirm_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_reset, (d, w) -> vm.reset())
                .show();
    }

    private void render(UiState<StatsSummary> s) {
        findViewById(R.id.stats_progress).setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (s.status == UiState.Status.ERROR) {
            Snackbar.make(findViewById(R.id.stats_root), s.messageRes, Snackbar.LENGTH_LONG)
                    .setAction(R.string.common_retry, v -> vm.load()).show();
            return;
        }
        if (s.status == UiState.Status.LOADING) return;
        StatsSummary summary = s.status == UiState.Status.SUCCESS ? s.data : new StatsSummary();
        findViewById(R.id.stats_empty).setVisibility(s.status == UiState.Status.EMPTY ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.stats_today)).setText(Formats.count(this, summary.today));
        ((TextView) findViewById(R.id.stats_total)).setText(Formats.count(this, summary.total));
        bindPlatforms(summary);
    }

    private void bindPlatforms(StatsSummary summary) {
        LinearLayout container = findViewById(R.id.stats_container);
        container.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Map.Entry<Platform, PlatformStats> e : summary.byPlatform.entrySet()) {
            PlatformStats p = e.getValue();
            View row = inflater.inflate(R.layout.item_platform_stat, container, false);
            ((ImageView) row.findViewById(R.id.stat_icon)).setImageResource(PlatformLabels.icon(e.getKey()));
            ((TextView) row.findViewById(R.id.stat_name)).setText(PlatformLabels.name(e.getKey()));
            ((TextView) row.findViewById(R.id.stat_counts)).setText(getString(R.string.stats_platform_counts,
                    Formats.count(this, p.today), Formats.count(this, p.total)));
            ((TextView) row.findViewById(R.id.stat_breakdown)).setText(getString(R.string.stats_breakdown,
                    Formats.count(this, p.totalByKind.get(BlockKind.DNS_AD)),
                    Formats.count(this, p.totalByKind.get(BlockKind.DNS_TRACKER)),
                    Formats.count(this, p.totalByKind.get(BlockKind.SCREEN_AD))));
            container.addView(row);
        }
    }
}
