package lol.stripes.groot;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/* JADX INFO: loaded from: classes.dex */
final class Policy {
    private static final String AUTO_ROOT = "auto_root";
    private static final String FILE = "groot";
    private static final String GRANTED = "granted";
    private static final String HIDE_ON = "hide_on";
    private static final String HISTORY = "history";
    private static final int HISTORY_MAX = 200;
    private static final String PAIRED = "paired";
    private static final String SCRIPTS = "scripts";
    private static final String SETUP_DONE = "setup_done";
    private static final String SYNCED = "synced_rows";
    private static final String TWEAKS_APPLIED = "tweaks_applied";
    private static final String TWEAKS_OFF = "tweaks_off";
    private static final String TWEAKS_ON = "tweaks_on";
    private final SharedPreferences prefs;

    Policy(Context context) {
        this.prefs = context.getSharedPreferences(FILE, 0);
    }

    private static long stamp(String str) {
        try {
            return Long.parseLong(str.split("\u0000", 2)[0]);
        } catch (RuntimeException e) {
            return 0L;
        }
    }

    void addScript(String str, String str2) {
        LinkedHashSet linkedHashSet = new LinkedHashSet(this.prefs.getStringSet(SCRIPTS, new LinkedHashSet()));
        linkedHashSet.add("1|" + str.replace('|', ' ') + "|" + str2.replace('|', ' '));
        this.prefs.edit().putStringSet(SCRIPTS, linkedHashSet).apply();
    }

    void autoRoot(boolean z) {
        this.prefs.edit().putBoolean(AUTO_ROOT, z).apply();
    }

    boolean autoRoot() {
        return this.prefs.getBoolean(AUTO_ROOT, false);
    }

    int count() {
        return granted().size();
    }

    Set<String> granted() {
        return new HashSet(this.prefs.getStringSet(GRANTED, new HashSet()));
    }

    boolean has(String str) {
        return granted().contains(str);
    }

    void hideOn(boolean z) {
        this.prefs.edit().putBoolean(HIDE_ON, z).apply();
    }

    boolean hideOn() {
        return this.prefs.getBoolean(HIDE_ON, true);
    }

    List<String[]> history() {
        ArrayList arrayList = new ArrayList(this.prefs.getStringSet(HISTORY, new LinkedHashSet()));
        arrayList.sort(new Comparator() { // from class: lol.stripes.groot.Policy$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(Policy.stamp((String) obj2), Policy.stamp((String) obj));
            }
        });
        ArrayList arrayList2 = new ArrayList();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            String[] strArrSplit = ((String) it.next()).split("\u0000", 3);
            if (strArrSplit.length == 3) {
                arrayList2.add(new String[]{strArrSplit[1], strArrSplit[2]});
            }
        }
        return arrayList2;
    }

    void note(String str) {
        String str2 = new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
        ArrayList arrayList = new ArrayList(this.prefs.getStringSet(HISTORY, new LinkedHashSet()));
        arrayList.add(System.currentTimeMillis() + "\u0000" + str2 + "\u0000" + str);
        while (arrayList.size() > HISTORY_MAX) {
            arrayList.remove(0);
        }
        this.prefs.edit().putStringSet(HISTORY, new LinkedHashSet(arrayList)).apply();
    }

    void paired(boolean z) {
        this.prefs.edit().putBoolean(PAIRED, z).apply();
    }

    boolean paired() {
        return this.prefs.getBoolean(PAIRED, false);
    }

    void removeScript(String str) {
        LinkedHashSet linkedHashSet = new LinkedHashSet(this.prefs.getStringSet(SCRIPTS, new LinkedHashSet()));
        linkedHashSet.remove(str);
        this.prefs.edit().putStringSet(SCRIPTS, linkedHashSet).apply();
    }

    List<String> scripts() {
        ArrayList arrayList = new ArrayList(this.prefs.getStringSet(SCRIPTS, new LinkedHashSet()));
        arrayList.sort(new Comparator() { // from class: lol.stripes.groot.Policy$$ExternalSyntheticLambda1
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((String) obj).compareTo((String) obj2);
            }
        });
        return arrayList;
    }

    void set(String str, boolean z) {
        Set<String> setGranted = granted();
        if (z) {
            setGranted.add(str);
        } else {
            setGranted.remove(str);
        }
        this.prefs.edit().putStringSet(GRANTED, setGranted).apply();
    }

    void setScript(String str, boolean z) {
        LinkedHashSet linkedHashSet = new LinkedHashSet(this.prefs.getStringSet(SCRIPTS, new LinkedHashSet()));
        linkedHashSet.remove(str);
        linkedHashSet.add((z ? "1" : "0") + str.substring(1));
        this.prefs.edit().putStringSet(SCRIPTS, linkedHashSet).apply();
    }

    void setSyncedRows(Set<String> set) {
        this.prefs.edit().putStringSet(SYNCED, new HashSet(set)).apply();
    }

    void setTweak(String str, boolean z) {
        Set<String> setTweaksOn = tweaksOn();
        if (z) {
            setTweaksOn.add(str);
        } else {
            setTweaksOn.remove(str);
        }
        this.prefs.edit().putStringSet(TWEAKS_ON, setTweaksOn).apply();
    }

    void setTweakApplied(String str, boolean z) {
        Set<String> setTweaksApplied = tweaksApplied();
        if (z) {
            setTweaksApplied.add(str);
        } else {
            setTweaksApplied.remove(str);
        }
        this.prefs.edit().putStringSet(TWEAKS_APPLIED, setTweaksApplied).apply();
    }

    void setTweakOff(String str, boolean z) {
        Set<String> setTweaksOff = tweaksOff();
        if (z) {
            setTweaksOff.add(str);
        } else {
            setTweaksOff.remove(str);
        }
        this.prefs.edit().putStringSet(TWEAKS_OFF, setTweaksOff).apply();
    }

    void setupDone(boolean z) {
        this.prefs.edit().putBoolean(SETUP_DONE, z).apply();
    }

    boolean setupDone() {
        return this.prefs.getBoolean(SETUP_DONE, false);
    }

    Set<String> syncedRows() {
        return new HashSet(this.prefs.getStringSet(SYNCED, new HashSet()));
    }

    Set<String> tweaksApplied() {
        return new HashSet(this.prefs.getStringSet(TWEAKS_APPLIED, new HashSet()));
    }

    Set<String> tweaksOff() {
        return new HashSet(this.prefs.getStringSet(TWEAKS_OFF, new HashSet()));
    }

    Set<String> tweaksOn() {
        return new HashSet(this.prefs.getStringSet(TWEAKS_ON, new HashSet()));
    }
}
