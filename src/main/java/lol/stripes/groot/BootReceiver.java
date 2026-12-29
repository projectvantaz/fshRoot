package lol.stripes.groot;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/* JADX INFO: loaded from: classes.dex */
public final class BootReceiver extends BroadcastReceiver {
    static final String EXTRA_AUTOROOT = "lol.stripes.groot.AUTOROOT";
    static final String EXTRA_BOOT = "lol.stripes.groot.BOOT";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !"android.intent.action.BOOT_COMPLETED".equals(intent.getAction())) {
            return;
        }
        Policy policy = new Policy(context);
        if (policy.autoRoot() && policy.setupDone()) {
            Sys.enableWirelessDebugging(context);
            try {
                Intent intent2 = new Intent(context, (Class<?>) MainActivity.class);
                intent2.addFlags(335544320);
                intent2.putExtra(EXTRA_AUTOROOT, true);
                intent2.putExtra(EXTRA_BOOT, true);
                context.startActivity(intent2);
            } catch (RuntimeException e) {
                Log.w("fsh", "could not open fsh at start", e);
            }
        }
    }
}
