package lol.stripes.groot;

import com.trinadhthatakula.wadb.WadbShellResult;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/* JADX INFO: loaded from: classes.dex */
final class Shell {

    static final class Out {
        final int code;
        final String text;

        Out(String str, int i) {
            this.text = str;
            this.code = i;
        }

        boolean ok() {
            return this.code == 0;
        }
    }

    private Shell() {
    }

    static boolean haveRoot() {
        Out outRun = run(true, "id -u");
        if (outRun.ok() && outRun.text.trim().startsWith("0")) {
            return true;
        }
        if (Adb.connected()) {
            try {
                WadbShellResult wadbShellResultShell = Adb.shell("su -c 'id -u' 2>/dev/null", 8000);
                return wadbShellResultShell.getExitCode() == 0 && wadbShellResultShell.getStdout() != null && wadbShellResultShell.getStdout().trim().startsWith("0");
            } catch (Exception e) {
            }
        }
        return false;
    }

    private static String quote(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    static Out run(boolean z, String str) {
        if (!z) {
            return runCommand(new String[]{"sh", "-c", str}, false);
        }
        Out outRunCommand = runCommand(new String[]{"su", "-c", str}, true);
        if (outRunCommand.code == -1 && outRunCommand.text.startsWith("su:")) {
            Out outRunCommand2 = runCommand(new String[]{"/system/bin/su", "-c", str}, true);
            if (outRunCommand2.code != -1 || !outRunCommand2.text.startsWith("su:")) {
                return outRunCommand2;
            }
            Out outRunViaAdb = runViaAdb(str);
            if (outRunViaAdb != null) {
                return outRunViaAdb;
            }
        }
        return outRunCommand;
    }

    private static Out runCommand(String[] strArr, boolean z) {
        String str;
        Process process = null;
        try {
            ProcessBuilder processBuilder = new ProcessBuilder(strArr);
            processBuilder.redirectErrorStream(true);
            Process processStart = processBuilder.start();
            StringBuilder sb = new StringBuilder();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(processStart.getInputStream(), StandardCharsets.UTF_8));
            while (true) {
                try {
                    String line = bufferedReader.readLine();
                    if (line == null) {
                        break;
                    }
                    sb.append(line).append('\n');
                    if (sb.length() > 400000) {
                        sb.append("(cut off)\n");
                        break;
                    }
                } catch (Throwable th) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
            bufferedReader.close();
            if (processStart.waitFor(25L, TimeUnit.SECONDS)) {
                return new Out(sb.toString(), processStart.exitValue());
            }
            processStart.destroy();
            return new Out(String.valueOf(sb) + "(it took too long, stopped)\n", -1);
        } catch (IOException e) {
            if (z) {
                str = "su: no root on this headset\n";
            } else {
                str = "sh: could not start: " + e.getMessage() + "\n";
            }
            return new Out(str, -1);
        } catch (InterruptedException e2) {
            Thread.currentThread().interrupt();
            if (0 != 0) {
                process.destroy();
            }
            return new Out("(stopped)\n", -1);
        }
    }

    private static Out runViaAdb(String str) {
        if (!Adb.connected()) {
            return null;
        }
        try {
            WadbShellResult wadbShellResultShell = Adb.shell("su -c " + quote(str) + " 2>&1", 30000);
            String stderr = "";
            String stdout = wadbShellResultShell.getStdout() == null ? "" : wadbShellResultShell.getStdout();
            if (wadbShellResultShell.getStderr() != null) {
                stderr = wadbShellResultShell.getStderr();
            }
            if (!stderr.isEmpty()) {
                stdout = stdout + stderr;
            }
            return new Out(stdout, wadbShellResultShell.getExitCode());
        } catch (Exception e) {
            return null;
        }
    }
}
