package lol.stripes.groot;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.Uri;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/* JADX INFO: loaded from: classes.dex */
public class MainActivity extends Activity {
    private static final Tool[] TOOLS = {new Tool("files", "Files", "Browse the headset storage", R.drawable.ic_file), new Tool("procs", "Processes", "See what is running", R.drawable.ic_procs), new Tool("logs", "Live logs", "Read the system log", R.drawable.ic_logs), new Tool("device", "Device", "Memory, storage and uptime", R.drawable.ic_device), new Tool("freeze", "Freeze apps", "Turn an app off without uninstalling", R.drawable.ic_freeze), new Tool("onroot", "On root", "Commands that run when you take root", R.drawable.ic_onroot), new Tool("hide", "Root hiding", "Keep root away from other apps", R.drawable.ic_hide), new Tool("tweaks", "Bypasses", "All 20 Tiramisu tweaks", R.drawable.ic_tweaks), new Tool("pc", "PC connection", "Use adb from your computer", R.drawable.ic_pc), new Tool("history", "Root history", "What fsh did and allowed", R.drawable.ic_history), new Tool("power", "Restart", "Restart, recovery or bootloader", R.drawable.ic_power), new Tool("deroot", "Deroot", "Remove root and fsh, then restart", R.drawable.ic_power)};
    private LinearLayout appList;
    private TextView appsCount;
    private boolean autoRootPending;
    private boolean bootAsk;
    private boolean bootPromptShown;
    private boolean connBusy;
    private boolean connWatchOn;
    private FrameLayout content;
    private boolean hideChecking;
    private boolean hideEngineActive;
    private boolean hideEngineArmed;
    private boolean inSetup;
    private boolean mainStarted;
    private LinearLayout nav;
    private boolean onlySuperuser;
    private boolean pairBusy;
    private boolean pairDone;
    private boolean pairManual;
    private Runnable pairPaint;
    private TextView pairPortLine;
    private boolean pairWatchOn;
    private Policy policy;
    private boolean rootBusy;
    private ScrollView rootLogScroll;
    private TextView rootLogView;
    private boolean rooted;
    private boolean shellRoot;
    private ImageView soundIcon;
    private SoundEngine sound;
    private int termAt;
    private ScrollView termScroll;
    private TextView termView;
    private BroadcastReceiver watcher;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ExecutorService icons = Executors.newFixedThreadPool(2, new ThreadFactory() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda4
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            return MainActivity.lambda$new$0(runnable);
        }
    });
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Tab> tabs = new ArrayList();
    private String page = "home";
    private boolean sounds = true;
    private List<Sys.App> apps = new ArrayList();
    private String search = "";
    private final StringBuilder termOut = new StringBuilder();
    private final List<String> termHistory = new ArrayList();
    private final Runnable appsReload = new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda5
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.loadApps();
        }
    };
    private int setupAt = -1;
    private String pairNote = "";
    private String pairCode = "";
    private String pairPortText = "";
    private String pairSearchError = "";
    private final StringBuilder rootLog = new StringBuilder();
    private String rootHeadline = "";
    private String rootState = "Checking…";
    private String hideState = "Checking…";
    private String hideRaw = "";

    /* JADX INFO: renamed from: lol.stripes.groot.MainActivity$1, reason: invalid class name */
    class AnonymousClass1 implements Adb.Watcher {
        AnonymousClass1() {
        }

        /* JADX INFO: renamed from: lambda$onConnected$1$lol-stripes-groot-MainActivity$1, reason: not valid java name */
        /* synthetic */ void m1611lambda$onConnected$1$lolstripesgrootMainActivity$1() {
            MainActivity.this.grantStartPermissions();
        }

        @Override // lol.stripes.groot.Adb.Watcher
        public void onConnected(boolean z) {
            MainActivity.this.connBusy = false;
            if (z) {
                MainActivity.this.pairDone = true;
                MainActivity.this.policy.paired(true);
                MainActivity.this.pairNote = "";
                if (MainActivity.this.pairWatchOn) {
                    MainActivity.this.pairWatchOn = false;
                    Adb.stopPairingWatch();
                }
                if (MainActivity.this.policy.setupDone()) {
                    MainActivity.this.checkRoot(false);
                }
                MainActivity.this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass1.this.m1611lambda$onConnected$1$lolstripesgrootMainActivity$1();
                    }
                });
                MainActivity.this.maybeAutoRoot();
            } else if (MainActivity.this.pairDone) {
                MainActivity.this.pairNote = "The ADB link closed. fsh reconnects by itself while Wireless debugging is on.";
            }
            if (MainActivity.this.inSetup) {
                MainActivity.this.setupStep(MainActivity.this.setupAt);
            }
        }

        @Override // lol.stripes.groot.Adb.Watcher
        public void onConnectionPort(Integer num) {
            MainActivity.this.connBusy = num != null;
            MainActivity.this.pairChanged();
        }

        @Override // lol.stripes.groot.Adb.Watcher
        public void onLog(String str) {
        }

        @Override // lol.stripes.groot.Adb.Watcher
        public void onPairingError(String str) {
            MainActivity.this.pairSearchError = str;
            MainActivity.this.pairWatchOn = false;
            if (MainActivity.this.inSetup && MainActivity.this.setupAt == 2 && MainActivity.this.pairPortLine != null) {
                MainActivity.this.paintPairLine();
                Handler handler = MainActivity.this.ui;
                final MainActivity mainActivity = MainActivity.this;
                handler.postDelayed(new Runnable() { // from class: lol.stripes.groot.MainActivity$1$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        mainActivity.retryPairWatch();
                    }
                }, 2000L);
            }
        }

        @Override // lol.stripes.groot.Adb.Watcher
        public void onPairingPort(Integer num) {
            MainActivity.this.pairSearchError = "";
            MainActivity.this.pairChanged();
        }
    }

    private static final class Tab {
        View bar;
        ImageView icon;
        String id;
        TextView label;
        View view;

        private Tab() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Tool {
        final String desc;
        final int icon;
        final String id;
        final String label;

        Tool(String str, String str2, String str3, int i) {
            this.id = str;
            this.label = str2;
            this.desc = str3;
            this.icon = i;
        }
    }

    private void addRule(LinearLayout linearLayout) {
        View viewRule = Ui.rule(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1.0f));
        layoutParams.leftMargin = Ui.dp(this, 10.0f);
        layoutParams.rightMargin = Ui.dp(this, 10.0f);
        linearLayout.addView(viewRule, layoutParams);
    }

    private void addTab(final String str, String str2, int i) {
        Tab tab = new Tab();
        tab.id = str;
        FrameLayout cell = new FrameLayout(this);
        cell.setBackgroundResource(R.drawable.row_ripple);
        tab.icon = Ui.icon(this, i, 22, Ui.MUTED);
        cell.addView(tab.icon, new FrameLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f), 17));
        tab.bar = new View(this);
        cell.addView(tab.bar, new FrameLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 2.0f), 81));
        cell.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda27
            @Override
            public final void onClick(View view) {
                MainActivity.this.m1519lambda$addTab$6$lolstripesgrootMainActivity(str, view);
            }
        });
        cell.setFocusable(true);
        cell.setClickable(true);
        tab.view = cell;
        this.tabs.add(tab);
        this.nav.addView(cell, new LinearLayout.LayoutParams(Ui.dp(this, 56.0f), Ui.dp(this, 56.0f)));
        paintTab(tab, false);
    }

    private void addTop(LinearLayout linearLayout, View view, int i) {
        LinearLayout.LayoutParams layoutParamsWide = wide();
        layoutParamsWide.topMargin = Ui.dp(this, i);
        linearLayout.addView(view, layoutParamsWide);
    }

    private void afterRoot() {
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda58
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1520lambda$afterRoot$24$lolstripesgrootMainActivity();
            }
        });
        final Hider.Status statusSync = Hider.sync(this, this.policy);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda59
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1521lambda$afterRoot$25$lolstripesgrootMainActivity(statusSync);
            }
        });
        final String strApplyEnabled = Tweaks.applyEnabled(this.policy);
        if (!strApplyEnabled.isEmpty()) {
            this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda60
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1522lambda$afterRoot$26$lolstripesgrootMainActivity(strApplyEnabled);
                }
            });
        }
        if (this.policy.hideOn()) {
            String strStealth = Hider.stealth();
            if (strStealth != null && strStealth.contains("kumper_stealth=ok") && strStealth.contains("kumper_hide_list=enforced")) {
                this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda61
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.m1523lambda$afterRoot$27$lolstripesgrootMainActivity();
                    }
                });
            } else {
                this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda62
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.m1524lambda$afterRoot$28$lolstripesgrootMainActivity();
                    }
                });
            }
        }
        grantStartPermissions();
        if (Sys.enableWirelessDebugging(this) < 0) {
            Shell.run(true, "settings put global adb_wifi_enabled 1");
        }
        final boolean zInstalled = Sys.installed(this, "com.stripes.bypass");
        final boolean z = statusSync.ok && statusSync.engineActive();
        final boolean z2 = statusSync.ok && statusSync.engineArmed();
        this.policy.note("fsh rooted the headset");
        if (statusSync.ok && this.policy.hideOn() && !statusSync.engineActive()) {
            this.policy.note("KumperHide armed; apps were not restarted");
            this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda63
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1525lambda$afterRoot$29$lolstripesgrootMainActivity(z2);
                }
            });
        }
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda64
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1526lambda$afterRoot$30$lolstripesgrootMainActivity(zInstalled, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: appendRootLog, reason: merged with bridge method [inline-methods] */
    public void m1595lambda$startRootFlow$19$lolstripesgrootMainActivity(String str) {
        this.rootLog.append(str).append('\n');
        if (this.rootLogView != null) {
            this.rootLogView.setText(this.rootLog.toString());
        }
        if (this.rootLogScroll != null) {
            this.rootLogScroll.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda54
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1527lambda$appendRootLog$31$lolstripesgrootMainActivity();
                }
            });
        }
    }

    private View appsPage() {
        LinearLayout linearLayoutPageBox = pageBox();
        linearLayoutPageBox.addView(pageHead("Apps", "Choose which apps may use superuser. New installs show up by themselves."), wide());
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(0, Ui.dp(this, 16.0f), 0, Ui.dp(this, 10.0f));
        final LinearLayout linearLayoutRowBox2 = Ui.rowBox(this);
        linearLayoutRowBox2.setBackground(Ui.box(Ui.SURFACE, Ui.LINE2, Ui.dp(this, 9.0f)));
        linearLayoutRowBox2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 2.0f), Ui.dp(this, 8.0f), Ui.dp(this, 2.0f));
        linearLayoutRowBox2.addView(Ui.icon(this, R.drawable.ic_search, 20, Ui.FAINT));
        EditText editTextField = Ui.field(this, "Search apps");
        editTextField.setBackground(null);
        editTextField.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), 0, Ui.dp(this, 10.0f));
        editTextField.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda55
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                MainActivity.this.m1528lambda$appsPage$34$lolstripesgrootMainActivity(linearLayoutRowBox2, view, z);
            }
        });
        editTextField.setText(this.search);
        editTextField.setSelection(this.search.length());
        editTextField.addTextChangedListener(new TextWatcher() { // from class: lol.stripes.groot.MainActivity.3
            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                MainActivity.this.search = editable.toString();
                MainActivity.this.fillAppList();
            }

            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }
        });
        linearLayoutRowBox2.addView(editTextField, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRowBox.addView(linearLayoutRowBox2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(this, "All");
        Button button2 = Ui.button(this, "Superuser");
        Ui.pill(this, button, !this.onlySuperuser);
        Ui.pill(this, button2, this.onlySuperuser);
        button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda56
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1529lambda$appsPage$35$lolstripesgrootMainActivity(view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda57
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1530lambda$appsPage$36$lolstripesgrootMainActivity(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 8.0f);
        linearLayoutRowBox.addView(button, layoutParams);
        linearLayoutRowBox.addView(button2, layoutParams);
        linearLayoutPageBox.addView(linearLayoutRowBox, wide());
        this.appsCount = Ui.text(this, "", 13, Ui.MUTED);
        linearLayoutPageBox.addView(this.appsCount, wide());
        this.appList = Ui.card(this);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(this.appList);
        linearLayoutPageBox.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        fillAppList();
        return linearLayoutPageBox;
    }

    private void askWirelessAtBoot() {
        int i;
        if (!this.bootAsk || this.bootPromptShown) {
            return;
        }
        if (!this.policy.setupDone() || this.rooted) {
            this.bootPromptShown = true;
            return;
        }
        if (Adb.connected()) {
            return;
        }
        try {
            i = Settings.Global.getInt(getContentResolver(), "adb_wifi_enabled", 0);
        } catch (Exception e) {
            i = 0;
        }
        if (i == 1) {
            return;
        }
        if ((checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS") == 0) && Sys.enableWirelessDebugging(this) >= 0) {
            this.bootPromptShown = true;
        } else {
            this.bootPromptShown = true;
            new AlertDialog.Builder(this).setTitle("Turn on Wireless debugging").setMessage("fsh opened at headset start. Turn on Wireless debugging so fsh can connect and take root.").setNegativeButton("Later", (DialogInterface.OnClickListener) null).setPositiveButton("Open Wireless debugging", new DialogInterface.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda8
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    MainActivity.this.m1531lambda$askWirelessAtBoot$18$lolstripesgrootMainActivity(dialogInterface, i2);
                }
            }).show();
        }
    }

    private View brandHeader() {
        FrameLayout brand = new FrameLayout(this);
        brand.setBackgroundResource(R.drawable.row_ripple);
        brand.addView(logoMark(40), new FrameLayout.LayoutParams(Ui.dp(this, 40.0f), Ui.dp(this, 40.0f), 17));
        brand.setClickable(true);
        brand.setFocusable(true);
        brand.setOnClickListener(v -> {
            click(v);
            show("home");
        });
        return brand;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkRoot(final boolean z) {
        final boolean z2 = this.rooted;
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1533lambda$checkRoot$12$lolstripesgrootMainActivity(z2, z);
            }
        });
    }

    private void click(View view) {
        if (this.sounds && this.sound != null) {
            this.sound.playClick();
        }
    }

    private void derootTool(LinearLayout linearLayout) {
        TextView textViewText = Ui.text(this, "Removes the root runtime and its files, uninstalls fsh and all its data, then restarts the headset. Root, root hiding, root superuser for every app and any root leftovers go away. This can not be undone.", 13, Ui.MUTED);
        textViewText.setLineSpacing(0.0f, 1.15f);
        textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
        linearLayout.addView(textViewText, wide());
        LinearLayout linearLayoutCard = Ui.card(this);
        final Button button = Ui.button(this, "Deroot, remove fsh and restart");
        button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1537lambda$derootTool$88$lolstripesgrootMainActivity(button, view);
            }
        });
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(0, Ui.dp(this, 6.0f), 0, Ui.dp(this, 6.0f));
        linearLayoutRowBox.addView(button);
        linearLayoutCard.addView(linearLayoutRowBox, wide());
        linearLayout.addView(linearLayoutCard, wide());
    }

    private Button developerButton() {
        Button button = Ui.button(this, "Developer settings");
        button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda79
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1538lambda$developerButton$15$lolstripesgrootMainActivity(view);
            }
        });
        return button;
    }

    private void deviceTool(LinearLayout linearLayout) {
        LinearLayout linearLayoutCodePanel = Ui.codePanel(this);
        final TextView textViewMono = Ui.mono(this, "Reading…", 12, Ui.CODE_TEXT);
        linearLayoutCodePanel.addView(textViewMono, wide());
        linearLayout.addView(linearLayoutCodePanel, wide());
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda96
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1539lambda$deviceTool$56$lolstripesgrootMainActivity(textViewMono);
            }
        });
    }

    private void filesTool(final LinearLayout linearLayout, final String str) {
        linearLayout.removeAllViews();
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
        linearLayoutRowBox.addView(Ui.icon(this, R.drawable.ic_folder, 18, Ui.LEAF));
        TextView textViewMono = Ui.mono(this, str, 13, Ui.MUTED);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 8.0f);
        linearLayoutRowBox.addView(textViewMono, layoutParams);
        linearLayout.addView(linearLayoutRowBox, wide());
        final LinearLayout linearLayoutCard = Ui.card(this);
        linearLayout.addView(linearLayoutCard, wide());
        TextView textViewText = Ui.text(this, "Reading…", 14, Ui.MUTED);
        textViewText.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f));
        linearLayoutCard.addView(textViewText, wide());
        final boolean z = this.rooted;
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1543lambda$filesTool$54$lolstripesgrootMainActivity(z, str, linearLayoutCard, linearLayout);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fillAppList() {
        String str;
        if (this.appList == null) {
            return;
        }
        this.appList.removeAllViews();
        String lowerCase = this.search.trim().toLowerCase(Locale.US);
        ArrayList<Sys.App> arrayList = new ArrayList();
        for (Sys.App app : this.apps) {
            boolean zHas = this.policy.has(app.pkg);
            if (!this.onlySuperuser || zHas) {
                if (lowerCase.isEmpty() || app.name.toLowerCase(Locale.US).contains(lowerCase) || app.pkg.toLowerCase(Locale.US).contains(lowerCase)) {
                    arrayList.add(app);
                }
            }
        }
        if (this.appsCount != null) {
            if (this.apps.isEmpty()) {
                this.appsCount.setText("");
            } else {
                Iterator<Sys.App> it = this.apps.iterator();
                int i = 0;
                while (it.hasNext()) {
                    if (this.policy.has(it.next().pkg)) {
                        i++;
                    }
                }
                this.appsCount.setText(arrayList.size() + (arrayList.size() == 1 ? " app" : " apps") + " · " + i + " with superuser");
            }
        }
        if (arrayList.isEmpty()) {
            if (this.apps.isEmpty()) {
                str = "Reading the app list…";
            } else if (lowerCase.isEmpty()) {
                str = this.onlySuperuser ? "No app has superuser yet. Turn an app on in All to give it superuser." : "No apps found.";
            } else {
                str = "No app matches that.";
            }
            TextView textViewText = Ui.text(this, str, 14, Ui.MUTED);
            textViewText.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 22.0f), Ui.dp(this, 14.0f), Ui.dp(this, 22.0f));
            this.appList.addView(textViewText, wide());
            return;
        }
        int i2 = 0;
        for (final Sys.App app2 : arrayList) {
            final Ui.Switch r7 = new Ui.Switch(this, this.policy.has(app2.pkg));
            LinearLayout linearLayoutListRow = Ui.listRow(this, null, app2.name, app2.pkg, r7);
            final ImageView imageView = new ImageView(this);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 36.0f), Ui.dp(this, 36.0f));
            layoutParams.rightMargin = Ui.dp(this, 13.0f);
            imageView.setImageDrawable(app2.icon);
            linearLayoutListRow.addView(imageView, 0, layoutParams);
            if (app2.icon == null && !this.icons.isShutdown()) {
                final Context applicationContext = getApplicationContext();
                this.icons.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda91
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.m1544lambda$fillAppList$38$lolstripesgrootMainActivity(applicationContext, app2, imageView);
                    }
                });
            }
            View.OnClickListener onClickListener = new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda92
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1547lambda$fillAppList$41$lolstripesgrootMainActivity(app2, r7, view);
                }
            };
            linearLayoutListRow.setOnClickListener(onClickListener);
            r7.setOnClickListener(onClickListener);
            Ui.ripple(linearLayoutListRow);
            this.appList.addView(linearLayoutListRow, wide());
            if (i2 < arrayList.size() - 1) {
                addRule(this.appList);
            }
            i2++;
        }
    }

    private void freezeTool(LinearLayout linearLayout) {
        TextView textViewText = Ui.text(this, this.rooted ? "A frozen app stays installed but cannot run." : "Take root on the Home screen first.", 13, Ui.MUTED);
        int i = 0;
        textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
        linearLayout.addView(textViewText, wide());
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayout.addView(linearLayoutCard, wide());
        for (final Sys.App app : this.apps) {
            if (!app.system) {
                if (i > 0) {
                    addRule(linearLayoutCard);
                }
                final Button button = Ui.button(this, "Freeze");
                LinearLayout linearLayoutListRow = Ui.listRow(this, app.icon, app.name, app.pkg, button);
                linearLayoutListRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda38
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        button.performClick();
                    }
                });
                button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda39
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1550lambda$freezeTool$60$lolstripesgrootMainActivity(button, app, view);
                    }
                });
                linearLayoutCard.addView(linearLayoutListRow, wide());
                i++;
            }
        }
        if (i == 0) {
            TextView textViewText2 = Ui.text(this, "No third-party apps yet.", 14, Ui.MUTED);
            textViewText2.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f));
            linearLayoutCard.addView(textViewText2, wide());
        }
    }

    private LinearLayout.LayoutParams gap() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 10.0f);
        return layoutParams;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void grantStartPermissions() {
        String packageName = getPackageName();
        if (Adb.connected()) {
            try {
                Adb.shell("appops set " + packageName + " SYSTEM_ALERT_WINDOW allow; pm grant " + packageName + " android.permission.WRITE_SECURE_SETTINGS", 10000);
            } catch (Exception e) {
            }
        }
        if (Shell.haveRoot()) {
            Shell.run(true, "appops set " + packageName + " SYSTEM_ALERT_WINDOW allow");
            Shell.run(true, "pm grant " + packageName + " android.permission.WRITE_SECURE_SETTINGS");
        }
    }

    private TextView help(String str) {
        TextView textViewText = Ui.text(this, str, 14, Ui.MUTED);
        textViewText.setLineSpacing(0.0f, 1.2f);
        return textViewText;
    }

    private void hideTool(LinearLayout linearLayout) {
        String str;
        linearLayout.removeAllViews();
        if (!this.rooted) {
            TextView textViewText = Ui.text(this, "Take root on the Home screen first. Root hiding uses fsh's built-in KumperHide engine and hide list, so it needs root.", 13, Ui.MUTED);
            textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
            linearLayout.addView(textViewText, wide());
        }
        final Ui.Switch r0 = new Ui.Switch(this, this.policy.hideOn());
        LinearLayout linearLayoutListRow = Ui.listRow(this, null, "Hide root from apps", "Apps without superuser go on the hide list", r0);
        r0.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda73
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1552lambda$hideTool$65$lolstripesgrootMainActivity(r0, view);
            }
        });
        linearLayoutListRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda74
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                r0.performClick();
            }
        });
        Ui.ripple(linearLayoutListRow);
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayoutCard.addView(linearLayoutListRow, wide());
        linearLayout.addView(linearLayoutCard, wide());
        LinearLayout linearLayoutCard2 = Ui.card(this);
        if (this.rooted) {
            boolean zStartsWith = this.hideState.startsWith("On");
            linearLayoutCard2.addView(statusRow("Root hiding", this.hideState, (zStartsWith && this.hideEngineActive) ? Ui.LEAF : Ui.MUTED), wide());
            addRule(linearLayoutCard2);
            if (this.hideEngineActive) {
                str = "Active";
            } else {
                str = this.hideEngineArmed ? "Armed, not active in running apps" : "Not active";
            }
            linearLayoutCard2.addView(statusRow("KumperHide", str, this.hideEngineActive ? Ui.LEAF : Ui.MUTED), wide());
            addRule(linearLayoutCard2);
            linearLayoutCard2.addView(statusRow("Hide list", zStartsWith ? "Enforced" : "Off", zStartsWith ? Ui.LEAF : Ui.MUTED), wide());
        } else {
            linearLayoutCard2.addView(statusRow("Root hiding", this.policy.hideOn() ? "On with root" : "Off", this.policy.hideOn() ? Ui.LEAF : Ui.MUTED), wide());
        }
        addTop(linearLayout, linearLayoutCard2, 12);
        TextView textViewText2 = Ui.text(this, "An app with superuser is taken off the hide list and its root calls are allowed. An app without superuser goes on the hide list and its root calls are refused. fsh itself and Stripes Bypass always keep superuser. Meta App Safety goes on the hide list too, so games that ask it (Gilla, Animal Company and others) see no root when the app that answers them runs under KumperHide. fsh never restarts the headset, the VR shell or apps: KumperHide is armed for new zygotes, so apps that are already running (Meta App Safety included) are not hidden until a zygote with KumperHide starts. fsh runs on the stock kernel: it does not change the kernel or the boot partition.", 13, Ui.MUTED);
        textViewText2.setLineSpacing(0.0f, 1.15f);
        addTop(linearLayout, textViewText2, 14);
        if (this.rooted) {
            LinearLayout linearLayoutRowBox = Ui.rowBox(this);
            linearLayoutRowBox.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
            final Button button = Ui.button(this, "Apply now");
            button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda75
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1555lambda$hideTool$69$lolstripesgrootMainActivity(button, view);
                }
            });
            linearLayoutRowBox.addView(button);
            linearLayout.addView(linearLayoutRowBox, wide());
            if (this.hideRaw.isEmpty()) {
                return;
            }
            LinearLayout linearLayoutCodePanel = Ui.codePanel(this);
            TextView textViewMono = Ui.mono(this, this.hideRaw, 11, Ui.CODE_TEXT);
            textViewMono.setTextIsSelectable(true);
            linearLayoutCodePanel.addView(textViewMono, wide());
            addTop(linearLayout, linearLayoutCodePanel, 14);
        }
    }

    private void historyTool(LinearLayout linearLayout) {
        List<String[]> listHistory = this.policy.history();
        if (listHistory.isEmpty()) {
            TextView textViewText = Ui.text(this, "Nothing yet. Root actions and app changes show up here.", 13, Ui.MUTED);
            textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, 0);
            linearLayout.addView(textViewText, wide());
            return;
        }
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayout.addView(linearLayoutCard, wide());
        for (int i = 0; i < listHistory.size(); i++) {
            String[] strArr = listHistory.get(i);
            if (i > 0) {
                addRule(linearLayoutCard);
            }
            linearLayoutCard.addView(Ui.iconRow(this, R.drawable.ic_history, strArr[1], strArr[0], null), wide());
        }
    }

    private View homePage() {
        LinearLayout page = pageBox();
        LinearLayout hero = Ui.panel(this);
        hero.setGravity(1);
        hero.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 20.0f), Ui.dp(this, 18.0f), Ui.dp(this, 20.0f));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(Ui.dp(this, 120.0f), Ui.dp(this, 120.0f));
        logoLp.gravity = 1;
        hero.addView(logoMark(100), logoLp);
        boolean connected = Adb.connected();
        LinearLayout badges = Ui.rowBox(this);
        badges.setGravity(17);
        badges.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        badges.addView(Ui.badge(this, connected ? "Connected" : "Not connected",
                connected ? Ui.LEAF : Ui.MUTED, connected ? Ui.LEAF_SOFT : Ui.PRESS));
        badges.addView(new View(this), new LinearLayout.LayoutParams(Ui.dp(this, 8.0f), 1));
        badges.addView(Ui.badge(this, this.rooted ? "Root on" : "Root off",
                this.rooted ? Ui.LEAF : Ui.MUTED, this.rooted ? Ui.LEAF_SOFT : Ui.PRESS));
        hero.addView(badges, wide());
        String headline = this.rootBusy
                ? (this.rootHeadline.isEmpty() ? "Rooting the headset…" : this.rootHeadline)
                : (this.rooted ? "Root is on" : "Root is off");
        TextView headlineView = Ui.text(this, headline, 21, (this.rooted || this.rootBusy) ? Ui.LEAF : Ui.TEXT);
        headlineView.setTypeface(Typeface.DEFAULT_BOLD);
        headlineView.setGravity(17);
        headlineView.setPadding(0, Ui.dp(this, 12.0f), 0, 0);
        hero.addView(headlineView, wide());
        String hint;
        if (this.rootBusy) {
            hint = "Keep fsh open. The headset stays on.";
        } else if (this.rooted) {
            hint = "Stays on until the headset restarts.";
        } else if (connected) {
            hint = "Connected to the headset. Press Root to start.";
        } else if (this.policy.paired() && Adb.hasIdentity()) {
            hint = "Waiting for Wireless debugging to connect…";
        } else {
            hint = this.policy.setupDone() ? "Not paired yet. Press Root to pair, or open the Setup guide." : "Finish Setup to pair with the headset.";
        }
        TextView hintView = Ui.text(this, hint, 13, Ui.MUTED);
        hintView.setGravity(17);
        hintView.setPadding(0, Ui.dp(this, 4.0f), 0, 0);
        hero.addView(hintView, wide());
        if (!this.rootBusy && !this.rooted) {
            final Button rootButton = Ui.primary(this, "Root");
            rootButton.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda98
                @Override
                public final void onClick(View view) {
                    MainActivity.this.m1557lambda$homePage$7$lolstripesgrootMainActivity(rootButton, view);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 280.0f), Ui.dp(this, 56.0f));
            lp.gravity = 1;
            lp.topMargin = Ui.dp(this, 16.0f);
            hero.addView(rootButton, lp);
        }
        page.addView(hero, wide());
        if (this.rootBusy) {
            LinearLayout codePanel = Ui.codePanel(this);
            this.rootLogView = Ui.mono(this, this.rootLog.toString(), 12, Ui.CODE_TEXT);
            this.rootLogView.setTextIsSelectable(true);
            this.rootLogScroll = new ScrollView(this);
            this.rootLogScroll.addView(this.rootLogView);
            codePanel.addView(this.rootLogScroll, new LinearLayout.LayoutParams(-1, Ui.dp(this, 180.0f)));
            TextView logHint = Ui.text(this, "Progress log. Keep fsh open.", 12, Ui.MUTED);
            logHint.setPadding(0, Ui.dp(this, 8.0f), 0, 0);
            codePanel.addView(logHint, wide());
            addTop(page, codePanel, 14);
        }
        LinearLayout telemetry = Ui.card(this);
        if (this.rooted) {
            telemetry.addView(statusRow("KumperSU", this.rootState, "Running".equals(this.rootState) ? Ui.LEAF : Ui.MUTED), wide());
            addRule(telemetry);
            telemetry.addView(statusRow("Root hiding", this.hideState, (this.hideState.startsWith("On") && this.hideEngineActive) ? Ui.LEAF : Ui.MUTED), wide());
            addRule(telemetry);
            telemetry.addView(statusRow("Superuser apps", String.valueOf(this.policy.count()), Ui.TEXT), wide());
        } else {
            String link = connected ? "Connected"
                    : (this.policy.paired() && Adb.hasIdentity()) ? "Reconnecting…"
                    : this.policy.setupDone() ? "Not paired" : "Setup needed";
            telemetry.addView(statusRow("Headset link", link, connected ? Ui.LEAF : Ui.MUTED), wide());
            addRule(telemetry);
            telemetry.addView(statusRow("Superuser apps", String.valueOf(this.policy.count()), Ui.TEXT), wide());
        }
        addTop(page, telemetry, 14);
        final Ui.Switch autoRootSwitch = new Ui.Switch(this, this.policy.autoRoot());
        LinearLayout autoRow = Ui.listRow(this, null, "Root when the headset starts",
                "Opens at start and asks for Wireless debugging.", autoRootSwitch);
        autoRootSwitch.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda99
            @Override
            public final void onClick(View view) {
                MainActivity.this.m1558lambda$homePage$8$lolstripesgrootMainActivity(autoRootSwitch, view);
            }
        });
        autoRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda100
            @Override
            public final void onClick(View view) {
                autoRootSwitch.performClick();
            }
        });
        Ui.ripple(autoRow);
        LinearLayout controls = Ui.card(this);
        controls.addView(autoRow, wide());
        addTop(page, controls, 12);
        LinearLayout actions = Ui.rowBox(this);
        actions.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
        Button setupButton = Ui.button(this, "Setup guide");
        setupButton.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda101
            @Override
            public final void onClick(View view) {
                MainActivity.this.m1556lambda$homePage$10$lolstripesgrootMainActivity(view);
            }
        });
        Button devButton = developerButton();
        LinearLayout.LayoutParams a1 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        LinearLayout.LayoutParams a2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        a2.leftMargin = Ui.dp(this, 10.0f);
        actions.addView(setupButton, a1);
        actions.addView(devButton, a2);
        page.addView(actions, wide());
        ScrollView scroller = new ScrollView(this);
        scroller.addView(page);
        return scroller;
    }

    static /* synthetic */ void lambda$fillAppList$37(Sys.App app, Drawable drawable, ImageView imageView) {
        app.icon = drawable;
        imageView.setImageDrawable(drawable);
    }

    static /* synthetic */ Thread lambda$new$0(Runnable runnable) {
        Thread thread = new Thread(runnable, "groot-icons");
        thread.setDaemon(true);
        return thread;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadApps() {
        if (this.io.isShutdown()) {
            return;
        }
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda80
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1560lambda$loadApps$33$lolstripesgrootMainActivity();
            }
        });
    }

    private View logoMark(int i) {
        int iDp = Ui.dp(this, i);
        int iMax = Math.max(Ui.dp(this, 3.0f), Math.round(iDp * 0.11f));
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackground(Ui.box(Ui.LOGO_BG, 0, iDp / 4));
        int i2 = iDp - (iMax * 2);
        frameLayout.addView(FshVisual.logo(this, i2 / Math.max(1, Ui.dp(this, 1.0f))));
        return frameLayout;
    }

    private Integer manualPort() {
        if (!this.pairManual) {
            return null;
        }
        String strTrim = this.pairPortText.trim();
        if (strTrim.isEmpty() || strTrim.length() > 5) {
            return null;
        }
        try {
            int i = Integer.parseInt(strTrim);
            if (i < 1 || i > 65535) {
                return null;
            }
            return Integer.valueOf(i);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void maybeAutoRoot() {
        if (this.autoRootPending && this.policy.autoRoot() && this.policy.setupDone() && this.policy.paired() && Adb.hasIdentity()) {
            if (this.rooted || this.rootBusy) {
                this.autoRootPending = false;
            } else if (Adb.connected()) {
                this.autoRootPending = false;
                this.policy.note("Rooting at headset start");
                startRootFlow();
            }
        }
    }

    private void onRootTool(final LinearLayout linearLayout) {
        linearLayout.removeAllViews();
        TextView textViewText = Ui.text(this, "Root goes away when the headset restarts, so these run each time you take root. Hold a command to remove it.", 13, Ui.MUTED);
        textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
        linearLayout.addView(textViewText, wide());
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayout.addView(linearLayoutCard, wide());
        int i = 0;
        for (final String str : this.policy.scripts()) {
            String[] strArrSplit = str.split("\\|", 3);
            if (strArrSplit.length == 3) {
                if (i > 0) {
                    addRule(linearLayoutCard);
                }
                final Ui.Switch r7 = new Ui.Switch(this, strArrSplit[0].equals("1"));
                LinearLayout linearLayoutIconRow = Ui.iconRow(this, R.drawable.ic_onroot, strArrSplit[1], strArrSplit[2], r7);
                r7.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda87
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1561lambda$onRootTool$61$lolstripesgrootMainActivity(r7, str, view);
                    }
                });
                linearLayoutIconRow.setOnLongClickListener(new View.OnLongClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda88
                    @Override // android.view.View.OnLongClickListener
                    public final boolean onLongClick(View view) {
                        return MainActivity.this.m1562lambda$onRootTool$62$lolstripesgrootMainActivity(str, linearLayout, view);
                    }
                });
                Ui.ripple(linearLayoutIconRow);
                linearLayoutCard.addView(linearLayoutIconRow, wide());
                i++;
            }
        }
        if (i == 0) {
            TextView textViewText2 = Ui.text(this, "No commands yet. Add one below.", 14, Ui.MUTED);
            textViewText2.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f));
            linearLayoutCard.addView(textViewText2, wide());
        }
        LinearLayout linearLayoutPanel = Ui.panel(this);
        addTop(linearLayout, linearLayoutPanel, 14);
        TextView textViewText3 = Ui.text(this, "Add a command", 14, Ui.TEXT);
        textViewText3.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayoutPanel.addView(textViewText3, wide());
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        final EditText editTextField = Ui.field(this, "Name");
        final EditText editTextField2 = Ui.field(this, "Command");
        Button button = Ui.button(this, "Add");
        linearLayoutRowBox.addView(editTextField, new LinearLayout.LayoutParams(Ui.dp(this, 120.0f), -2));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = Ui.dp(this, 8.0f);
        layoutParams.rightMargin = Ui.dp(this, 8.0f);
        linearLayoutRowBox.addView(editTextField2, layoutParams);
        linearLayoutRowBox.addView(button);
        button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda89
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1563lambda$onRootTool$63$lolstripesgrootMainActivity(editTextField, editTextField2, linearLayout, view);
            }
        });
        linearLayoutPanel.addView(linearLayoutRowBox, wide());
    }

    private void openVault() {
        if (this.mainStarted) {
            return;
        }
        startScreen("Starting…", false);
        final Context applicationContext = getApplicationContext();
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda45
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1565lambda$openVault$4$lolstripesgrootMainActivity(applicationContext);
            }
        });
    }

    private void outputTool(LinearLayout linearLayout, final String str, boolean z) {
        LinearLayout linearLayoutCodePanel = Ui.codePanel(this);
        final TextView textViewMono = Ui.mono(this, "Reading…", 12, Ui.CODE_TEXT);
        textViewMono.setTextIsSelectable(true);
        linearLayoutCodePanel.addView(textViewMono, wide());
        linearLayout.addView(linearLayoutCodePanel, wide());
        final boolean z2 = z && this.rooted;
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1566lambda$outputTool$50$lolstripesgrootMainActivity(z2, str, textViewMono);
            }
        });
    }

    private LinearLayout pageBox() {
        LinearLayout column = Ui.column(this);
        column.setPadding(Ui.dp(this, 28.0f), Ui.dp(this, 22.0f), Ui.dp(this, 28.0f), Ui.dp(this, 20.0f));
        return column;
    }

    private LinearLayout pageHead(String str, String str2) {
        LinearLayout column = Ui.column(this);
        column.addView(Ui.title(this, str), wide());
        if (str2 != null && !str2.isEmpty()) {
            TextView sub = Ui.subtitle(this, str2);
            sub.setPadding(0, Ui.dp(this, 3.0f), 0, 0);
            column.addView(sub, wide());
        }
        return column;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void paintPairLine() {
        if (!Adb.supported()) {
            this.pairPortLine.setText("Wireless debugging pairing needs Android 12 or later.");
            this.pairPortLine.setTextColor(Ui.MUTED);
            if (this.pairPaint != null) {
                this.pairPaint.run();
                return;
            }
            return;
        }
        Integer numPairingPort = Adb.pairingPort();
        Integer numManualPort = manualPort();
        if (Adb.connected()) {
            this.pairPortLine.setText("Connected to the headset's ADB shell.");
            this.pairPortLine.setTextColor(Ui.LEAF);
        } else if (this.connBusy) {
            this.pairPortLine.setText("Paired. Looking for the ADB connection port…");
            this.pairPortLine.setTextColor(Ui.MUTED);
        } else if (numPairingPort != null) {
            this.pairPortLine.setText("Pairing port " + numPairingPort + " found. Type the six digits.");
            this.pairPortLine.setTextColor(Ui.LEAF);
        } else if (this.pairDone) {
            this.pairPortLine.setText("Paired. Turn Wireless debugging on and wait for the connection port…");
            this.pairPortLine.setTextColor(Ui.MUTED);
        } else if (numManualPort != null) {
            this.pairPortLine.setText("Using port " + numManualPort + " from Android's pairing window. Type the six digits.");
            this.pairPortLine.setTextColor(Ui.LEAF);
        } else if (!this.pairSearchError.isEmpty()) {
            this.pairPortLine.setText("Pairing port search failed: " + this.pairSearchError + ". Trying again…");
            this.pairPortLine.setTextColor(Ui.MUTED);
        } else if (this.pairManual && !this.pairPortText.trim().isEmpty()) {
            this.pairPortLine.setText("Type a port number from 1 to 65535.");
            this.pairPortLine.setTextColor(Ui.MUTED);
        } else if (this.pairManual) {
            this.pairPortLine.setText("Pairing port not found. Type the port from Android's pairing window.");
            this.pairPortLine.setTextColor(Ui.FAINT);
        } else {
            this.pairPortLine.setText("Looking for the pairing port… Keep Android's pairing window open.");
            this.pairPortLine.setTextColor(Ui.FAINT);
        }
        if (this.pairPaint != null) {
            this.pairPaint.run();
        }
    }

    private void paintTab(Tab tab, boolean z) {
        tab.icon.setColorFilter(z ? Ui.LEAF : Ui.MUTED, PorterDuff.Mode.SRC_IN);
        if (tab.bar != null) {
            tab.bar.setBackgroundColor(z ? Ui.LEAF : Ui.CLEAR);
        }
    }

    private void paintTerm(TextView textView) {
        if (this.termView != null) {
            this.termView.setText(this.termOut.toString());
        }
        if (textView != null) {
            textView.setText(this.shellRoot ? "#" : "$");
        }
        if (this.termScroll != null) {
            this.termScroll.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda48
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1567lambda$paintTerm$46$lolstripesgrootMainActivity();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pairChanged() {
        if (this.inSetup && this.setupAt == 2 && this.pairPortLine != null) {
            paintPairLine();
        }
    }

    private Integer pairPortNow() {
        Integer numPairingPort = Adb.pairingPort();
        return numPairingPort != null ? numPairingPort : manualPort();
    }

    private static String parent(String str) {
        if (str.endsWith("/")) {
            str = str.substring(0, str.length() - 1);
        }
        int iLastIndexOf = str.lastIndexOf(47);
        return iLastIndexOf <= 0 ? "/" : str.substring(0, iLastIndexOf + 1);
    }

    private void pcTool(LinearLayout linearLayout) {
        TextView textViewText = Ui.text(this, "Turns on wireless adb so your computer can connect. Needs root.", 13, Ui.MUTED);
        textViewText.setPadding(Ui.dp(this, 2.0f), 0, 0, Ui.dp(this, 10.0f));
        linearLayout.addView(textViewText, wide());
        LinearLayout linearLayoutPanel = Ui.panel(this);
        final TextView textViewMono = Ui.mono(this, "Off", 13, Ui.TEXT);
        linearLayoutPanel.addView(textViewMono, wide());
        Button button = Ui.button(this, "Turn on, port 5555");
        button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda36
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.m1570lambda$pcTool$80$lolstripesgrootMainActivity(textViewMono, view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.topMargin = Ui.dp(this, 12.0f);
        linearLayoutPanel.addView(button, layoutParams);
        linearLayout.addView(linearLayoutPanel, wide());
    }

    private void powerTool(LinearLayout linearLayout) {
        String[][] strArr = {new String[]{"Restart", "reboot", "Root goes away"}, new String[]{"Recovery", "reboot recovery", "Root goes away"}, new String[]{"Bootloader", "reboot bootloader", "Root goes away"}};
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayout.addView(linearLayoutCard, wide());
        for (int i = 0; i < 3; i++) {
            final String[] strArr2 = strArr[i];
            if (i > 0) {
                addRule(linearLayoutCard);
            }
            final Button button = Ui.button(this, strArr2[0]);
            LinearLayout linearLayoutIconRow = Ui.iconRow(this, R.drawable.ic_power, strArr2[0], strArr2[2], button);
            button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda23
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1572lambda$powerTool$83$lolstripesgrootMainActivity(strArr2, view);
                }
            });
            linearLayoutIconRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda24
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    button.performClick();
                }
            });
            Ui.ripple(linearLayoutIconRow);
            linearLayoutCard.addView(linearLayoutIconRow, wide());
        }
    }

    private void prepareAutoRoot() {
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda44
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1574lambda$prepareAutoRoot$17$lolstripesgrootMainActivity();
            }
        });
    }

    private static String quote(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshRootStatus() {
        if (this.hideChecking) {
            return;
        }
        this.hideChecking = true;
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1576lambda$refreshRootStatus$14$lolstripesgrootMainActivity();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void retryPairWatch() {
        if (!this.inSetup || this.setupAt != 2 || this.pairPortLine == null || this.pairDone || Adb.connected() || this.pairWatchOn) {
            return;
        }
        this.pairSearchError = "";
        this.pairWatchOn = true;
        Adb.startPairingWatch();
        paintPairLine();
    }

    private void runLine(final String str, final TextView textView) {
        this.termOut.append(this.shellRoot ? "# " : "$ ").append(str).append('\n');
        if (!str.trim().isEmpty()) {
            this.termHistory.add(str);
            this.termAt = this.termHistory.size();
        }
        if (str.trim().equals("clear")) {
            this.termOut.setLength(0);
            paintTerm(textView);
            return;
        }
        String strShellRun = Native.shellRun(this.shellRoot, str, this.rooted);
        if (strShellRun == null || strShellRun.length() < 2) {
            paintTerm(textView);
            return;
        }
        boolean z = strShellRun.charAt(0) == '1';
        boolean z2 = strShellRun.charAt(1) == '1';
        String strSubstring = strShellRun.substring(2);
        this.shellRoot = z;
        if (!strSubstring.isEmpty()) {
            this.termOut.append(strSubstring).append('\n');
        }
        if (!z2) {
            paintTerm(textView);
            return;
        }
        final boolean z3 = this.shellRoot;
        paintTerm(textView);
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda46
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1578lambda$runLine$45$lolstripesgrootMainActivity(z3, str, textView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setupStep(int i) {
        int i2;
        int i3;
        int i4;
        this.setupAt = i;
        int i5 = 1;
        this.inSetup = true;
        this.pairPortLine = null;
        this.pairPaint = null;
        this.content.removeAllViews();
        Iterator<Tab> it = this.tabs.iterator();
        while (true) {
            i2 = 0;
            if (!it.hasNext()) {
                break;
            } else {
                paintTab(it.next(), false);
            }
        }
        LinearLayout linearLayoutPageBox = pageBox();
        linearLayoutPageBox.setPadding(Ui.dp(this, 36.0f), Ui.dp(this, 26.0f), Ui.dp(this, 36.0f), Ui.dp(this, 22.0f));
        String[] strArr = {"Developer mode", "Wireless debugging", "Pair"};
        LinearLayout linearLayoutCard = Ui.card(this);
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        int i6 = 0;
        while (i6 < 3) {
            int i7 = i6 == i ? i5 : i2;
            int i8 = i6 < i ? i5 : i2;
            LinearLayout linearLayoutRowBox2 = Ui.rowBox(this);
            linearLayoutRowBox2.setGravity(16);
            linearLayoutRowBox2.setBackground(Ui.box(i7 != 0 ? Ui.LEAF_SOFT : i2, i7 != 0 ? Ui.LEAF : Ui.LINE, Ui.dp(this, 18.0f)));
            linearLayoutRowBox2.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f));
            if (i8 != 0) {
                linearLayoutRowBox2.addView(Ui.icon(this, R.drawable.ic_check, 14, Ui.LEAF));
            } else {
                TextView textViewText = Ui.text(this, String.valueOf(i6 + 1), 11, i7 != 0 ? Ui.LEAF : Ui.FAINT);
                textViewText.setTypeface(Typeface.DEFAULT_BOLD);
                linearLayoutRowBox2.addView(textViewText);
            }
            TextView textViewText2 = Ui.text(this, " " + strArr[i6], 11, i7 != 0 ? Ui.LEAF : Ui.MUTED);
            textViewText2.setTypeface(Typeface.DEFAULT_BOLD);
            linearLayoutRowBox2.addView(textViewText2);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i6 > 0) {
                layoutParams.leftMargin = Ui.dp(this, 8.0f);
            }
            linearLayoutRowBox.addView(linearLayoutRowBox2, layoutParams);
            i6++;
            i5 = 1;
            i2 = 0;
        }
        linearLayoutCard.addView(linearLayoutRowBox, wide());
        linearLayoutPageBox.addView(linearLayoutCard, wide());
        LinearLayout linearLayoutPanel = Ui.panel(this);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(0, Ui.dp(this, 12.0f), 0, 0);
        if (i == 0) {
            linearLayoutPanel.addView(Ui.title(this, "Turn on Developer Mode"), wide());
            linearLayoutPanel.addView(help("1.  On your phone, open the Meta Horizon app, go to Devices, your headset, Headset settings, and switch Developer Mode on.\n\n2.  Back here, press Open Developer options. If the page does not open, Developer Mode is still off. Quest has no Android About page to tap Build number on: Developer Mode from the phone turns developer options on."), wide());
            LinearLayout linearLayoutRowBox3 = Ui.rowBox(this);
            Button button = Ui.button(this, "Open Developer options");
            button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda10
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1582lambda$setupStep$89$lolstripesgrootMainActivity(view);
                }
            });
            Button buttonPrimary = Ui.primary(this, "Next");
            buttonPrimary.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda14
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1583lambda$setupStep$90$lolstripesgrootMainActivity(view);
                }
            });
            linearLayoutRowBox3.addView(button);
            linearLayoutRowBox3.addView(buttonPrimary, gap());
            linearLayoutColumn.addView(linearLayoutRowBox3, wide());
        } else if (i == 1) {
            linearLayoutPanel.addView(Ui.title(this, "Turn on wireless debugging"), wide());
            linearLayoutPanel.addView(help("1.  Press Open Wireless debugging. Android's developer options open.\n\n2.  Tap the words Wireless debugging, not only the switch, turn it on and allow your Wi‑Fi.\n\n3.  Tap Pair device with pairing code and leave that window open."), wide());
            Button button2 = Ui.button(this, "Open Wireless debugging");
            button2.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda15
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1584lambda$setupStep$91$lolstripesgrootMainActivity(view);
                }
            });
            linearLayoutColumn.addView(button2, wide());
            LinearLayout linearLayoutRowBox4 = Ui.rowBox(this);
            linearLayoutRowBox4.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
            Button button3 = Ui.button(this, "Back");
            button3.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda16
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1585lambda$setupStep$92$lolstripesgrootMainActivity(view);
                }
            });
            Button buttonPrimary2 = Ui.primary(this, "I see the code");
            buttonPrimary2.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda17
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1586lambda$setupStep$93$lolstripesgrootMainActivity(view);
                }
            });
            linearLayoutRowBox4.addView(button3);
            linearLayoutRowBox4.addView(buttonPrimary2, gap());
            linearLayoutColumn.addView(linearLayoutRowBox4, wide());
        } else {
            if (Adb.connected()) {
                this.pairDone = true;
            }
            if (!this.pairDone) {
                if (this.policy.paired() && Adb.hasIdentity()) {
                    this.pairDone = true;
                } else if (!this.pairWatchOn) {
                    this.pairSearchError = "";
                    this.pairWatchOn = true;
                    Adb.startPairingWatch();
                }
            }
            if (this.pairDone && !Adb.connected() && !this.connWatchOn) {
                this.connWatchOn = true;
                this.connBusy = true;
                Adb.startConnectionWatch();
            }
            linearLayoutPanel.addView(Ui.title(this, "Pair fsh with the headset"), wide());
            linearLayoutPanel.addView(help("1.  Press Open Wireless debugging. Android's developer options open.\n\n2.  Tap the words Wireless debugging, turn it on, then tap Pair device with pairing code. Keep that window open.\n\n3.  fsh finds the pairing port itself. Type the six digits here and press Pair.\n\nfsh uses this headset's own ADB shell to root it. It pairs once, then reconnects by itself while Wireless debugging is on."), wide());
            this.pairPortLine = Ui.text(this, "", 13, Ui.MUTED);
            this.pairPortLine.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
            linearLayoutColumn.addView(this.pairPortLine, wide());
            paintPairLine();
            if (!this.pairDone && !Adb.connected()) {
                LinearLayout linearLayoutRowBox5 = Ui.rowBox(this);
                linearLayoutRowBox5.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
                EditText editTextField = Ui.field(this, "6-digit code");
                editTextField.setText(this.pairCode);
                editTextField.setSelection(this.pairCode.length());
                editTextField.setInputType(2);
                editTextField.setTypeface(Typeface.MONOSPACE);
                editTextField.setTextSize(2, 20.0f);
                linearLayoutRowBox5.addView(editTextField, new LinearLayout.LayoutParams(Ui.dp(this, 180.0f), -2));
                final Button buttonPrimary3 = Ui.primary(this, "Pair");
                linearLayoutRowBox5.addView(buttonPrimary3, gap());
                final EditText editTextField2 = Ui.field(this, "Port");
                editTextField2.setText(this.pairPortText);
                editTextField2.setSelection(this.pairPortText.length());
                editTextField2.setInputType(2);
                editTextField2.setTypeface(Typeface.MONOSPACE);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(Ui.dp(this, 110.0f), -2);
                layoutParams2.leftMargin = Ui.dp(this, 10.0f);
                linearLayoutRowBox5.addView(editTextField2, layoutParams2);
                linearLayoutColumn.addView(linearLayoutRowBox5, wide());
                final TextView textViewText3 = Ui.text(this, this.pairNote, 13, Ui.MUTED);
                textViewText3.setPadding(0, Ui.dp(this, 8.0f), 0, 0);
                linearLayoutColumn.addView(textViewText3, wide());
                final Runnable runnable = new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda18
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.m1587lambda$setupStep$94$lolstripesgrootMainActivity(editTextField2, buttonPrimary3, textViewText3);
                    }
                };
                this.pairPaint = runnable;
                runnable.run();
                editTextField.addTextChangedListener(new TextWatcher() { // from class: lol.stripes.groot.MainActivity.4
                    @Override // android.text.TextWatcher
                    public void afterTextChanged(Editable editable) {
                        MainActivity.this.pairCode = editable.toString();
                        runnable.run();
                    }

                    @Override // android.text.TextWatcher
                    public void beforeTextChanged(CharSequence charSequence, int i9, int i10, int i11) {
                    }

                    @Override // android.text.TextWatcher
                    public void onTextChanged(CharSequence charSequence, int i9, int i10, int i11) {
                    }
                });
                editTextField2.addTextChangedListener(new TextWatcher() { // from class: lol.stripes.groot.MainActivity.5
                    @Override // android.text.TextWatcher
                    public void afterTextChanged(Editable editable) {
                        MainActivity.this.pairPortText = editable.toString();
                        MainActivity.this.paintPairLine();
                    }

                    @Override // android.text.TextWatcher
                    public void beforeTextChanged(CharSequence charSequence, int i9, int i10, int i11) {
                    }

                    @Override // android.text.TextWatcher
                    public void onTextChanged(CharSequence charSequence, int i9, int i10, int i11) {
                    }
                });
                if (!this.pairManual) {
                    this.ui.postDelayed(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda19
                        @Override // java.lang.Runnable
                        public final void run() {
                            MainActivity.this.m1588lambda$setupStep$95$lolstripesgrootMainActivity();
                        }
                    }, 6000L);
                }
                buttonPrimary3.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda20
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1590lambda$setupStep$97$lolstripesgrootMainActivity(view);
                    }
                });
                LinearLayout linearLayoutRowBox6 = Ui.rowBox(this);
                linearLayoutRowBox6.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
                Button button4 = Ui.button(this, "Open Wireless debugging");
                button4.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda21
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1591lambda$setupStep$98$lolstripesgrootMainActivity(view);
                    }
                });
                linearLayoutRowBox6.addView(button4);
                linearLayoutColumn.addView(linearLayoutRowBox6, wide());
            } else if (this.pairDone && !Adb.connected()) {
                LinearLayout linearLayoutRowBox7 = Ui.rowBox(this);
                linearLayoutRowBox7.setPadding(0, Ui.dp(this, 14.0f), 0, 0);
                Button button5 = Ui.button(this, "Open Wireless debugging");
                button5.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda22
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1592lambda$setupStep$99$lolstripesgrootMainActivity(view);
                    }
                });
                Button button6 = Ui.button(this, "Pair again");
                button6.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda11
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1579lambda$setupStep$100$lolstripesgrootMainActivity(view);
                    }
                });
                linearLayoutRowBox7.addView(button5);
                linearLayoutRowBox7.addView(button6, gap());
                linearLayoutColumn.addView(linearLayoutRowBox7, wide());
            }
            if (this.pairNote.isEmpty()) {
                i3 = 0;
            } else {
                String str = this.pairNote;
                if (Adb.connected()) {
                    i4 = Ui.LEAF;
                } else {
                    i4 = this.pairBusy ? Ui.MUTED : Ui.TEXT;
                }
                TextView textViewText4 = Ui.text(this, str, 13, i4);
                i3 = 0;
                textViewText4.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
                linearLayoutColumn.addView(textViewText4, wide());
            }
            LinearLayout linearLayoutRowBox8 = Ui.rowBox(this);
            linearLayoutRowBox8.setPadding(i3, Ui.dp(this, 14.0f), i3, i3);
            Button button7 = Ui.button(this, "Back");
            button7.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda12
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1580lambda$setupStep$101$lolstripesgrootMainActivity(view);
                }
            });
            Button buttonPrimary4 = Ui.primary(this, "Finish");
            buttonPrimary4.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1581lambda$setupStep$102$lolstripesgrootMainActivity(view);
                }
            });
            linearLayoutRowBox8.addView(button7);
            linearLayoutRowBox8.addView(buttonPrimary4, gap());
            linearLayoutColumn.addView(linearLayoutRowBox8, wide());
        }
        linearLayoutPanel.addView(linearLayoutColumn, wide());
        addTop(linearLayoutPageBox, linearLayoutPanel, 14);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.addView(linearLayoutPageBox, new FrameLayout.LayoutParams(-1, -2));
        this.content.addView(scrollView, new FrameLayout.LayoutParams(-1, -1));
    }

    private void show(String str) {
        View viewHomePage;
        this.page = str;
        this.inSetup = false;
        if (this.pairWatchOn) {
            this.pairWatchOn = false;
            Adb.stopPairingWatch();
        }
        for (Tab tab : this.tabs) {
            paintTab(tab, tab.id.equals(str) || (str.startsWith("tool:") && tab.id.equals("tools")));
        }
        this.content.removeAllViews();
        if (str.equals("home")) {
            viewHomePage = homePage();
        } else if (str.equals("apps")) {
            viewHomePage = appsPage();
        } else if (str.equals("term")) {
            viewHomePage = termPage();
        } else if (str.equals("tools")) {
            viewHomePage = toolsPage();
        } else {
            viewHomePage = str.startsWith("tool:") ? toolPage(str.substring(5)) : homePage();
        }
        this.content.addView(viewHomePage, new FrameLayout.LayoutParams(-1, -1));
    }

    private void maybeOpenFirstRunDiscord() {
        SharedPreferences prefs = getSharedPreferences("fsh_first_run", 0);
        if (prefs.getBoolean("discord_opened", false)) {
            return;
        }
        prefs.edit().putBoolean("discord_opened", true).apply();
        this.ui.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://discord.gg/MKMrgryAuA"));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                toast("Join fsh on Discord: discord.gg/MKMrgryAuA");
            }
        }, 400L);
    }

    private void startMain() {
        if (this.mainStarted) {
            return;
        }
        this.mainStarted = true;
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda103
            @Override
            public final void run() {
                MainActivity.this.m1593lambda$startMain$1$lolstripesgrootMainActivity();
            }
        });
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        LinearLayout shell = Ui.column(this);
        shell.setBackgroundColor(Ui.APP);
        LinearLayout topRow = Ui.rowBox(this);
        topRow.setGravity(16);
        topRow.setBackgroundColor(Ui.SIDE);
        topRow.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 4.0f), Ui.dp(this, 12.0f), Ui.dp(this, 4.0f));
        topRow.addView(brandHeader(), new LinearLayout.LayoutParams(Ui.dp(this, 56.0f), Ui.dp(this, 56.0f)));
        topRow.addView(new View(this), new LinearLayout.LayoutParams(0, -1, 1.0f));
        this.nav = Ui.rowBox(this);
        topRow.addView(this.nav, new LinearLayout.LayoutParams(-2, -1));
        addTab("home", "Home", R.drawable.ic_home);
        addTab("apps", "Apps", R.drawable.ic_apps);
        addTab("term", "Terminal", R.drawable.ic_terminal);
        addTab("tools", "Tools", R.drawable.ic_tools);
        FrameLayout soundCell = new FrameLayout(this);
        soundCell.setBackgroundResource(R.drawable.row_ripple);
        this.soundIcon = Ui.icon(this, R.drawable.ic_sound_on, 22, Ui.MUTED);
        soundCell.addView(this.soundIcon, new FrameLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f), 17));
        soundCell.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda104
            @Override
            public final void onClick(View view2) {
                MainActivity.this.m1594lambda$startMain$2$lolstripesgrootMainActivity(view2);
            }
        });
        soundCell.setFocusable(true);
        this.nav.addView(soundCell, new LinearLayout.LayoutParams(Ui.dp(this, 56.0f), Ui.dp(this, 56.0f)));
        shell.addView(topRow, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64.0f)));
        View divider = new View(this);
        divider.setBackgroundColor(Ui.LINE);
        shell.addView(divider, new LinearLayout.LayoutParams(-1, 1));
        this.content = new FrameLayout(this);
        shell.addView(this.content, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        FshVisual.overlayFish(frameLayout);
        setContentView(frameLayout);
        Adb.init(getApplicationContext());
        Adb.setWatcher(new AnonymousClass1());
        if (Adb.hasIdentity()) {
            this.connWatchOn = true;
            Adb.startConnectionWatch();
        }
        this.termOut.append("fsh shell. Type help.\n");
        loadApps();
        checkRoot(false);
        if (this.policy.setupDone()) {
            show("home");
        } else {
            setupStep(0);
        }
        maybeAutoRoot();
        askWirelessAtBoot();
        maybeOpenFirstRunDiscord();
        this.watcher = new BroadcastReceiver() { // from class: lol.stripes.groot.MainActivity.2
            @Override
            public void onReceive(Context context, Intent intent) {
                MainActivity.this.ui.removeCallbacks(MainActivity.this.appsReload);
                MainActivity.this.ui.postDelayed(MainActivity.this.appsReload, 350L);
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.PACKAGE_ADDED");
        intentFilter.addAction("android.intent.action.PACKAGE_REMOVED");
        intentFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        intentFilter.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.watcher, intentFilter, 4);
        } else {
            registerReceiver(this.watcher, intentFilter);
        }
    }

    private void startRootFlow() {
        if (this.rootBusy) {
            return;
        }
        if (!Adb.hasIdentity() || !this.policy.paired()) {
            toast("Pair fsh first: Setup, Wireless debugging, six-digit code.");
            this.policy.setupDone(false);
            setupStep(2);
        } else {
            this.rootBusy = true;
            this.rootLog.setLength(0);
            this.rootHeadline = "Rooting the headset…";
            this.rootLog.append("Starting. Keep fsh open.\n");
            show("home");
            this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda32
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1599lambda$startRootFlow$23$lolstripesgrootMainActivity();
                }
            });
        }
    }

    private void startScreen(String str, boolean z) {
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.BG);
        root.setGravity(17);
        LinearLayout panel = Ui.column(this);
        panel.setGravity(1);
        panel.setBackground(Ui.box(Ui.SURFACE, z ? Ui.LEAF : Ui.LINE2,
                Ui.dp(this, 12.0f), Ui.dp(this, z ? 2.0f : 1.0f)));
        panel.setPadding(Ui.dp(this, 26.0f), Ui.dp(this, 28.0f), Ui.dp(this, 26.0f), Ui.dp(this, 26.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 96.0f), Ui.dp(this, 96.0f));
        layoutParams.gravity = 1;
        panel.addView(logoMark(96), layoutParams);
        TextView textViewTitle = Ui.title(this, "fsh");
        textViewTitle.setTextSize(2, 28.0f);
        textViewTitle.setTextColor(Ui.LEAF);
        textViewTitle.setGravity(17);
        textViewTitle.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        panel.addView(textViewTitle, wide());
        TextView textViewText = Ui.text(this, str, 15, z ? Ui.TEXT : Ui.MUTED);
        textViewText.setGravity(17);
        textViewText.setPadding(0, Ui.dp(this, 8.0f), 0, 0);
        panel.addView(textViewText, wide());
        if (z) {
            Button buttonPrimary = Ui.primary(this, "Try again");
            buttonPrimary.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda29
                @Override
                public final void onClick(View view) {
                    MainActivity.this.m1600lambda$startScreen$5$lolstripesgrootMainActivity(view);
                }
            });
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
            layoutParams2.topMargin = Ui.dp(this, 18.0f);
            panel.addView(buttonPrimary, layoutParams2);
        }
        root.addView(panel, new LinearLayout.LayoutParams(Ui.dp(this, 340.0f), -2));
        setContentView(root);
    }

    private View statusRow(String str, String str2, int i) {
        LinearLayout row = Ui.rowBox(this);
        row.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f));
        row.addView(Ui.text(this, str, 14, Ui.MUTED), new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView value = Ui.text(this, str2, 14, i);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(value);
        return row;
    }

    private View termPage() {
        LinearLayout linearLayoutPageBox = pageBox();
        linearLayoutPageBox.addView(pageHead("Terminal", "Run commands on the headset. Type help for the command list."), wide());


        LinearLayout linearLayoutCodePanel = Ui.codePanel(this);
        linearLayoutCodePanel.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 8.0f));
        this.termView = Ui.mono(this, this.termOut.toString(), 13, Ui.CODE_TEXT);
        this.termView.setTextIsSelectable(true);
        this.termScroll = new ScrollView(this);
        this.termScroll.addView(this.termView);
        linearLayoutCodePanel.addView(this.termScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        addRule(linearLayoutCodePanel);
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(0, Ui.dp(this, 9.0f), 0, Ui.dp(this, 4.0f));
        final TextView textViewMono = Ui.mono(this, this.shellRoot ? "#" : "$", 14, Ui.LEAF);
        textViewMono.setTypeface(Typeface.MONOSPACE, 1);
        linearLayoutRowBox.addView(textViewMono);
        final EditText editText = new EditText(this);
        editText.setSingleLine(true);
        editText.setBackground(null);
        editText.setHint("Type a command");
        editText.setHintTextColor(Ui.FAINT);
        editText.setTextColor(Ui.TEXT);
        editText.setTypeface(Typeface.MONOSPACE);
        editText.setTextSize(2, 14.0f);
        editText.setImeOptions(268435462);
        editText.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda30
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return MainActivity.this.m1601lambda$termPage$42$lolstripesgrootMainActivity(editText, textViewMono, textView, i, keyEvent);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = Ui.dp(this, 9.0f);
        linearLayoutRowBox.addView(editText, layoutParams);
        linearLayoutCodePanel.addView(linearLayoutRowBox, wide());
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        layoutParams2.topMargin = Ui.dp(this, 14.0f);
        linearLayoutPageBox.addView(linearLayoutCodePanel, layoutParams2);
        LinearLayout linearLayoutRowBox2 = Ui.rowBox(this);
        linearLayoutRowBox2.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        String[] strArr = {"su", "exit", "id", "↑", "clear"};
        for (int i = 0; i < 5; i++) {
            final String str = strArr[i];
            Button button = Ui.button(this, str);
            button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda31
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1602lambda$termPage$43$lolstripesgrootMainActivity(str, editText, textViewMono, view);
                }
            });
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
            if (i < 4) {
                layoutParams3.rightMargin = Ui.dp(this, 8.0f);
            }
            linearLayoutRowBox2.addView(button, layoutParams3);
        }
        linearLayoutPageBox.addView(linearLayoutRowBox2, wide());
        return linearLayoutPageBox;
    }

    private void toast(String str) {
        Toast toast = Toast.makeText(this, str, 0);
        View view = toast.getView();
        if (view != null) {
            view.setBackground(Ui.box(Ui.SURFACE, Ui.LINE2, Ui.dp(this, 9.0f), Ui.dp(this, 1.0f)));
            view.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 10.0f), Ui.dp(this, 14.0f), Ui.dp(this, 10.0f));
            if (view instanceof TextView) {
                ((TextView) view).setTextColor(Ui.TEXT);
                ((TextView) view).setTextSize(2, 14.0f);
            }
        }
        toast.show();
    }

    private View toolPage(String str) {
        Tool tool = null;
        for (Tool tool2 : TOOLS) {
            if (tool2.id.equals(str)) {
                tool = tool2;
            }
        }
        String str2 = tool == null ? str : tool.label;
        String str3 = tool == null ? "" : tool.desc;
        LinearLayout linearLayoutPageBox = pageBox();
        LinearLayout header = Ui.rowBox(this);
        Button backButton = Ui.button(this, "‹  Back");
        backButton.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda77
            @Override
            public final void onClick(View view) {
                MainActivity.this.m1603lambda$toolPage$48$lolstripesgrootMainActivity(view);
            }
        });
        header.addView(backButton);
        LinearLayout titleColumn = Ui.column(this);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        titleLp.leftMargin = Ui.dp(this, 16.0f);
        titleColumn.addView(Ui.title(this, str2));
        if (!str3.isEmpty()) {
            titleColumn.addView(Ui.subtitle(this, str3));
        }
        header.addView(titleColumn, titleLp);
        linearLayoutPageBox.addView(header, wide());

        LinearLayout linearLayoutColumn2 = Ui.column(this);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn2);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, 0, 1.0f);
        layoutParams2.topMargin = Ui.dp(this, 16.0f);
        linearLayoutPageBox.addView(scrollView, layoutParams2);
        switch (str) {
            case "files":
                filesTool(linearLayoutColumn2, this.rooted ? "/" : "/sdcard/");
                return linearLayoutPageBox;
            case "procs":
                outputTool(linearLayoutColumn2, "ps -A -o PID,RSS,NAME 2>/dev/null || ps", false);
                return linearLayoutPageBox;
            case "logs":
                outputTool(linearLayoutColumn2, "logcat -d -v brief -t 300", true);
                return linearLayoutPageBox;
            case "device":
                deviceTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "freeze":
                freezeTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "onroot":
                onRootTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "hide":
                hideTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "tweaks":
                tweaksTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "pc":
                pcTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "history":
                historyTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "power":
                powerTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            case "deroot":
                derootTool(linearLayoutColumn2);
                return linearLayoutPageBox;
            default:
                linearLayoutColumn2.addView(Ui.text(this, "Nothing here.", 13, Ui.FAINT));
                return linearLayoutPageBox;
        }
    }

    private View toolsPage() {
        LinearLayout linearLayoutPageBox = pageBox();
        linearLayoutPageBox.addView(pageHead("Tools", "Headset controls, root hiding and bypasses."), wide());


        LinearLayout linearLayoutCard = Ui.card(this);
        for (int i = 0; i < TOOLS.length; i++) {
            final Tool tool = TOOLS[i];
            LinearLayout linearLayoutIconRow = Ui.iconRow(this, tool.icon, tool.label, tool.desc, Ui.icon(this, R.drawable.ic_chevron, 18, Ui.FAINT));
            linearLayoutIconRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1604lambda$toolsPage$47$lolstripesgrootMainActivity(tool, view);
                }
            });
            Ui.ripple(linearLayoutIconRow);
            linearLayoutCard.addView(linearLayoutIconRow, wide());
            if (i < TOOLS.length - 1) {
                addRule(linearLayoutCard);
            }
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutCard);
        linearLayoutPageBox.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        return linearLayoutPageBox;
    }

    private void tweakFailed(String str, String str2) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (str2 == null || str2.isEmpty()) {
            str2 = "The command did not finish.";
        }
        new AlertDialog.Builder(this).setTitle(str + " failed").setMessage(str2).setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
    }

    private static String tweakLine(Tweaks.Tweak tweak, Tweaks.Result result, boolean z) {
        boolean z2 = tweak.action;
        String str = tweak.label;
        if (!z2) {
            str = str + (z ? " on" : " off");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(str).append(result.ok ? ": done" : ": failed");
        if (!result.text.isEmpty()) {
            sb.append('\n').append(result.text);
        }
        return sb.toString();
    }

    private LinearLayout tweakRow(Tweaks.Tweak tweak, View view) {
        LinearLayout linearLayoutRowBox = Ui.rowBox(this);
        linearLayoutRowBox.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 11.0f), Ui.dp(this, 10.0f), Ui.dp(this, 11.0f));
        LinearLayout linearLayoutColumn = Ui.column(this);
        TextView textViewText = Ui.text(this, tweak.label, 14, Ui.TEXT);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        linearLayoutColumn.addView(textViewText);
        TextView textViewText2 = Ui.text(this, tweak.desc.replace("\n", " "), 12, Ui.FAINT);
        textViewText2.setLineSpacing(0.0f, 1.1f);
        linearLayoutColumn.addView(textViewText2);
        linearLayoutRowBox.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.leftMargin = Ui.dp(this, 10.0f);
        linearLayoutRowBox.addView(view, layoutParams);
        return linearLayoutRowBox;
    }

    private void tweaksTool(LinearLayout linearLayout) {
        TextView textViewText = Ui.text(this, "All 20 bypasses from Tiramisu. Every switch starts on and runs each time you take root, and the two Run buttons run at root too. Some changes last until the headset restarts; settings, controllers, USB and disabled packages stay until you switch them off. Internet Kill Switch starts off because it cuts all internet and fsh's own ADB link.", 13, Ui.MUTED);
        textViewText.setLineSpacing(0.0f, 1.15f);
        linearLayout.addView(textViewText, wide());
        LinearLayout linearLayoutCodePanel = Ui.codePanel(this);
        linearLayoutCodePanel.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 10.0f), Ui.dp(this, 14.0f), Ui.dp(this, 10.0f));
        final TextView textViewMono = Ui.mono(this, "Nothing ran yet.", 12, Ui.CODE_TEXT);
        boolean z = true;
        textViewMono.setTextIsSelectable(true);
        linearLayoutCodePanel.addView(textViewMono, wide());
        addTop(linearLayout, linearLayoutCodePanel, 12);
        String str = "";
        LinearLayout linearLayout2 = null;
        int i = 0;
        for (final Tweaks.Tweak tweak : Tweaks.ALL) {
            String str2 = tweak.group;
            if (!str2.equals(str)) {
                TextView textViewText2 = Ui.text(this, str2, 13, Ui.LEAF);
                textViewText2.setTypeface(Typeface.DEFAULT_BOLD);
                LinearLayout.LayoutParams layoutParamsWide = wide();
                layoutParamsWide.topMargin = Ui.dp(this, z ? 16.0f : 20.0f);
                linearLayout.addView(textViewText2, layoutParamsWide);
                LinearLayout linearLayoutCard = Ui.card(this);
                addTop(linearLayout, linearLayoutCard, 6);
                linearLayout2 = linearLayoutCard;
                z = false;
                i = 0;
                str = str2;
            }
            if (i > 0) {
                addRule(linearLayout2);
            }
            i++;
            if (tweak.action) {
                final Button button = Ui.button(this, "Run");
                LinearLayout linearLayoutTweakRow = tweakRow(tweak, button);
                button.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda50
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1607lambda$tweaksTool$72$lolstripesgrootMainActivity(button, textViewMono, tweak, view);
                    }
                });
                linearLayoutTweakRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda51
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        button.performClick();
                    }
                });
                Ui.ripple(linearLayoutTweakRow);
                linearLayout2.addView(linearLayoutTweakRow, wide());
            } else {
                final Ui.Switch r9 = new Ui.Switch(this, Tweaks.isOn(this.policy, tweak));
                LinearLayout linearLayoutTweakRow2 = tweakRow(tweak, r9);
                r9.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda52
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MainActivity.this.m1610lambda$tweaksTool$76$lolstripesgrootMainActivity(r9, tweak, textViewMono, view);
                    }
                });
                linearLayoutTweakRow2.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda53
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        r9.performClick();
                    }
                });
                Ui.ripple(linearLayoutTweakRow2);
                linearLayout2.addView(linearLayoutTweakRow2, wide());
            }
        }
    }

    private LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    /* JADX INFO: renamed from: lambda$addTab$6$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1519lambda$addTab$6$lolstripesgrootMainActivity(String str, View view) {
        click(view);
        show(str);
        if (str.equals("home") && this.mainStarted && !this.rootBusy) {
            checkRoot(false);
        }
    }

    /* JADX INFO: renamed from: lambda$afterRoot$24$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1520lambda$afterRoot$24$lolstripesgrootMainActivity() {
        this.rootHeadline = "Root is on. Turning root hiding on…";
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("== Root hiding ==");
    }

    /* JADX INFO: renamed from: lambda$afterRoot$25$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1521lambda$afterRoot$25$lolstripesgrootMainActivity(Hider.Status status) {
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  " + Hider.summary(status, this.policy));
    }

    /* JADX INFO: renamed from: lambda$afterRoot$26$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1522lambda$afterRoot$26$lolstripesgrootMainActivity(String str) {
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  " + str);
    }

    /* JADX INFO: renamed from: lambda$afterRoot$27$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1523lambda$afterRoot$27$lolstripesgrootMainActivity() {
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  Meta App Safety on the hide list; old root traces cleaned; stock props set.");
    }

    /* JADX INFO: renamed from: lambda$afterRoot$28$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1524lambda$afterRoot$28$lolstripesgrootMainActivity() {
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  WARNING: stock props or Meta App Safety hiding did not fully apply. Press Apply now in Tools, Root hiding.");
    }

    /* JADX INFO: renamed from: lambda$afterRoot$29$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1525lambda$afterRoot$29$lolstripesgrootMainActivity(boolean z) {
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity(z ? "  KumperHide is armed for the next zygote; no app or headset restart." : "  WARNING: KumperHide is not armed. Hiding stays off until the next root.");
    }

    /* JADX INFO: renamed from: lambda$afterRoot$30$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1526lambda$afterRoot$30$lolstripesgrootMainActivity(boolean z, boolean z2) {
        this.rooted = true;
        this.shellRoot = true;
        this.rootBusy = false;
        this.rootHeadline = "";
        refreshRootStatus();
        show("home");
        if (z) {
            m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  Opening Stripes Bypass.");
            if (Sys.launch(this, "com.stripes.bypass")) {
                toast("Root is on. Opening Stripes Bypass.");
                return;
            } else {
                toast("Root is on, but Stripes Bypass would not open.");
                return;
            }
        }
        if (z2) {
            toast("Root is on. Root hiding is active.");
        } else if (this.policy.hideOn()) {
            toast("Root is on. KumperHide is armed; running apps are not hidden.");
        } else {
            toast("Root is on.");
        }
    }

    /* JADX INFO: renamed from: lambda$appendRootLog$31$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1527lambda$appendRootLog$31$lolstripesgrootMainActivity() {
        this.rootLogScroll.fullScroll(130);
    }

    /* JADX INFO: renamed from: lambda$appsPage$34$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1528lambda$appsPage$34$lolstripesgrootMainActivity(LinearLayout linearLayout, View view, boolean z) {
        linearLayout.setBackground(Ui.box(Ui.SURFACE, z ? Ui.LEAF : Ui.LINE2, Ui.dp(this, 10.0f), z ? Ui.dp(this, 2.0f) : 0));
    }

    /* JADX INFO: renamed from: lambda$appsPage$35$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1529lambda$appsPage$35$lolstripesgrootMainActivity(View view) {
        click(view);
        this.onlySuperuser = false;
        show("apps");
    }

    /* JADX INFO: renamed from: lambda$appsPage$36$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1530lambda$appsPage$36$lolstripesgrootMainActivity(View view) {
        click(view);
        this.onlySuperuser = true;
        show("apps");
    }

    /* JADX INFO: renamed from: lambda$askWirelessAtBoot$18$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1531lambda$askWirelessAtBoot$18$lolstripesgrootMainActivity(DialogInterface dialogInterface, int i) {
        if (Sys.openWirelessDebugging(this)) {
            return;
        }
        toast("That page would not open. Settings, Developer options, Wireless debugging.");
    }

    /* JADX INFO: renamed from: lambda$checkRoot$11$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1532lambda$checkRoot$11$lolstripesgrootMainActivity(boolean z, boolean z2, List list) {
        boolean z3 = this.rooted;
        this.rooted = z;
        if (z && !z3) {
            this.shellRoot = true;
        }
        if (z2 && z) {
            this.policy.note("fsh took root");
            if (!list.isEmpty()) {
                toast("Ran " + list.size() + (list.size() == 1 ? " script" : " scripts"));
            }
        }
        if (z) {
            refreshRootStatus();
        } else if (z2) {
            startRootFlow();
            return;
        }
        if (!this.inSetup && this.page.equals("home")) {
            if (z2 || z3 != z) {
                show("home");
            }
        }
    }

    /* JADX INFO: renamed from: lambda$checkRoot$12$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1533lambda$checkRoot$12$lolstripesgrootMainActivity(boolean z, final boolean z2) {
        boolean zHaveRoot = Shell.haveRoot();
        if (!zHaveRoot && z) {
            try {
                Thread.sleep(400L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (!Thread.currentThread().isInterrupted()) {
                zHaveRoot = Shell.haveRoot();
            }
        }
        final ArrayList arrayList = new ArrayList();
        if (zHaveRoot && z2) {
            Iterator<String> it = this.policy.scripts().iterator();
            while (it.hasNext()) {
                String[] strArrSplit = it.next().split("\\|", 3);
                if (strArrSplit.length == 3 && strArrSplit[0].equals("1")) {
                    Shell.run(true, strArrSplit[2]);
                    arrayList.add(strArrSplit[1]);
                }
            }
        }
        final boolean finalHaveRoot = zHaveRoot;
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda93
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1532lambda$checkRoot$11$lolstripesgrootMainActivity(finalHaveRoot, z2, arrayList);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$derootTool$85$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1534lambda$derootTool$85$lolstripesgrootMainActivity(Button button, boolean z) {
        button.setEnabled(true);
        if (z) {
            toast("Derooting. fsh closes and the headset restarts.");
        } else {
            toast("Deroot did not run. Root may not be active any more.");
        }
    }

    /* JADX INFO: renamed from: lambda$derootTool$86$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1535lambda$derootTool$86$lolstripesgrootMainActivity(final Button button) {
        String strDeroot = Rooter.deroot(this);
        final boolean z = strDeroot != null && strDeroot.contains("DEROOT_OK");
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1534lambda$derootTool$85$lolstripesgrootMainActivity(button, z);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$derootTool$87$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1536lambda$derootTool$87$lolstripesgrootMainActivity(final Button button, DialogInterface dialogInterface, int i) {
        button.setEnabled(false);
        this.policy.note("Deroot requested: root files and fsh are removed");
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda78
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1535lambda$derootTool$86$lolstripesgrootMainActivity(button);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$derootTool$88$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1537lambda$derootTool$88$lolstripesgrootMainActivity(final Button button, View view) {
        click(view);
        if (this.rooted) {
            new AlertDialog.Builder(this).setTitle("Deroot and remove fsh?").setMessage("fsh stops the root runtime, removes its files and leftovers, uninstalls fsh, then restarts the headset. Every app loses superuser and root hiding goes away.").setNegativeButton("No", (DialogInterface.OnClickListener) null).setPositiveButton("Deroot", new DialogInterface.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda9
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MainActivity.this.m1536lambda$derootTool$87$lolstripesgrootMainActivity(button, dialogInterface, i);
                }
            }).show();
        } else {
            toast("Take root on the Home screen first, so fsh can remove the root files.");
        }
    }

    /* JADX INFO: renamed from: lambda$developerButton$15$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1538lambda$developerButton$15$lolstripesgrootMainActivity(View view) {
        click(view);
        if (Sys.openDeveloperSettings(this)) {
            return;
        }
        toast("Developer options would not open. Turn on Developer Mode in the Meta Horizon phone app first.");
    }

    /* JADX INFO: renamed from: lambda$deviceTool$56$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1539lambda$deviceTool$56$lolstripesgrootMainActivity(final TextView textView) {
        Shell.Out outRun = Shell.run(false, "cat /proc/meminfo | head -3");
        Shell.Out outRun2 = Shell.run(false, "df -h /data | tail -1");
        Shell.Out outRun3 = Shell.run(false, "uptime");
        final String str = "Model     " + Shell.run(false, "getprop ro.product.model").text.trim() + "\nAndroid   " + Build.VERSION.RELEASE + "\n\n" + outRun.text + "\n" + outRun2.text + "\n" + outRun3.text;
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                textView.setText(str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$filesTool$51$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1540lambda$filesTool$51$lolstripesgrootMainActivity(LinearLayout linearLayout, String str, View view) {
        click(view);
        filesTool(linearLayout, parent(str));
    }

    /* JADX INFO: renamed from: lambda$filesTool$52$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1541lambda$filesTool$52$lolstripesgrootMainActivity(LinearLayout linearLayout, String str, String str2, View view) {
        click(view);
        filesTool(linearLayout, str + str2);
    }

    /* JADX INFO: renamed from: lambda$filesTool$53$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1542lambda$filesTool$53$lolstripesgrootMainActivity(LinearLayout linearLayout, Shell.Out out, final String str, final LinearLayout linearLayout2) {
        int i;
        linearLayout.removeAllViews();
        if (!out.ok()) {
            TextView textViewText = Ui.text(this, out.text.contains("Permission denied") ? this.rooted ? "fsh may not read that folder." : "Take root on the Home screen to read this one." : "Could not read that folder.", 14, Ui.MUTED);
            textViewText.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f));
            linearLayout.addView(textViewText, wide());
            return;
        }
        if (str.equals("/")) {
            i = 0;
        } else {
            LinearLayout linearLayoutIconRow = Ui.iconRow(this, R.drawable.ic_folder, "..", "Up one folder", null);
            linearLayoutIconRow.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda68
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MainActivity.this.m1540lambda$filesTool$51$lolstripesgrootMainActivity(linearLayout2, str, view);
                }
            });
            Ui.ripple(linearLayoutIconRow);
            linearLayout.addView(linearLayoutIconRow, wide());
            i = 1;
        }
        for (String str2 : out.text.split("\n")) {
            final String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                boolean zEndsWith = strTrim.endsWith("/");
                if (i > 0) {
                    addRule(linearLayout);
                }
                LinearLayout linearLayoutIconRow2 = Ui.iconRow(this, zEndsWith ? R.drawable.ic_folder : R.drawable.ic_file, zEndsWith ? strTrim.substring(0, strTrim.length() - 1) : strTrim, null, null);
                if (zEndsWith) {
                    linearLayoutIconRow2.setOnClickListener(new View.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda69
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            MainActivity.this.m1541lambda$filesTool$52$lolstripesgrootMainActivity(linearLayout2, str, strTrim, view);
                        }
                    });
                    Ui.ripple(linearLayoutIconRow2);
                }
                linearLayout.addView(linearLayoutIconRow2, wide());
                i++;
            }
        }
        if (i == 0) {
            TextView textViewText2 = Ui.text(this, "This folder is empty.", 14, Ui.MUTED);
            textViewText2.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f));
            linearLayout.addView(textViewText2, wide());
        }
    }

    /* JADX INFO: renamed from: lambda$filesTool$54$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1543lambda$filesTool$54$lolstripesgrootMainActivity(boolean z, final String str, final LinearLayout linearLayout, final LinearLayout linearLayout2) {
        final Shell.Out outRun = Shell.run(z, "ls -1Ap " + quote(str));
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda72
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1542lambda$filesTool$53$lolstripesgrootMainActivity(linearLayout, outRun, str, linearLayout2);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$fillAppList$38$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1544lambda$fillAppList$38$lolstripesgrootMainActivity(Context context, final Sys.App app, final ImageView imageView) {
        final Drawable drawableIconFor = Sys.iconFor(context, app.pkg);
        if (drawableIconFor != null) {
            this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda76
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.lambda$fillAppList$37(app, drawableIconFor, imageView);
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$fillAppList$39$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1545lambda$fillAppList$39$lolstripesgrootMainActivity(Hider.Status status) {
        refreshRootStatus();
        if (status.ok) {
            return;
        }
        toast("Saved, but the root runtime did not answer. The app keeps its old superuser state until root answers.");
    }

    /* JADX INFO: renamed from: lambda$fillAppList$40$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1546lambda$fillAppList$40$lolstripesgrootMainActivity() {
        final Hider.Status statusSync = Hider.sync(this, this.policy);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda83
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1545lambda$fillAppList$39$lolstripesgrootMainActivity(statusSync);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$fillAppList$41$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1547lambda$fillAppList$41$lolstripesgrootMainActivity(Sys.App app, Ui.Switch r5, View view) {
        String str;
        click(view);
        boolean z = !this.policy.has(app.pkg);
        this.policy.set(app.pkg, z);
        r5.setOn(z);
        this.policy.note((z ? "Gave superuser to " : "Took superuser from ") + app.name);
        if (z) {
            str = app.name + " was given superuser. Restart the app if it still says no root.";
        } else {
            str = app.name + " lost superuser";
        }
        toast(str);
        if (this.onlySuperuser && !z) {
            fillAppList();
        }
        if (this.rooted) {
            this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1546lambda$fillAppList$40$lolstripesgrootMainActivity();
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$freezeTool$58$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1548lambda$freezeTool$58$lolstripesgrootMainActivity(Button button, Shell.Out out, Sys.App app) {
        StringBuilder sbAppend;
        button.setEnabled(true);
        if (out.ok()) {
            sbAppend = new StringBuilder().append(app.name).append(" frozen");
        } else {
            sbAppend = new StringBuilder().append("Could not freeze ").append(app.name);
        }
        toast(sbAppend.toString());
        this.policy.note((out.ok() ? "Froze " : "Failed to freeze ") + app.name);
    }

    /* JADX INFO: renamed from: lambda$freezeTool$59$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1549lambda$freezeTool$59$lolstripesgrootMainActivity(final Sys.App app, final Button button) {
        final Shell.Out outRun = Shell.run(true, "pm disable-user --user 0 " + app.pkg);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda49
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1548lambda$freezeTool$58$lolstripesgrootMainActivity(button, outRun, app);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$freezeTool$60$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1550lambda$freezeTool$60$lolstripesgrootMainActivity(final Button button, final Sys.App app, View view) {
        click(view);
        if (!this.rooted) {
            toast("Take root first");
        } else {
            button.setEnabled(false);
            this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda67
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1549lambda$freezeTool$59$lolstripesgrootMainActivity(app, button);
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$hideTool$64$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1551lambda$hideTool$64$lolstripesgrootMainActivity() {
        Hider.sync(this, this.policy);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda95
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.refreshRootStatus();
            }
        });
    }

    /* JADX INFO: renamed from: lambda$hideTool$65$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1552lambda$hideTool$65$lolstripesgrootMainActivity(Ui.Switch r1, View view) {
        click(view);
        boolean z = !r1.isOn();
        r1.setOn(z);
        this.policy.hideOn(z);
        if (!this.rooted) {
            toast(z ? "Saved. It turns on with root." : "Saved");
        } else {
            toast(z ? "Root hiding is on" : "Root hiding is off");
            this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda37
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1551lambda$hideTool$64$lolstripesgrootMainActivity();
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$hideTool$67$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1553lambda$hideTool$67$lolstripesgrootMainActivity(Button button) {
        button.setEnabled(true);
        refreshRootStatus();
        toast("Root hiding is up to date");
    }

    /* JADX INFO: renamed from: lambda$hideTool$68$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1554lambda$hideTool$68$lolstripesgrootMainActivity(final Button button) {
        Hider.sync(this, this.policy);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1553lambda$hideTool$67$lolstripesgrootMainActivity(button);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$hideTool$69$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1555lambda$hideTool$69$lolstripesgrootMainActivity(final Button button, View view) {
        click(view);
        button.setEnabled(false);
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda86
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1554lambda$hideTool$68$lolstripesgrootMainActivity(button);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$homePage$10$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1556lambda$homePage$10$lolstripesgrootMainActivity(View view) {
        click(view);
        setupStep(0);
    }

    /* JADX INFO: renamed from: lambda$homePage$7$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1557lambda$homePage$7$lolstripesgrootMainActivity(Button button, View view) {
        click(view);
        button.setEnabled(false);
        button.setText("Starting…");
        startRootFlow();
    }

    /* JADX INFO: renamed from: lambda$homePage$8$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1558lambda$homePage$8$lolstripesgrootMainActivity(Ui.Switch r1, View view) {
        click(view);
        boolean z = !r1.isOn();
        r1.setOn(z);
        this.policy.autoRoot(z);
        if (z) {
            prepareAutoRoot();
        }
    }

    /* JADX INFO: renamed from: lambda$loadApps$32$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1559lambda$loadApps$32$lolstripesgrootMainActivity(List list) {
        this.apps = list;
        if (this.page.equals("apps")) {
            fillAppList();
        }
    }

    /* JADX INFO: renamed from: lambda$loadApps$33$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1560lambda$loadApps$33$lolstripesgrootMainActivity() {
        boolean z;
        final List<Sys.App> listApps = Sys.apps(getApplicationContext());
        for (String str : this.policy.granted()) {
            Iterator<Sys.App> it = listApps.iterator();
            while (true) {
                if (it.hasNext()) {
                    if (it.next().pkg.equals(str)) {
                        z = true;
                        break;
                    }
                } else {
                    z = false;
                    break;
                }
            }
            if (!z) {
                this.policy.set(str, false);
            }
        }
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda65
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1559lambda$loadApps$32$lolstripesgrootMainActivity(listApps);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$onRootTool$61$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1561lambda$onRootTool$61$lolstripesgrootMainActivity(Ui.Switch r1, String str, View view) {
        click(view);
        boolean z = !r1.isOn();
        r1.setOn(z);
        this.policy.setScript(str, z);
    }

    /* JADX INFO: renamed from: lambda$onRootTool$62$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m1562lambda$onRootTool$62$lolstripesgrootMainActivity(String str, LinearLayout linearLayout, View view) {
        this.policy.removeScript(str);
        onRootTool(linearLayout);
        toast("Removed");
        return true;
    }

    /* JADX INFO: renamed from: lambda$onRootTool$63$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1563lambda$onRootTool$63$lolstripesgrootMainActivity(EditText editText, EditText editText2, LinearLayout linearLayout, View view) {
        click(view);
        if (editText.getText().length() == 0 || editText2.getText().length() == 0) {
            toast("Give it a name and a command");
        } else {
            this.policy.addScript(editText.getText().toString(), editText2.getText().toString());
            onRootTool(linearLayout);
        }
    }

    /* JADX INFO: renamed from: lambda$openVault$3$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1564lambda$openVault$3$lolstripesgrootMainActivity(boolean z) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (z) {
            startMain();
        } else {
            startScreen("fsh's protected files could not be opened. Install the original APK again.", true);
        }
    }

    /* JADX INFO: renamed from: lambda$openVault$4$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1565lambda$openVault$4$lolstripesgrootMainActivity(Context context) {
        final boolean zOpen = Vault.open(context);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda90
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1564lambda$openVault$3$lolstripesgrootMainActivity(zOpen);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$outputTool$50$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1566lambda$outputTool$50$lolstripesgrootMainActivity(boolean z, String str, final TextView textView) {
        final Shell.Out outRun = Shell.run(z, str);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                TextView textView2 = textView;
                Shell.Out out = outRun;
                textView2.setText(out.text.isEmpty() ? "(nothing)" : out.text);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$paintTerm$46$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1567lambda$paintTerm$46$lolstripesgrootMainActivity() {
        this.termScroll.fullScroll(130);
    }

    /* JADX INFO: renamed from: lambda$pcTool$78$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1568lambda$pcTool$78$lolstripesgrootMainActivity(Shell.Out out, TextView textView, Shell.Out out2) {
        String str;
        String strTrim = out.text.trim();
        if (out2.ok()) {
            if (strTrim.isEmpty()) {
                strTrim = "<headset ip>";
            }
            str = "On. From your computer:\nadb connect " + strTrim + ":5555";
        } else {
            str = "Could not turn it on.";
        }
        textView.setText(str);
        this.policy.note("Turned on wireless adb for a computer");
    }

    /* JADX INFO: renamed from: lambda$pcTool$79$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1569lambda$pcTool$79$lolstripesgrootMainActivity(final TextView textView) {
        Shell.run(true, "setprop service.adb.tcp.port 5555");
        Shell.run(true, "stop adbd");
        final Shell.Out outRun = Shell.run(true, "start adbd");
        final Shell.Out outRun2 = Shell.run(false, "ip route get 1 2>/dev/null | awk '{print $7; exit}'");
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda84
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1568lambda$pcTool$78$lolstripesgrootMainActivity(outRun2, textView, outRun);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$pcTool$80$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1570lambda$pcTool$80$lolstripesgrootMainActivity(final TextView textView, View view) {
        click(view);
        if (this.rooted) {
            this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda66
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1569lambda$pcTool$79$lolstripesgrootMainActivity(textView);
                }
            });
        } else {
            toast("Take root first");
        }
    }

    /* JADX INFO: renamed from: lambda$powerTool$82$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1571lambda$powerTool$82$lolstripesgrootMainActivity(final String[] strArr, DialogInterface dialogInterface, int i) {
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda70
            @Override // java.lang.Runnable
            public final void run() {
                Shell.run(true, strArr[1]);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$powerTool$83$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1572lambda$powerTool$83$lolstripesgrootMainActivity(final String[] strArr, View view) {
        click(view);
        if (!this.rooted) {
            toast("Take root first");
            return;
        }
        new AlertDialog.Builder(this).setTitle(strArr[0] + "?").setMessage("The headset will " + strArr[0].toLowerCase(Locale.US) + " now. Root goes away.").setNegativeButton("No", (DialogInterface.OnClickListener) null).setPositiveButton("Yes", new DialogInterface.OnClickListener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda81
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.m1571lambda$powerTool$82$lolstripesgrootMainActivity(strArr, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: renamed from: lambda$prepareAutoRoot$16$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1573lambda$prepareAutoRoot$16$lolstripesgrootMainActivity(int i) {
        String str;
        if (i == 1) {
            str = "Wireless debugging is on. fsh takes root when the headset starts.";
        } else {
            str = i == 0 ? "Android asks to allow Wireless debugging. Tap Allow." : "Saved. To let fsh turn Wireless debugging on, pair it in Setup first.";
        }
        toast(str);
    }

    /* JADX INFO: renamed from: lambda$prepareAutoRoot$17$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1574lambda$prepareAutoRoot$17$lolstripesgrootMainActivity() {
        grantStartPermissions();
        int iEnableWirelessDebugging = Sys.enableWirelessDebugging(this);
        if (iEnableWirelessDebugging < 0 && Shell.haveRoot()) {
            Shell.run(true, "settings put global adb_wifi_enabled 1");
            iEnableWirelessDebugging = Sys.enableWirelessDebugging(this);
        }
        final int enabled = iEnableWirelessDebugging;
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda71
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1573lambda$prepareAutoRoot$16$lolstripesgrootMainActivity(enabled);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$refreshRootStatus$13$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1575lambda$refreshRootStatus$13$lolstripesgrootMainActivity(Shell.Out out, Hider.Status status) {
        this.hideChecking = false;
        String strTrim = out.text.trim();
        if (out.ok() && "0".equals(strTrim)) {
            this.rootState = "Running";
        } else {
            this.rootState = "Not running";
        }
        this.hideRaw = status.raw;
        this.hideEngineActive = status.engineActive();
        this.hideEngineArmed = status.engineArmed();
        this.hideState = Hider.summary(status, this.policy);
        if (this.inSetup) {
            return;
        }
        if (this.page.equals("home")) {
            show("home");
        } else if (this.page.equals("tool:hide")) {
            show("tool:hide");
        }
    }

    /* JADX INFO: renamed from: lambda$refreshRootStatus$14$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1576lambda$refreshRootStatus$14$lolstripesgrootMainActivity() {
        final Shell.Out outRun = Shell.run(true, "id -u 2>/dev/null");
        final Hider.Status status = Hider.status();
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda26
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1575lambda$refreshRootStatus$13$lolstripesgrootMainActivity(outRun, status);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$runLine$44$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1577lambda$runLine$44$lolstripesgrootMainActivity(Shell.Out out, TextView textView) {
        this.termOut.append(out.text);
        paintTerm(textView);
    }

    /* JADX INFO: renamed from: lambda$runLine$45$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1578lambda$runLine$45$lolstripesgrootMainActivity(boolean z, String str, final TextView textView) {
        final Shell.Out outRun = Shell.run(z, str);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda94
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1577lambda$runLine$44$lolstripesgrootMainActivity(outRun, textView);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$setupStep$100$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1579lambda$setupStep$100$lolstripesgrootMainActivity(View view) {
        click(view);
        this.policy.paired(false);
        this.pairDone = false;
        this.pairNote = "";
        this.pairCode = "";
        this.pairPortText = "";
        this.pairManual = false;
        this.pairSearchError = "";
        this.connBusy = false;
        if (this.pairWatchOn) {
            this.pairWatchOn = false;
            Adb.stopPairingWatch();
        }
        if (this.connWatchOn) {
            this.connWatchOn = false;
            Adb.stopConnectionWatch();
        }
        Adb.forgetIdentity();
        setupStep(2);
    }

    /* JADX INFO: renamed from: lambda$setupStep$101$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1580lambda$setupStep$101$lolstripesgrootMainActivity(View view) {
        click(view);
        setupStep(1);
    }

    /* JADX INFO: renamed from: lambda$setupStep$102$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1581lambda$setupStep$102$lolstripesgrootMainActivity(View view) {
        click(view);
        if (this.pairWatchOn) {
            this.pairWatchOn = false;
            Adb.stopPairingWatch();
        }
        this.policy.setupDone(true);
        show("home");
        checkRoot(false);
    }

    /* JADX INFO: renamed from: lambda$setupStep$89$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1582lambda$setupStep$89$lolstripesgrootMainActivity(View view) {
        click(view);
        if (Sys.openDeveloperSettings(this)) {
            return;
        }
        toast("Developer options would not open. Turn on Developer Mode in the Meta Horizon phone app first.");
    }

    /* JADX INFO: renamed from: lambda$setupStep$90$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1583lambda$setupStep$90$lolstripesgrootMainActivity(View view) {
        click(view);
        setupStep(1);
    }

    /* JADX INFO: renamed from: lambda$setupStep$91$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1584lambda$setupStep$91$lolstripesgrootMainActivity(View view) {
        click(view);
        if (Sys.openWirelessDebugging(this)) {
            return;
        }
        toast("That page would not open. Settings, Developer options, Wireless debugging.");
    }

    /* JADX INFO: renamed from: lambda$setupStep$92$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1585lambda$setupStep$92$lolstripesgrootMainActivity(View view) {
        click(view);
        setupStep(0);
    }

    /* JADX INFO: renamed from: lambda$setupStep$93$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1586lambda$setupStep$93$lolstripesgrootMainActivity(View view) {
        click(view);
        setupStep(2);
    }

    /* JADX INFO: renamed from: lambda$setupStep$94$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1587lambda$setupStep$94$lolstripesgrootMainActivity(EditText editText, Button button, TextView textView) {
        Integer numPairPortNow = pairPortNow();
        boolean zPairingCodeOk = Native.pairingCodeOk(this.pairCode);
        boolean z = (numPairPortNow == null || !zPairingCodeOk || this.pairBusy) ? false : true;
        editText.setVisibility((this.pairManual && Adb.pairingPort() == null) ? 0 : 8);
        button.setEnabled(z);
        button.setAlpha(z ? 1.0f : 0.45f);
        if (this.pairCode.isEmpty()) {
            textView.setText("");
        } else if (zPairingCodeOk) {
            textView.setText(numPairPortNow == null ? "That looks like a pairing code. Waiting for the pairing port." : "That looks like a pairing code.");
            textView.setTextColor(Ui.LEAF);
        } else {
            textView.setText("A pairing code is six digits.");
            textView.setTextColor(Ui.MUTED);
        }
    }

    /* JADX INFO: renamed from: lambda$setupStep$95$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1588lambda$setupStep$95$lolstripesgrootMainActivity() {
        if (!this.inSetup || this.setupAt != 2 || this.pairPortLine == null || this.pairDone || Adb.connected() || Adb.pairingPort() != null || this.pairManual) {
            return;
        }
        this.pairManual = true;
        paintPairLine();
    }

    /* JADX INFO: renamed from: lambda$setupStep$96$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1589lambda$setupStep$96$lolstripesgrootMainActivity(boolean z, String str) {
        this.pairBusy = false;
        if (!z) {
            this.pairDone = false;
            this.pairNote = "Pairing failed: " + str + ". Keep the window open and tap Pair again.";
            setupStep(2);
            return;
        }
        this.pairDone = true;
        this.policy.paired(true);
        this.pairNote = "";
        this.pairWatchOn = false;
        Adb.stopPairingWatch();
        this.connWatchOn = true;
        this.connBusy = true;
        Adb.startConnectionWatch();
        this.policy.note("Paired fsh with the headset's wireless debugging");
        setupStep(2);
    }

    /* JADX INFO: renamed from: lambda$setupStep$97$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1590lambda$setupStep$97$lolstripesgrootMainActivity(View view) {
        click(view);
        Integer numPairPortNow = pairPortNow();
        if (numPairPortNow == null || !Native.pairingCodeOk(this.pairCode) || this.pairBusy) {
            return;
        }
        this.pairBusy = true;
        this.pairNote = "Pairing… Keep the pairing window open.";
        setupStep(2);
        Adb.pair(numPairPortNow.intValue(), this.pairCode, new Adb.Done() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda2
            @Override // lol.stripes.groot.Adb.Done
            public final void done(boolean z, String str) {
                MainActivity.this.m1589lambda$setupStep$96$lolstripesgrootMainActivity(z, str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$setupStep$98$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1591lambda$setupStep$98$lolstripesgrootMainActivity(View view) {
        click(view);
        if (Sys.openWirelessDebugging(this)) {
            return;
        }
        toast("That page would not open. Settings, Developer options, Wireless debugging.");
    }

    /* JADX INFO: renamed from: lambda$setupStep$99$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1592lambda$setupStep$99$lolstripesgrootMainActivity(View view) {
        click(view);
        if (Sys.openWirelessDebugging(this)) {
            return;
        }
        toast("That page would not open. Settings, Developer options, Wireless debugging.");
    }

    /* JADX INFO: renamed from: lambda$startMain$1$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1593lambda$startMain$1$lolstripesgrootMainActivity() {
        Rooter.wipeStage(getApplicationContext());
    }

    /* JADX INFO: renamed from: lambda$startMain$2$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1594lambda$startMain$2$lolstripesgrootMainActivity(View view) {
        this.sounds = !this.sounds;
        if (this.sound != null) {
            this.sound.setEnabled(this.sounds);
        }
        this.soundIcon.setImageResource(this.sounds ? R.drawable.ic_sound_on : R.drawable.ic_sound_off);
        this.soundIcon.setColorFilter(this.sounds ? Ui.MUTED : Ui.FAINT, PorterDuff.Mode.SRC_IN);
        click(view);
    }

    /* JADX INFO: renamed from: lambda$startRootFlow$20$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1596lambda$startRootFlow$20$lolstripesgrootMainActivity(final String str) {
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda85
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1595lambda$startRootFlow$19$lolstripesgrootMainActivity(str);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$startRootFlow$21$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1597lambda$startRootFlow$21$lolstripesgrootMainActivity(Rooter.Result result) {
        this.rootBusy = false;
        this.rootHeadline = "";
        show("home");
        this.policy.note("Root failed: " + result.message);
        String message = result.message == null ? "Root failed." : result.message.split("\n")[0].trim();
        if (message.length() > 110) {
            message = message.substring(0, 107) + "…";
        }
        toast(message);
    }

    /* JADX INFO: renamed from: lambda$startRootFlow$22$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1598lambda$startRootFlow$22$lolstripesgrootMainActivity(RuntimeException runtimeException) {
        this.rooted = true;
        this.shellRoot = true;
        this.rootBusy = false;
        this.rootHeadline = "";
        m1595lambda$startRootFlow$19$lolstripesgrootMainActivity("  WARNING: Root is on, but a setup step failed: " + String.valueOf(runtimeException));
        refreshRootStatus();
        show("home");
        toast("Root is on, but a setup step failed. Press Apply now in Tools, Root hiding.");
    }

    /* JADX INFO: renamed from: lambda$startRootFlow$23$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1599lambda$startRootFlow$23$lolstripesgrootMainActivity() {
        final Rooter.Result resultRun = Rooter.run(this, new Rooter.Listener() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda40
            @Override // lol.stripes.groot.Rooter.Listener
            public final void log(String str) {
                MainActivity.this.m1596lambda$startRootFlow$20$lolstripesgrootMainActivity(str);
            }
        });
        if (!resultRun.ok) {
            this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda41
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1597lambda$startRootFlow$21$lolstripesgrootMainActivity(resultRun);
                }
            });
            return;
        }
        try {
            afterRoot();
        } catch (RuntimeException e) {
            this.policy.note("Root setup step failed: " + String.valueOf(e));
            this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda42
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.m1598lambda$startRootFlow$22$lolstripesgrootMainActivity(e);
                }
            });
        }
    }

    /* JADX INFO: renamed from: lambda$startScreen$5$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1600lambda$startScreen$5$lolstripesgrootMainActivity(View view) {
        click(view);
        openVault();
    }

    /* JADX INFO: renamed from: lambda$termPage$42$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ boolean m1601lambda$termPage$42$lolstripesgrootMainActivity(EditText editText, TextView textView, TextView textView2, int i, KeyEvent keyEvent) {
        String string = editText.getText().toString();
        editText.setText("");
        runLine(string, textView);
        return true;
    }

    /* JADX INFO: renamed from: lambda$termPage$43$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1602lambda$termPage$43$lolstripesgrootMainActivity(String str, EditText editText, TextView textView, View view) {
        click(view);
        if (!str.equals("↑")) {
            runLine(str, textView);
        } else {
            if (this.termHistory.isEmpty()) {
                return;
            }
            this.termAt = Math.max(0, this.termAt - 1);
            editText.setText(this.termHistory.get(this.termAt));
            editText.setSelection(editText.getText().length());
        }
    }

    /* JADX INFO: renamed from: lambda$toolPage$48$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1603lambda$toolPage$48$lolstripesgrootMainActivity(View view) {
        click(view);
        show("tools");
    }

    /* JADX INFO: renamed from: lambda$toolsPage$47$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1604lambda$toolsPage$47$lolstripesgrootMainActivity(Tool tool, View view) {
        click(view);
        show("tool:" + tool.id);
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$70$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1605lambda$tweaksTool$70$lolstripesgrootMainActivity(Button button, TextView textView, Tweaks.Tweak tweak, Tweaks.Result result) {
        StringBuilder sbAppend;
        String str;
        button.setEnabled(true);
        textView.setText(tweakLine(tweak, result, true));
        if (result.ok) {
            sbAppend = new StringBuilder().append(tweak.label);
            str = " done";
        } else {
            sbAppend = new StringBuilder().append(tweak.label);
            str = " failed";
        }
        toast(sbAppend.append(str).toString());
        this.policy.note("Bypass " + tweak.label + (result.ok ? ": done" : ": failed"));
        if (result.ok) {
            return;
        }
        tweakFailed(tweak.label, result.text);
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$71$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1606lambda$tweaksTool$71$lolstripesgrootMainActivity(final Tweaks.Tweak tweak, final Button button, final TextView textView) {
        final Tweaks.Result resultAction = Tweaks.action(tweak.id);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda82
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1605lambda$tweaksTool$70$lolstripesgrootMainActivity(button, textView, tweak, resultAction);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$72$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1607lambda$tweaksTool$72$lolstripesgrootMainActivity(final Button button, final TextView textView, final Tweaks.Tweak tweak, View view) {
        click(view);
        if (!this.rooted) {
            toast("Take root first");
            return;
        }
        button.setEnabled(false);
        textView.setText(tweak.label + ": running…");
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda47
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1606lambda$tweaksTool$71$lolstripesgrootMainActivity(tweak, button, textView);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$74$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1608lambda$tweaksTool$74$lolstripesgrootMainActivity(Tweaks.Result result, Tweaks.Tweak tweak, boolean z, TextView textView) {
        String str;
        if (result.ok) {
            this.policy.setTweakApplied(tweak.id, z);
        }
        textView.setText(tweakLine(tweak, result, z));
        String str2 = tweak.label;
        if (result.ok) {
            str = z ? " on" : " off";
        } else {
            str = " failed";
        }
        toast(str2 + str);
        this.policy.note("Bypass " + tweak.label + (z ? " on" : " off") + (result.ok ? "" : " (failed)"));
        if (result.ok) {
            return;
        }
        tweakFailed(tweak.label, result.text);
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$75$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1609lambda$tweaksTool$75$lolstripesgrootMainActivity(final Tweaks.Tweak tweak, final boolean z, final TextView textView) {
        final Tweaks.Result result = Tweaks.set(tweak.id, z);
        this.ui.post(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1608lambda$tweaksTool$74$lolstripesgrootMainActivity(result, tweak, z, textView);
            }
        });
    }

    /* JADX INFO: renamed from: lambda$tweaksTool$76$lol-stripes-groot-MainActivity, reason: not valid java name */
    /* synthetic */ void m1610lambda$tweaksTool$76$lolstripesgrootMainActivity(Ui.Switch r3, final Tweaks.Tweak tweak, final TextView textView, View view) {
        click(view);
        final boolean z = !r3.isOn();
        r3.setOn(z);
        Tweaks.save(this.policy, tweak, z);
        if (!this.rooted) {
            toast(z ? "Saved. It turns on with root." : "Saved");
            return;
        }
        textView.setText(tweak.label + (z ? ": turning on…" : ": turning off…"));
        this.io.execute(new Runnable() { // from class: lol.stripes.groot.MainActivity$$ExternalSyntheticLambda102
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.m1609lambda$tweaksTool$75$lolstripesgrootMainActivity(tweak, z, textView);
            }
        });
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.policy = new Policy(this);
        this.sound = new SoundEngine(this);
        this.sound.setEnabled(this.sounds);
        Intent intent = getIntent();
        this.autoRootPending = intent != null && intent.getBooleanExtra("lol.stripes.groot.AUTOROOT", false);
        this.bootAsk = intent != null && intent.getBooleanExtra("lol.stripes.groot.BOOT", false);
        setContentView(FshVisual.splash(this, this::openVault));
    }

    @Override // android.app.Activity
    protected void onPause() {
        if (this.sound != null) {
            this.sound.onPause();
        }
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.watcher != null) {
            unregisterReceiver(this.watcher);
            this.watcher = null;
        }
        this.ui.removeCallbacksAndMessages(null);
        Adb.stopPairingWatch();
        Vault.close();
        if (this.sound != null) {
            this.sound.onDestroy();
        }
        this.io.shutdownNow();
        this.icons.shutdownNow();
        super.onDestroy();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.sound != null) {
            this.sound.onResume();
        }
        if (!this.mainStarted || this.rootBusy) {
            return;
        }
        checkRoot(false);
    }
}
