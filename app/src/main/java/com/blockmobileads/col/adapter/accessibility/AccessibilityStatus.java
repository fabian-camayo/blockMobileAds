package com.blockmobileads.col.adapter.accessibility;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.view.accessibility.AccessibilityManager;

/** Si el usuario habilitó el filtro en pantalla en los ajustes de accesibilidad del sistema. */
public final class AccessibilityStatus {

    private AccessibilityStatus() {
    }

    public static boolean isEnabled(Context context) {
        AccessibilityManager am = context.getSystemService(AccessibilityManager.class);
        for (AccessibilityServiceInfo info
                : am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            ServiceInfo service = info.getResolveInfo().serviceInfo;
            if (context.getPackageName().equals(service.packageName)
                    && ShieldAccessibilityService.class.getName().equals(service.name)) {
                return true;
            }
        }
        return false;
    }
}
