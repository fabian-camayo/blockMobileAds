package com.blockmobileads.col.domain.rules;

import java.util.Locale;

/** Normaliza lo que escribe el usuario (URL, regla de adblock, comodín) a un nombre de dominio. */
public final class DomainNames {

    private DomainNames() {
    }

    public static String normalize(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("||")) s = s.substring(2);
        int scheme = s.indexOf("://");
        if (scheme >= 0) s = s.substring(scheme + 3);
        s = cutAtFirst(s, "/?#^$");
        int at = s.lastIndexOf('@');
        if (at >= 0) s = s.substring(at + 1);
        int colon = s.indexOf(':');
        if (colon >= 0 && s.indexOf(':', colon + 1) < 0) s = s.substring(0, colon);
        while (s.startsWith("*.") || s.startsWith(".")) s = s.substring(s.charAt(0) == '*' ? 2 : 1);
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** Dominio con al menos dos etiquetas válidas; rechaza IP literales porque el TLD no puede ser numérico. */
    public static boolean isValid(String domain) {
        if (domain == null || domain.isEmpty() || domain.length() > ShieldLimits.MAX_DOMAIN_LENGTH) return false;
        String[] labels = domain.split("\\.", -1);
        if (labels.length < 2) return false;
        for (String label : labels) {
            if (!isValidLabel(label)) return false;
        }
        return !labels[labels.length - 1].chars().allMatch(Character::isDigit);
    }

    private static boolean isValidLabel(String label) {
        if (label.isEmpty() || label.length() > ShieldLimits.MAX_LABEL_LENGTH) return false;
        if (label.charAt(0) == '-' || label.charAt(label.length() - 1) == '-') return false;
        for (int i = 0; i < label.length(); i++) {
            char c = label.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    private static String cutAtFirst(String s, String stops) {
        for (int i = 0; i < s.length(); i++) {
            if (stops.indexOf(s.charAt(i)) >= 0) return s.substring(0, i);
        }
        return s;
    }
}
