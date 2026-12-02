package com.blockmobileads.col.adapter.ui;

import android.content.res.ColorStateList;

import com.blockmobileads.col.R;
import com.google.android.material.chip.Chip;

/** Chip de estado con semáforo: siempre icono y texto, nunca solo color. */
final class StatusChips {
    enum Tone { OK, WARN, BAD }

    private StatusChips() {
    }

    static void apply(Chip chip, Tone tone, int textRes) {
        int fg;
        int bg;
        int icon;
        switch (tone) {
            case OK:
                fg = R.color.shield_ok;
                bg = R.color.shield_ok_container;
                icon = R.drawable.ic_status_ok;
                break;
            case WARN:
                fg = R.color.shield_warn;
                bg = R.color.shield_warn_container;
                icon = R.drawable.ic_status_warn;
                break;
            default:
                fg = R.color.shield_bad;
                bg = R.color.shield_bad_container;
                icon = R.drawable.ic_status_bad;
                break;
        }
        chip.setText(textRes);
        chip.setTextColor(chip.getContext().getColor(fg));
        chip.setChipBackgroundColor(ColorStateList.valueOf(chip.getContext().getColor(bg)));
        chip.setChipIconResource(icon);
        chip.setChipIconTint(ColorStateList.valueOf(chip.getContext().getColor(fg)));
    }
}
