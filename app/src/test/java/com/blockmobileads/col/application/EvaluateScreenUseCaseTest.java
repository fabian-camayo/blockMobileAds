package com.blockmobileads.col.application;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ScreenAction;
import com.blockmobileads.col.domain.model.ScreenNode;
import com.blockmobileads.col.fakes.InMemoryPreferencesStore;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public final class EvaluateScreenUseCaseTest {

    private final ShieldSettingsUseCase settings = new ShieldSettingsUseCase(new InMemoryPreferencesStore());
    private final EvaluateScreenUseCase evaluate = new EvaluateScreenUseCase(settings);

    @Before
    public void shieldOn() {
        settings.setEnabled(true);
    }

    /** Feed desplazable (0) › publicación (1) › cabecera (2) › rótulo (3). */
    private static List<ScreenNode> feedWithLabel(String label) {
        return Arrays.asList(
                new ScreenNode(-1, null, null, "feed", false, true),
                new ScreenNode(0, null, null, "post", true, false),
                new ScreenNode(1, null, null, "header", false, false),
                new ScreenNode(2, label, null, null, false, false));
    }

    @Test
    public void sponsoredPostScrollsNearestScrollableAncestor() {
        ScreenAction a = evaluate.evaluate(Platform.INSTAGRAM, feedWithLabel("Publicidad"), 1000);
        assertEquals(ScreenAction.Type.SCROLL, a.type);
        assertEquals(0, a.nodeIndex);
    }

    @Test
    public void fullScreenFeedWithoutScrollableSwipes() {
        List<ScreenNode> nodes = Arrays.asList(
                new ScreenNode(-1, null, null, null, false, false),
                new ScreenNode(0, "Patrocinado", null, null, false, false));
        assertEquals(ScreenAction.Type.SWIPE, evaluate.evaluate(Platform.TIKTOK, nodes, 1000).type);
    }

    @Test
    public void youtubePlayerLabelWithoutFeedDoesNothing() {
        List<ScreenNode> nodes = Arrays.asList(
                new ScreenNode(-1, null, null, null, false, false),
                new ScreenNode(0, "Anuncio", null, null, false, false));
        assertEquals(ScreenAction.Type.NONE, evaluate.evaluate(Platform.YOUTUBE, nodes, 1000).type);
    }

    @Test
    public void skipButtonClicksNearestClickableAndBeatsSponsored() {
        List<ScreenNode> nodes = Arrays.asList(
                new ScreenNode(-1, null, null, null, false, true),
                new ScreenNode(0, "Anuncio", null, null, false, false),
                new ScreenNode(0, null, null, "skip_container", true, false),
                new ScreenNode(2, "Omitir anuncio", null, null, false, false));
        ScreenAction a = evaluate.evaluate(Platform.YOUTUBE, nodes, 1000);
        assertEquals(ScreenAction.Type.CLICK, a.type);
        assertEquals(2, a.nodeIndex);
    }

    @Test
    public void sentenceContainingWordDoesNothing() {
        assertEquals(ScreenAction.Type.NONE,
                evaluate.evaluate(Platform.INSTAGRAM, feedWithLabel("Mi publicidad favorita"), 1000).type);
    }

    @Test
    public void pausedShieldOrDisabledPlatformDoesNothing() {
        settings.setPlatformEnabled(Platform.INSTAGRAM, false);
        assertEquals(ScreenAction.Type.NONE, evaluate.evaluate(Platform.INSTAGRAM, feedWithLabel("Publicidad"), 1000).type);
        settings.setPlatformEnabled(Platform.INSTAGRAM, true);
        settings.setEnabled(false);
        assertEquals(ScreenAction.Type.NONE, evaluate.evaluate(Platform.INSTAGRAM, feedWithLabel("Publicidad"), 1000).type);
        assertEquals(ScreenAction.Type.NONE, evaluate.evaluate(null, feedWithLabel("Publicidad"), 1000).type);
    }

    @Test
    public void sameLabelIsNotRepeatedWithinGuardWindow() {
        assertEquals(ScreenAction.Type.SCROLL, evaluate.evaluate(Platform.FACEBOOK, feedWithLabel("Sponsored"), 1000).type);
        assertEquals(ScreenAction.Type.NONE, evaluate.evaluate(Platform.FACEBOOK, feedWithLabel("Sponsored"), 2500).type);
        assertEquals(ScreenAction.Type.SCROLL, evaluate.evaluate(Platform.FACEBOOK, feedWithLabel("Sponsored"), 3100).type);
    }
}
