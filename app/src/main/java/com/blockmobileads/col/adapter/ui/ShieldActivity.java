package com.blockmobileads.col.adapter.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.ViewModelProvider;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.accessibility.AccessibilityStatus;
import com.blockmobileads.col.adapter.vpn.ShieldControl;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ShieldSettings;
import com.blockmobileads.col.domain.model.StatsSummary;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.util.EnumMap;
import java.util.Map;

/** Pantalla principal: interruptor maestro, estado de los servicios, plataformas y resumen de hoy. */
public final class ShieldActivity extends BaseActivity {

    private ShieldViewModel vm;
    private MaterialSwitch shieldSwitch;
    private final Map<Platform, View> platformRows = new EnumMap<>(Platform.class);
    /** Evita que pintar el estado dispare los escuchadores de los interruptores. */
    private boolean binding;
    private ShieldViewModel.Dashboard dashboard;

    private final ActivityResultLauncher<Intent> vpnConsent = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    vm.startShield();
                } else {
                    setSwitchQuietly(false);
                    snackbar(getString(R.string.shield_vpn_denied));
                }
            });

    private final ActivityResultLauncher<String> notificationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> bindServices());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shield);
        vm = new ViewModelProvider(this).get(ShieldViewModel.class);

        shieldSwitch = findViewById(R.id.shield_switch);
        shieldSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (binding) return;
            if (checked) {
                requestStart();
            } else {
                vm.pauseShield();
            }
        });
        findViewById(R.id.shield_open_stats).setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.today_card).setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.shield_open_rules).setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));
        findViewById(R.id.private_dns_action).setOnClickListener(v -> openSettings(Settings.ACTION_WIRELESS_SETTINGS));

        setupServiceRows();
        setupPlatformRows();

        vm.state().observe(this, this::render);
        ShieldControl.running().observe(this, running -> {
            if (!running && ShieldControl.consumeUnexpectedStop()) snackbar(getString(R.string.shield_vpn_stopped));
            vm.load();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        vm.load();
    }

    private void requestStart() {
        Intent consent = ShieldControl.consentIntent(this);
        if (consent == null) {
            vm.startShield();
        } else {
            vpnConsent.launch(consent);
        }
    }

    private void render(UiState<ShieldViewModel.Dashboard> s) {
        findViewById(R.id.shield_progress).setVisibility(s.status == UiState.Status.LOADING ? View.VISIBLE : View.GONE);
        if (s.status == UiState.Status.ERROR) {
            Snackbar.make(findViewById(R.id.shield_root), s.messageRes, Snackbar.LENGTH_LONG)
                    .setAction(R.string.common_retry, v -> vm.load()).show();
            return;
        }
        if (s.status != UiState.Status.SUCCESS) return;
        dashboard = s.data;
        bindMaster(dashboard);
        bindPrivateDns(dashboard.strictPrivateDns);
        bindServices();
        bindPlatforms(dashboard.settings, dashboard.stats);
        bindToday(dashboard.stats);
    }

    private void bindMaster(ShieldViewModel.Dashboard d) {
        boolean on = d.settings.enabled && ShieldControl.isRunning();
        setSwitchQuietly(d.settings.enabled);
        ImageView icon = findViewById(R.id.shield_icon);
        icon.setImageResource(on ? R.drawable.ic_shield : R.drawable.ic_shield_off);
        icon.setColorFilter(getColor(on ? R.color.shield_ok : R.color.shield_neutral));
        ((TextView) findViewById(R.id.shield_status)).setText(on ? R.string.shield_status_on : R.string.shield_status_off);
        ((TextView) findViewById(R.id.shield_list_size)).setText(
                getString(R.string.shield_list_size, Formats.count(this, d.listSize)));
    }

    private void bindPrivateDns(String strictHost) {
        View card = findViewById(R.id.private_dns_card);
        card.setVisibility(strictHost == null ? View.GONE : View.VISIBLE);
        if (strictHost != null) {
            ((TextView) findViewById(R.id.private_dns_body)).setText(getString(R.string.shield_private_dns_body, strictHost));
        }
    }

    // --- Servicios -------------------------------------------------------------------------------

    private void setupServiceRows() {
        setupServiceRow(R.id.service_vpn, R.drawable.ic_vpn_key, R.string.service_vpn, R.string.service_vpn_desc);
        setupServiceRow(R.id.service_accessibility, R.drawable.ic_accessibility,
                R.string.service_accessibility, R.string.service_accessibility_desc);
        setupServiceRow(R.id.service_notifications, R.drawable.ic_bell,
                R.string.service_notifications, R.string.service_notifications_desc);

        MaterialButton vpnSettings = findViewById(R.id.service_vpn).findViewById(R.id.service_secondary);
        vpnSettings.setText(R.string.action_vpn_settings);
        vpnSettings.setVisibility(View.VISIBLE);
        vpnSettings.setOnClickListener(v -> openSettings(Settings.ACTION_VPN_SETTINGS));

        serviceAction(R.id.service_vpn).setOnClickListener(v -> {
            Intent consent = ShieldControl.consentIntent(this);
            if (consent != null) vpnConsent.launch(consent);
        });
        serviceAction(R.id.service_accessibility).setOnClickListener(v -> showAccessibilityDisclosure());
        serviceAction(R.id.service_notifications).setOnClickListener(
                v -> notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS));
    }

    private void setupServiceRow(int rowId, int iconRes, int titleRes, int descRes) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.service_icon)).setImageResource(iconRes);
        ((TextView) row.findViewById(R.id.service_title)).setText(titleRes);
        ((TextView) row.findViewById(R.id.service_desc)).setText(descRes);
    }

    private void bindServices() {
        boolean shieldOn = dashboard != null && dashboard.settings.enabled;

        boolean vpnRunning = ShieldControl.isRunning();
        boolean needsConsent = ShieldControl.consentIntent(this) != null;
        StatusChips.apply(serviceStatus(R.id.service_vpn),
                vpnRunning ? StatusChips.Tone.OK : StatusChips.Tone.BAD,
                vpnRunning ? R.string.status_active : R.string.status_inactive);
        showAction(R.id.service_vpn, needsConsent, R.string.action_allow);

        boolean a11y = AccessibilityStatus.isEnabled(this);
        StatusChips.apply(serviceStatus(R.id.service_accessibility),
                !a11y ? StatusChips.Tone.BAD : shieldOn ? StatusChips.Tone.OK : StatusChips.Tone.WARN,
                !a11y ? R.string.status_inactive : shieldOn ? R.string.status_active : R.string.status_paused);
        showAction(R.id.service_accessibility, !a11y, R.string.action_enable);

        boolean notifications = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
        findViewById(R.id.service_notifications).setVisibility(notifications ? View.GONE : View.VISIBLE);
        findViewById(R.id.service_notifications_divider).setVisibility(notifications ? View.GONE : View.VISIBLE);
        StatusChips.apply(serviceStatus(R.id.service_notifications), StatusChips.Tone.BAD, R.string.status_inactive);
        showAction(R.id.service_notifications, true, R.string.action_allow);
    }

    private void showAccessibilityDisclosure() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.accessibility_disclosure_title)
                .setMessage(R.string.accessibility_disclosure_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_continue,
                        (d, w) -> openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                .show();
    }

    private Chip serviceStatus(int rowId) {
        return findViewById(rowId).findViewById(R.id.service_status);
    }

    private MaterialButton serviceAction(int rowId) {
        return findViewById(rowId).findViewById(R.id.service_action);
    }

    private void showAction(int rowId, boolean visible, int textRes) {
        MaterialButton action = serviceAction(rowId);
        action.setText(textRes);
        action.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    // --- Plataformas -----------------------------------------------------------------------------

    private void setupPlatformRows() {
        LinearLayout container = findViewById(R.id.platform_container);
        LayoutInflater inflater = getLayoutInflater();
        for (Platform p : Platform.targets()) {
            View row = inflater.inflate(R.layout.item_platform, container, false);
            ((ImageView) row.findViewById(R.id.platform_icon)).setImageResource(PlatformLabels.icon(p));
            ((TextView) row.findViewById(R.id.platform_name)).setText(PlatformLabels.name(p));
            MaterialSwitch toggle = row.findViewById(R.id.platform_switch);
            toggle.setContentDescription(getString(PlatformLabels.name(p)));
            toggle.setOnCheckedChangeListener((b, checked) -> {
                if (!binding) vm.setPlatformEnabled(p, checked);
            });
            container.addView(row);
            platformRows.put(p, row);
        }
    }

    private void bindPlatforms(ShieldSettings settings, StatsSummary stats) {
        binding = true;
        for (Map.Entry<Platform, View> e : platformRows.entrySet()) {
            View row = e.getValue();
            ((MaterialSwitch) row.findViewById(R.id.platform_switch)).setChecked(settings.platforms.contains(e.getKey()));
            ((TextView) row.findViewById(R.id.platform_today)).setText(getString(R.string.platform_today,
                    Formats.count(this, stats.byPlatform.get(e.getKey()).today)));
        }
        binding = false;
    }

    private void bindToday(StatsSummary stats) {
        ((TextView) findViewById(R.id.today_count)).setText(Formats.count(this, stats.today));
        ((TextView) findViewById(R.id.today_total)).setText(getString(R.string.today_total, Formats.count(this, stats.total)));
    }

    // --- Utilidades ------------------------------------------------------------------------------

    private void setSwitchQuietly(boolean checked) {
        binding = true;
        shieldSwitch.setChecked(checked);
        binding = false;
    }

    private void openSettings(String action) {
        startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void snackbar(String text) {
        Snackbar.make(findViewById(R.id.shield_root), text, Snackbar.LENGTH_LONG).show();
    }
}
