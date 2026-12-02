package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ScreenAction;
import com.blockmobileads.col.domain.model.ScreenNode;
import com.blockmobileads.col.domain.rules.ShieldLimits;
import com.blockmobileads.col.domain.rules.SponsoredLabelPolicy;

import java.util.List;

/**
 * Decide qué hacer con lo que muestra una app objetivo: pulsar «Omitir anuncio» o pasar el contenido
 * patrocinado. Recuerda la última acción para no repetirla sobre el mismo rótulo mientras la app redibuja.
 */
public final class EvaluateScreenUseCase {
    private final ShieldSettingsUseCase settings;

    private String lastLabelKey;
    private long lastActionAt;

    public EvaluateScreenUseCase(ShieldSettingsUseCase settings) {
        this.settings = settings;
    }

    public synchronized ScreenAction evaluate(Platform platform, List<ScreenNode> nodes, long nowMillis) {
        if (platform == null || !settings.load().isActiveFor(platform)) return ScreenAction.NONE;
        ScreenAction action = findSkip(platform, nodes);
        if (action == null) action = findSponsored(platform, nodes);
        if (action == null) return ScreenAction.NONE;

        boolean repeated = action.labelKey.equals(lastLabelKey)
                && nowMillis - lastActionAt < ShieldLimits.SCREEN_REPEAT_GUARD_MS;
        if (repeated) return ScreenAction.NONE;
        lastLabelKey = action.labelKey;
        lastActionAt = nowMillis;
        return action;
    }

    private ScreenAction findSkip(Platform platform, List<ScreenNode> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            if (!SponsoredLabelPolicy.isSkipLabel(platform, nodes.get(i))) continue;
            int target = nearest(nodes, i, true);
            if (target >= 0) return new ScreenAction(ScreenAction.Type.CLICK, target, key(platform, "skip", target));
        }
        return null;
    }

    private ScreenAction findSponsored(Platform platform, List<ScreenNode> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            if (!SponsoredLabelPolicy.isSponsoredLabel(platform, nodes.get(i))) continue;
            int scrollable = nearest(nodes, i, false);
            if (scrollable >= 0) {
                return new ScreenAction(ScreenAction.Type.SCROLL, scrollable, key(platform, "ad", i));
            }
            // YouTube enseña «Anuncio» también dentro del reproductor; deslizar ahí no lleva a ningún sitio.
            if (platform != Platform.YOUTUBE) {
                return new ScreenAction(ScreenAction.Type.SWIPE, i, key(platform, "ad", i));
            }
        }
        return null;
    }

    /** El propio nodo o el ancestro más cercano que se puede pulsar (o desplazar); −1 si ninguno. */
    private static int nearest(List<ScreenNode> nodes, int start, boolean clickable) {
        int i = start;
        while (i >= 0) {
            ScreenNode n = nodes.get(i);
            if (clickable ? n.clickable : n.scrollable) return i;
            i = n.parent;
        }
        return -1;
    }

    private static String key(Platform platform, String what, int index) {
        return platform.value() + ':' + what + ':' + index;
    }
}
