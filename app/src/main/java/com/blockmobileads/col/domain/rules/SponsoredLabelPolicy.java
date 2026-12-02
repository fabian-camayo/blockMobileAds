package com.blockmobileads.col.domain.rules;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.model.ScreenNode;

import java.util.Locale;
import java.util.Set;

/**
 * Rótulos que las apps ponen a su contenido pagado. Solo cuenta el texto completo del nodo: una frase
 * que contiene la palabra («mi publicidad favorita») nunca dispara una acción.
 */
public final class SponsoredLabelPolicy {

    private static final Set<String> SPONSORED = Set.of(
            "publicidad", "patrocinado", "patrocinada", "contenido patrocinado",
            "promocionado", "promocionada", "anuncio",
            "sponsored", "promoted", "advertisement");

    /** «Ad» solo es un rótulo fiable en YouTube y TikTok; en otras apps aparece en textos de usuario. */
    private static final Set<String> SHORT_SPONSORED = Set.of("ad", "ads");

    private static final Set<String> SKIP = Set.of(
            "omitir", "omitir anuncio", "omitir anuncios", "saltar", "saltar anuncio", "saltar anuncios",
            "skip", "skip ad", "skip ads");

    private SponsoredLabelPolicy() {
    }

    /** Botón de omitir anuncio; solo en YouTube, porque «Omitir» en otras apps salta pasos de configuración. */
    public static boolean isSkipLabel(Platform platform, ScreenNode node) {
        if (platform != Platform.YOUTUBE) return false;
        if (node.viewId != null && node.viewId.contains("skip_ad")) return true;
        return SKIP.contains(normalize(node.text)) || SKIP.contains(normalize(node.description));
    }

    public static boolean isSponsoredLabel(Platform platform, ScreenNode node) {
        return isSponsored(platform, normalize(node.text)) || isSponsored(platform, normalize(node.description));
    }

    private static boolean isSponsored(Platform platform, String label) {
        if (label.isEmpty()) return false;
        if (SPONSORED.contains(label)) return true;
        boolean shortAllowed = platform == Platform.YOUTUBE || platform == Platform.TIKTOK;
        return shortAllowed && SHORT_SPONSORED.contains(label);
    }

    /** Minúsculas, sin separadores decorativos («·», «•»), sin puntuación final y con espacios simples. */
    static String normalize(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).replace('·', ' ').replace('•', ' ').replace(' ', ' ');
        s = s.replaceAll("\\s+", " ").trim();
        while (!s.isEmpty() && ".:!›>".indexOf(s.charAt(s.length() - 1)) >= 0) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }
}
