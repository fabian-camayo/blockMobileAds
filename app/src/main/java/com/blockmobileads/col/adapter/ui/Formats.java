package com.blockmobileads.col.adapter.ui;

import android.content.Context;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Locale;

/** Cifras y fechas en el idioma activo de la app. */
final class Formats {

    private Formats() {
    }

    static String count(Context context, long value) {
        return NumberFormat.getIntegerInstance(locale(context)).format(value);
    }

    /** Fecha corta de un instante ISO-8601; el texto original si no se puede leer. */
    static String date(Context context, String iso) {
        try {
            return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                    .withLocale(locale(context))
                    .format(Instant.parse(iso).atZone(ZoneId.systemDefault()));
        } catch (DateTimeParseException e) {
            return iso;
        }
    }

    private static Locale locale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }
}
