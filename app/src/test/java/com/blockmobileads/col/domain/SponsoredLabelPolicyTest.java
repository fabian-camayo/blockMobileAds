package com.blockmobileads.col.domain;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ScreenNode;
import com.blockmobileads.col.domain.rules.SponsoredLabelPolicy;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class SponsoredLabelPolicyTest {

    private static ScreenNode text(String t) {
        return new ScreenNode(-1, t, null, null, false, false);
    }

    @Test
    public void sponsoredLabelsInSpanishAndEnglish() {
        for (String label : new String[]{"Publicidad", "Patrocinado", "Promocionado", "Sponsored", "Promoted", "Anuncio"}) {
            assertTrue(label, SponsoredLabelPolicy.isSponsoredLabel(Platform.INSTAGRAM, text(label)));
        }
    }

    @Test
    public void decorationsAndCaseAreIgnored() {
        assertTrue(SponsoredLabelPolicy.isSponsoredLabel(Platform.FACEBOOK, text(" · PUBLICIDAD · ")));
        assertTrue(SponsoredLabelPolicy.isSponsoredLabel(Platform.FACEBOOK, text("Sponsored •")));
        assertTrue(SponsoredLabelPolicy.isSponsoredLabel(Platform.TIKTOK,
                new ScreenNode(-1, null, "Patrocinado", null, false, false)));
    }

    @Test
    public void wordInsideSentenceNeverMatches() {
        assertFalse(SponsoredLabelPolicy.isSponsoredLabel(Platform.INSTAGRAM, text("Mi publicidad favorita")));
        assertFalse(SponsoredLabelPolicy.isSponsoredLabel(Platform.TIKTOK, text("Sponsored by nobody")));
    }

    @Test
    public void shortAdLabelOnlyOnYoutubeAndTiktok() {
        assertTrue(SponsoredLabelPolicy.isSponsoredLabel(Platform.YOUTUBE, text("Ad")));
        assertTrue(SponsoredLabelPolicy.isSponsoredLabel(Platform.TIKTOK, text("Ad")));
        assertFalse(SponsoredLabelPolicy.isSponsoredLabel(Platform.INSTAGRAM, text("Ad")));
        assertFalse(SponsoredLabelPolicy.isSponsoredLabel(Platform.FACEBOOK, text("Ad")));
    }

    @Test
    public void skipButtonOnlyOnYoutube() {
        assertTrue(SponsoredLabelPolicy.isSkipLabel(Platform.YOUTUBE, text("Omitir anuncio")));
        assertTrue(SponsoredLabelPolicy.isSkipLabel(Platform.YOUTUBE, text("Skip ads")));
        assertTrue(SponsoredLabelPolicy.isSkipLabel(Platform.YOUTUBE,
                new ScreenNode(-1, null, null, "com.google.android.youtube:id/skip_ad_button", true, false)));
        assertFalse(SponsoredLabelPolicy.isSkipLabel(Platform.INSTAGRAM, text("Omitir")));
        assertFalse(SponsoredLabelPolicy.isSkipLabel(Platform.YOUTUBE, text("Omitir introducción del vídeo")));
    }
}
