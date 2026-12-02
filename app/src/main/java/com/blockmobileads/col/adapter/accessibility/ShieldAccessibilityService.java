package com.blockmobileads.col.adapter.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import com.blockmobileads.col.adapter.AppGraph;
import com.blockmobileads.col.adapter.ui.ShieldApplication;
import com.blockmobileads.col.domain.model.BlockKind;
import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ScreenAction;
import com.blockmobileads.col.domain.rules.PlatformCatalog;
import com.blockmobileads.col.domain.rules.ShieldLimits;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Filtro en pantalla: pulsa «Omitir anuncio» o pasa el contenido patrocinado en las apps objetivo.
 * No guarda, registra ni envía el texto que lee; la decisión la toma {@code EvaluateScreenUseCase}.
 */
public final class ShieldAccessibilityService extends AccessibilityService {
    private static final float SWIPE_FROM = 0.75f;
    private static final float SWIPE_TO = 0.25f;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Long> lastInspection = new HashMap<>();
    private final Set<String> pendingInspections = new HashSet<>();
    private AppGraph graph;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        graph = ((ShieldApplication) getApplication()).graph();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (graph == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        Platform platform = PlatformCatalog.platformForPackage(pkg);
        if (platform == null) return;

        long now = SystemClock.uptimeMillis();
        long wait = ShieldLimits.SCREEN_EVENT_THROTTLE_MS - (now - lastInspection.getOrDefault(pkg, 0L));
        if (wait > 0) {
            // La última ráfaga de eventos también se mira, aunque llegue dentro del intervalo.
            if (pendingInspections.add(pkg)) {
                handler.postDelayed(() -> {
                    pendingInspections.remove(pkg);
                    inspect(pkg, platform);
                }, wait);
            }
            return;
        }
        inspect(pkg, platform);
    }

    @Override
    public void onInterrupt() {
        handler.removeCallbacksAndMessages(null);
        pendingInspections.clear();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void inspect(String pkg, Platform platform) {
        long now = SystemClock.uptimeMillis();
        lastInspection.put(pkg, now);
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null || !pkg.contentEquals(root.getPackageName())) return;

        NodeFlattener.Result screen = NodeFlattener.flatten(root, ShieldLimits.SCREEN_MAX_NODES);
        ScreenAction action = graph.evaluateScreen().evaluate(platform, screen.nodes, now);
        if (perform(action, screen)) {
            graph.io().execute(() -> graph.recordBlocks().record(platform, BlockKind.SCREEN_AD, 1));
        }
    }

    private boolean perform(ScreenAction action, NodeFlattener.Result screen) {
        switch (action.type) {
            case CLICK:
                return screen.refs.get(action.nodeIndex).performAction(AccessibilityNodeInfo.ACTION_CLICK);
            case SCROLL:
                return screen.refs.get(action.nodeIndex).performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            case SWIPE:
                return swipeUp();
            default:
                return false;
        }
    }

    /** Deslizar hacia arriba pasa al siguiente vídeo en los feeds a pantalla completa (Reels, TikTok). */
    private boolean swipeUp() {
        Rect bounds = getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds();
        Path path = new Path();
        path.moveTo(bounds.exactCenterX(), bounds.height() * SWIPE_FROM);
        path.lineTo(bounds.exactCenterX(), bounds.height() * SWIPE_TO);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, ShieldLimits.SWIPE_DURATION_MS))
                .build();
        return dispatchGesture(gesture, null, null);
    }
}
