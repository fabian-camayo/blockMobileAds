package com.blockmobileads.col.adapter;

import android.content.Context;

import androidx.core.content.ContextCompat;
import androidx.room.Room;

import com.blockmobileads.col.adapter.persistence.RoomCustomRuleRepository;
import com.blockmobileads.col.adapter.persistence.RoomStatsRepository;
import com.blockmobileads.col.adapter.persistence.ShieldDatabase;
import com.blockmobileads.col.application.BuildBlocklistUseCase;
import com.blockmobileads.col.application.ComputeStatsUseCase;
import com.blockmobileads.col.application.DeleteCustomRuleUseCase;
import com.blockmobileads.col.application.EvaluateDnsQueryUseCase;
import com.blockmobileads.col.application.EvaluateScreenUseCase;
import com.blockmobileads.col.application.ImportHostsUseCase;
import com.blockmobileads.col.application.RecordBlocksUseCase;
import com.blockmobileads.col.application.ResetStatsUseCase;
import com.blockmobileads.col.application.SaveCustomRuleUseCase;
import com.blockmobileads.col.application.ShieldSettingsUseCase;
import com.blockmobileads.col.domain.port.BuiltInListSource;
import com.blockmobileads.col.domain.port.CustomRuleRepository;
import com.blockmobileads.col.domain.port.PreferencesStore;
import com.blockmobileads.col.domain.port.StatsRepository;
import com.blockmobileads.col.domain.port.TimeSource;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Composición raíz: construye adaptadores y casos de uso sin framework de DI. */
public final class AppGraph {

    private final ExecutorService ioExecutor;
    private final Executor mainExecutor;

    private final CustomRuleRepository customRuleRepository;

    private final ShieldSettingsUseCase shieldSettings;
    private final BuildBlocklistUseCase buildBlocklist;
    private final EvaluateDnsQueryUseCase evaluateDnsQuery;
    private final RecordBlocksUseCase recordBlocks;
    private final ComputeStatsUseCase computeStats;
    private final ResetStatsUseCase resetStats;
    private final SaveCustomRuleUseCase saveCustomRule;
    private final DeleteCustomRuleUseCase deleteCustomRule;
    private final ImportHostsUseCase importHosts;
    private final EvaluateScreenUseCase evaluateScreen;

    public AppGraph(Context context) {
        Context app = context.getApplicationContext();
        this.ioExecutor = Executors.newFixedThreadPool(2);
        this.mainExecutor = ContextCompat.getMainExecutor(app);

        PreferencesStore preferencesStore = new PreferencesStoreAdapter(app);
        TimeSource timeSource = new SystemTimeSource();
        BuiltInListSource builtInLists = new AssetListSource(app);

        ShieldDatabase db = Room.databaseBuilder(app, ShieldDatabase.class, "shield.db").build();
        customRuleRepository = new RoomCustomRuleRepository(db.customRuleDao());
        StatsRepository statsRepository = new RoomStatsRepository(db.dailyStatDao());

        shieldSettings = new ShieldSettingsUseCase(preferencesStore);
        buildBlocklist = new BuildBlocklistUseCase(shieldSettings, builtInLists, customRuleRepository);
        evaluateDnsQuery = new EvaluateDnsQueryUseCase();
        recordBlocks = new RecordBlocksUseCase(statsRepository, timeSource);
        computeStats = new ComputeStatsUseCase(statsRepository, timeSource);
        resetStats = new ResetStatsUseCase(statsRepository);
        saveCustomRule = new SaveCustomRuleUseCase(customRuleRepository, timeSource);
        deleteCustomRule = new DeleteCustomRuleUseCase(customRuleRepository);
        importHosts = new ImportHostsUseCase(customRuleRepository, timeSource);
        evaluateScreen = new EvaluateScreenUseCase(shieldSettings);
    }

    public Executor io() {
        return ioExecutor;
    }

    public Executor main() {
        return mainExecutor;
    }

    public CustomRuleRepository customRuleRepository() {
        return customRuleRepository;
    }

    public ShieldSettingsUseCase shieldSettings() {
        return shieldSettings;
    }

    public BuildBlocklistUseCase buildBlocklist() {
        return buildBlocklist;
    }

    public EvaluateDnsQueryUseCase evaluateDnsQuery() {
        return evaluateDnsQuery;
    }

    public RecordBlocksUseCase recordBlocks() {
        return recordBlocks;
    }

    public ComputeStatsUseCase computeStats() {
        return computeStats;
    }

    public ResetStatsUseCase resetStats() {
        return resetStats;
    }

    public SaveCustomRuleUseCase saveCustomRule() {
        return saveCustomRule;
    }

    public DeleteCustomRuleUseCase deleteCustomRule() {
        return deleteCustomRule;
    }

    public ImportHostsUseCase importHosts() {
        return importHosts;
    }

    public EvaluateScreenUseCase evaluateScreen() {
        return evaluateScreen;
    }
}
