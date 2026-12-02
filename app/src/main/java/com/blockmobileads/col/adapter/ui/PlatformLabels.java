package com.blockmobileads.col.adapter.ui;

import com.blockmobileads.col.R;
import com.blockmobileads.col.domain.model.Platform;

/** Nombre e icono de cada plataforma. Iconos genéricos: la app no usa logotipos de marca. */
final class PlatformLabels {

    private PlatformLabels() {
    }

    static int name(Platform platform) {
        switch (platform) {
            case YOUTUBE: return R.string.platform_youtube;
            case INSTAGRAM: return R.string.platform_instagram;
            case FACEBOOK: return R.string.platform_facebook;
            case TIKTOK: return R.string.platform_tiktok;
            default: return R.string.platform_other;
        }
    }

    static int icon(Platform platform) {
        switch (platform) {
            case YOUTUBE: return R.drawable.ic_play_video;
            case INSTAGRAM: return R.drawable.ic_photo_camera;
            case FACEBOOK: return R.drawable.ic_groups;
            case TIKTOK: return R.drawable.ic_music_note;
            default: return R.drawable.ic_public;
        }
    }
}
