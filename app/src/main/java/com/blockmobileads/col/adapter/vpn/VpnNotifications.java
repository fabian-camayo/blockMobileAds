package com.blockmobileads.col.adapter.vpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

import com.blockmobileads.col.R;
import com.blockmobileads.col.adapter.ui.ShieldActivity;

/** Notificación persistente del escudo activo, con la acción «Pausar». */
final class VpnNotifications {
    private static final String CHANNEL_ID = "shield";
    private static final int NOTIFICATION_ID = 1;

    private VpnNotifications() {
    }

    static void show(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW));

        PendingIntent open = PendingIntent.getActivity(context, 0,
                new Intent(context, ShieldActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent pause = PendingIntent.getService(context, 1,
                new Intent(context, ShieldVpnService.class).setAction(ShieldVpnService.ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_shield)
                .setColor(context.getColor(R.color.shield_primary))
                .setContentTitle(context.getString(R.string.notif_title))
                .setContentText(context.getString(R.string.notif_text))
                .setContentIntent(open)
                .setOngoing(true)
                .setShowWhen(false)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(context, R.drawable.ic_pause),
                        context.getString(R.string.notif_pause), pause).build())
                .build();
        nm.notify(NOTIFICATION_ID, n);
    }

    static void hide(Context context) {
        context.getSystemService(NotificationManager.class).cancel(NOTIFICATION_ID);
    }
}
