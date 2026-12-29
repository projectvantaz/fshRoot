package lol.stripes.groot;

import android.content.Context;
import com.trinadhthatakula.wadb.WadbShellResult;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
final class Hider {
    static final String APPSAFETY = "com.oculus.appsafety";
    private static final String HEREDOC = "KUMPER_EOF";
    static final String HIDE_SCRIPT = "/data/local/tmp/.sx7k/sxh";
    static final String STAGE = "/data/local/tmp/.sx7k";
    static final String SU_BIN = "/debug_ramdisk/kumper64";
    private static final String SYNC_SCRIPT = "/data/local/tmp/.sx7k/sxt";
    static final String[] ALWAYS_ALLOWED = {"lol.stripes.groot", "com.stripes.bypass"};
    private static final Pattern PKG_UID = Pattern.compile("^package:(\\S+)\\s+uid:(\\d+)");
    private static final String BRIDGE_SO = "libkhider.so";

    static final class Status {
        int hidden;
        boolean hideOn;
        boolean ok;
        String engineSetting = "";
        String engineState = "";
        String hideList = "";
        String raw = "";

        Status() {
        }

        boolean engineActive() {
            return "active".equals(this.engineState);
        }

        boolean engineArmed() {
            return "armed".equals(this.engineState);
        }
    }

    private Hider() {
    }

