package lol.stripes.groot;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/* JADX INFO: loaded from: classes.dex */
final class Sys {
    private static final Map<String, Drawable> ICONS = new ConcurrentHashMap();
    static final String SETTINGS = "com.android.settings";

    static final class App {
        Drawable icon;
        final String name;
        final String pkg;
        final boolean system;

        App(String str, String str2, boolean z) {
            this.name = str;
            this.pkg = str2;
            this.system = z;
        }
    }

    private Sys() {
    }

    static List<App> apps(Context context) {
        PackageManager packageManager = context.getPackageManager();
        ArrayList arrayList = new ArrayList();
        for (ApplicationInfo applicationInfo : packageManager.getInstalledApplications(0)) {
            if (!applicationInfo.packageName.equals(context.getPackageName())) {
                CharSequence applicationLabel = packageManager.getApplicationLabel(applicationInfo);
                arrayList.add(new App(applicationLabel == null ? applicationInfo.packageName : applicationLabel.toString(), applicationInfo.packageName, (applicationInfo.flags & 1) != 0));
            }
        }
        Collections.sort(arrayList, new Comparator() { // from class: lol.stripes.groot.Sys$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((Sys.App) obj).name.compareToIgnoreCase(((Sys.App) obj2).name);
            }
        });
        return arrayList;
    }

    static int enableWirelessDebugging(Context context) {
        try {
            if (Settings.Global.getInt(context.getContentResolver(), "adb_wifi_enabled", 0) == 1) {
                return 1;
            }
            Settings.Global.putInt(context.getContentResolver(), "adb_wifi_enabled", 1);
            return Settings.Global.getInt(context.getContentResolver(), "adb_wifi_enabled", 0) == 1 ? 1 : 0;
        } catch (Exception e) {
            return -1;
        }
    }

    static Drawable iconFor(Context context, String str) {
        Drawable drawable = ICONS.get(str);
        if (drawable != null) {
            return drawable;
        }
        try {
            Drawable applicationIcon = context.getPackageManager().getApplicationIcon(str);
            if (applicationIcon != null) {
                ICONS.put(str, applicationIcon);
            }
            return applicationIcon;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    static boolean installed(Context context, String str) {
        try {
            context.getPackageManager().getPackageInfo(str, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static boolean launch(Context context, String str) {
        try {
            Intent launchIntentForPackage = context.getPackageManager().getLaunchIntentForPackage(str);
            if (launchIntentForPackage == null) {
                return false;
            }
            launchIntentForPackage.addFlags(268435456);
            context.startActivity(launchIntentForPackage);
            return true;
        } catch (RuntimeException e) {
            Log.w("fsh", "could not open " + str, e);
            return false;
        }
    }

    static boolean launchable(Context context, String str) {
        return context.getPackageManager().getLaunchIntentForPackage(str) != null;
    }

    static boolean openAppInfo(Context context, String str) {
        return start(context, new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.fromParts("package", str, null)).setPackage(SETTINGS));
    }

    static boolean openDeveloperSettings(Context context) {
        Intent intent = new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS").setPackage(SETTINGS);
        if (start(context, intent)) {
            return true;
        }
        ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, 0);
        if (resolveInfoResolveActivity == null || resolveInfoResolveActivity.activityInfo == null) {
            return start(context, new Intent().setClassName(SETTINGS, "com.android.settings.Settings$DevelopmentSettingsDashboardActivity"));
        }
        return false;
    }

    static boolean openWirelessDebugging(Context context) {
        Bundle bundle = new Bundle();
        bundle.putString(":settings:fragment_args_key", "toggle_adb_wireless");
        if (start(context, new Intent("android.service.quicksettings.action.QS_TILE_PREFERENCES").setPackage(SETTINGS).putExtra("android.intent.extra.COMPONENT_NAME", new ComponentName(SETTINGS, "com.android.settings.development.qstile.DevelopmentTiles$WirelessDebugging"))) || start(context, new Intent().setClassName(SETTINGS, "com.android.settings.Settings$DevelopmentSettingsDashboardActivity").putExtra(":settings:fragment_args_key", "toggle_adb_wireless").putExtra(":settings:show_fragment_args", bundle))) {
            return true;
        }
        return start(context, new Intent("android.settings.APPLICATION_DEVELOPMENT_SETTINGS").setPackage(SETTINGS).putExtra(":settings:fragment_args_key", "toggle_adb_wireless").putExtra(":settings:show_fragment_args", bundle));
    }

    private static boolean start(Context context, Intent intent) {
        if (!(intent.getComponent() != null && SETTINGS.equals(intent.getComponent().getPackageName()))) {
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent, 0);
            if (resolveInfoResolveActivity == null || resolveInfoResolveActivity.activityInfo == null) {
                Log.w("fsh", "nothing answers " + String.valueOf(intent));
                return false;
            }
            if (resolveInfoResolveActivity.activityInfo.name != null && resolveInfoResolveActivity.activityInfo.name.endsWith("DevelopmentSettingsDisabledActivity")) {
                Log.w("fsh", "developer options are still off");
                return false;
            }
            if (!SETTINGS.equals(resolveInfoResolveActivity.activityInfo.packageName)) {
                Log.w("fsh", "refused: " + resolveInfoResolveActivity.activityInfo.packageName + " is not com.android.settings");
                return false;
            }
        }
        try {
            context.startActivity(intent.addFlags(((context instanceof Activity) && ((Activity) context).isInMultiWindowMode()) ? 268472320 : 268468224));
            return true;
        } catch (RuntimeException e) {
            Log.w("fsh", "could not open " + String.valueOf(intent), e);
            return false;
        }
    }
}