    private static Map<String, String> appsWithUid(String str) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (String str2 : rootScript(str).split("\n")) {
            Matcher matcher = PKG_UID.matcher(str2.trim());
            if (matcher.find()) {
                linkedHashMap.put(matcher.group(1), matcher.group(2));
            }
        }
        return linkedHashMap;
    }

    static String arm() {
        StringBuilder sb = new StringBuilder();
        sb.append("pidof kumperd >/dev/null 2>&1 || { echo KUMPER_ARM_OLD_RUNTIME; exit 0; }\n");
        sb.append("RP=/debug_ramdisk/resetprop\n");
        sb.append("[ -x \"$RP\" ] || RP=/data/adb/kumper/resetprop\n");
        sb.append("if [ ! -x \"$RP\" ]; then mkdir -p /data/local/tmp/.sx7k 2>/dev/null; ln -sf /debug_ramdisk/kumper64 /data/local/tmp/.sx7k/resetprop 2>/dev/null; RP=/data/local/tmp/.sx7k/resetprop; fi\n");
        sb.append("[ -x \"$RP\" ] || { echo KUMPER_ARM_NO_RESETPROP; exit 0; }\n");
        sb.append("\"$RP\" -n ro.dalvik.vm.native.bridge " + BRIDGE_SO + " >/dev/null 2>&1\n");
        sb.append("case \"$(getprop ro.dalvik.vm.native.bridge 2>/dev/null)\" in\n");
        sb.append("  " + BRIDGE_SO + "*) echo KUMPER_ARMED ;;\n");
        sb.append("  *) echo KUMPER_ARM_FAILED ;;\n");
        sb.append("esac\n");
        return rootScript(sb.toString());
    }

    private static String between(String str, String str2, String str3) {
        int iIndexOf;
        int iIndexOf2;
        return (str != null && (iIndexOf = str.indexOf(str2)) >= 0 && (iIndexOf2 = str.indexOf(str3, str2.length() + iIndexOf)) >= 0) ? str.substring(iIndexOf + str2.length(), iIndexOf2) : "";
    }

    static List<String> grantedList(Policy policy) {
        return new ArrayList(policy.granted());
    }

    static Status parse(String str) {
        Status status = new Status();
        if (str == null) {
            str = "";
        }
        status.raw = str;
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (String str2 : status.raw.split("\n")) {
            int iIndexOf = str2.indexOf(61);
            if (iIndexOf > 0) {
                linkedHashMap.put(str2.substring(0, iIndexOf).trim(), str2.substring(iIndexOf + 1).trim());
            }
        }
        status.ok = linkedHashMap.containsKey("kumper_hide_engine_state") || linkedHashMap.containsKey("kumper_hide_list");
        status.engineSetting = linkedHashMap.containsKey("kumper_hide_engine_setting") ? (String) linkedHashMap.get("kumper_hide_engine_setting") : "";
        status.engineState = linkedHashMap.containsKey("kumper_hide_engine_state") ? (String) linkedHashMap.get("kumper_hide_engine_state") : "";
        status.hideList = linkedHashMap.containsKey("kumper_hide_list") ? (String) linkedHashMap.get("kumper_hide_list") : "";
        status.hideOn = "enforced".equals(status.hideList);
        try {
            status.hidden = Integer.parseInt((String) linkedHashMap.getOrDefault("kumper_hide_count", "0"));
        } catch (NumberFormatException e) {
            status.hidden = 0;
        }
        return status;
    }

    /* JADX WARN: Code duplicated, block: B:25:0x0063  */
    /* JADX WARN: Code duplicated, block: B:31:0x0066 A[SYNTHETIC] */
    static Set<String> parseHideList(String str) {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (str == null) {
            return linkedHashSet;
        }
        for (String str2 : str.split("\n")) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                int iIndexOf = strTrim.indexOf(124);
                if (iIndexOf >= 0) {
                    String strTrim2 = strTrim.substring(0, iIndexOf).trim();
                    String strTrim3 = strTrim.substring(iIndexOf + 1).trim();
                    if (strTrim3.isEmpty() || strTrim3.equals(strTrim2)) {
                        strTrim = strTrim2;
                        if (strTrim.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) {
                            linkedHashSet.add(strTrim);
                        }
                    }
                } else if (strTrim.indexOf(32) <= 0 && strTrim.indexOf(9) <= 0) {
                    if (strTrim.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) {
                        linkedHashSet.add(strTrim);
                    }
                }
            }
        }
        return linkedHashSet;
    }

    static String rootScript(String str) {
        if (Adb.connected()) {
            try {
                WadbShellResult wadbShellResultShell = Adb.shell("mkdir -p /data/local/tmp/.sx7k 2>/dev/null\nchmod 0700 /data/local/tmp/.sx7k 2>/dev/null\ncat > /data/local/tmp/.sx7k/sxt <<'KUMPER_EOF'\n" + str + "\nKUMPER_EOF\nsu -c 'sh /data/local/tmp/.sx7k/sxt' 2>&1\n", 40000);
                String strTrim = "";
                String strTrim2 = wadbShellResultShell.getStdout() == null ? "" : wadbShellResultShell.getStdout().trim();
                if (wadbShellResultShell.getStderr() != null) {
                    strTrim = wadbShellResultShell.getStderr().trim();
                }
                if (!strTrim.isEmpty()) {
                    strTrim2 = strTrim2 + "\n" + strTrim;
                }
                if (wadbShellResultShell.getExitCode() == 0 || strTrim2.contains("kumper_hide_") || strTrim2.contains("KUMPER_ARM") || strTrim2.contains("KUMPER_SYNC_DONE") || strTrim2.contains("DEROOT_OK")) {
                    return strTrim2;
                }
            } catch (Exception e) {
            }
        }
        return Shell.run(true, str).text;
    }

    static Status status() {
        return parse(rootScript("sh /data/local/tmp/.sx7k/sxh status 2>&1"));
    }

    static String stealth() {
        return rootScript("sh /data/local/tmp/.sx7k/sxh stealth 2>&1");
    }

    static String summary(Status status, Policy policy) {
        String str;
        if (!status.ok) {
            return "Not available";
        }
        if (!status.hideOn) {
            return "Off";
        }
        if (status.engineActive()) {
            str = "active";
        } else {
            str = status.engineArmed() ? "armed, not active in apps" : "idle";
        }
        return "On, " + status.hidden + " hidden, KumperHide " + str;
    }

    static Status sync(Context context, Policy policy) {
        int iLastIndexOf;
        Status status = new Status();
        if (!Adb.connected() && !Shell.haveRoot()) {
            status.raw = "su: root is not active";
            return status;
        }
        boolean zHideOn = policy.hideOn();
        Map<String, String> mapThirdPartyApps = thirdPartyApps();
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet();
        for (String str : ALWAYS_ALLOWED) {
            linkedHashSet.add(str);
        }
        Iterator<String> it = policy.granted().iterator();
        while (it.hasNext()) {
            linkedHashSet.add(it.next());
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap(mapThirdPartyApps);
        Map<String, String> mapAppsWithUid = appsWithUid("pm list packages -U 2>/dev/null");
        for (String str2 : linkedHashSet) {
            if (!linkedHashMap.containsKey(str2) && mapAppsWithUid.containsKey(str2)) {
                linkedHashMap.put(str2, mapAppsWithUid.get(str2));
            }
        }
        for (String str3 : policy.syncedRows()) {
            if (!linkedHashMap.containsKey(str3) && mapAppsWithUid.containsKey(str3)) {
                linkedHashMap.put(str3, mapAppsWithUid.get(str3));
            }
        }
        policy.setSyncedRows(new LinkedHashSet(linkedHashMap.keySet()));
        StringBuilder sb = new StringBuilder();
        sb.append("M=").append(SU_BIN).append('\n');
        if (zHideOn) {
            sb.append("sh ").append(HIDE_SCRIPT).append(" on >/dev/null 2>&1\n");
            Iterator it2 = linkedHashSet.iterator();
            while (it2.hasNext()) {
                sb.append("$M --denylist rm ").append((String) it2.next()).append(" >/dev/null 2>&1\n");
            }
            sb.append("echo ").append("KUMPER_DENY_BEGIN").append('\n');
            sb.append("timeout 10 $M --denylist ls 2>/dev/null\n");
            sb.append("echo ").append("KUMPER_DENY_END").append('\n');
        } else {
            sb.append("sh ").append(HIDE_SCRIPT).append(" off >/dev/null 2>&1\n");
        }
        sb.append("echo KUMPER_SYNC_DONE\n");
        Set<String> hideList = parseHideList(between(rootScript(sb.toString()), "KUMPER_DENY_BEGIN", "KUMPER_DENY_END"));
        ArrayList<String> arrayList = new ArrayList();
        Iterator<Map.Entry<String, String>> it3 = mapThirdPartyApps.entrySet().iterator();
        while (it3.hasNext()) {
            String key = it3.next().getKey();
            if (zHideOn && !linkedHashSet.contains(key) && !hideList.contains(key)) {
                arrayList.add("$M --denylist add " + key + " >/dev/null 2>&1");
            }
        }
        StringBuilder sb2 = new StringBuilder();
        Iterator it4 = linkedHashMap.entrySet().iterator();
        while (true) {
            if (!it4.hasNext()) {
                break;
            }
            Map.Entry entry = (Map.Entry) it4.next();
            String str4 = (String) entry.getKey();
            String str5 = (String) entry.getValue();
            if (!str5.isEmpty()) {
                sb2.append("INSERT OR REPLACE INTO policies(uid,policy,until,logging,notification) VALUES(").append(str5).append(',').append(linkedHashSet.contains(str4) ? 2 : 1).append(",0,1,0);\n");
            }
        }
        int i = 0;
        while (i < sb2.length()) {
            int iMin = Math.min(sb2.length(), i + 2200);
            if (iMin < sb2.length() && (iLastIndexOf = sb2.lastIndexOf("\n", iMin)) >= i) {
                iMin = iLastIndexOf + 1;
            }
            arrayList.add("$M --sqlite \"" + sb2.substring(i, iMin) + "\" >/dev/null 2>&1");
            i = iMin;
        }
        StringBuilder sb3 = new StringBuilder();
        for (String str6 : arrayList) {
            if (sb3.length() > 0 && sb3.length() + str6.length() + 1 > 2800) {
                rootScript("M=/debug_ramdisk/kumper64\n" + String.valueOf(sb3) + "echo KUMPER_SYNC_DONE\n");
                sb3.setLength(0);
            }
            sb3.append(str6).append('\n');
        }
        if (sb3.length() > 0) {
            rootScript("M=/debug_ramdisk/kumper64\n" + String.valueOf(sb3) + "echo KUMPER_SYNC_DONE\n");
        }
        if (zHideOn) {
            arm();
        }
        return parse(rootScript("sh /data/local/tmp/.sx7k/sxh status 2>&1"));
    }

    static Map<String, String> thirdPartyApps() {
        return appsWithUid("pm list packages -3 -U 2>/dev/null");
    }
}
