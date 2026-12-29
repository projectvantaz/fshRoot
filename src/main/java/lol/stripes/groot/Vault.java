package lol.stripes.groot;

import android.content.Context;
import android.os.Looper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
/* JADX INFO: loaded from: classes.dex */
final class Vault {
    private static final int KEY_LEN = 32;
    private static byte[] contentKey;
    private static boolean open;

    private Vault() {
    }

    static synchronized void close() {
        if (contentKey != null) {
            Arrays.fill(contentKey, (byte) 0);
        }
        contentKey = null;
        open = false;
    }

    private static boolean known(String str) {
        for (String str2 : Gen.PROFILES) {
            if (str2.equals(str)) {
                return true;
            }
        }
        return false;
    }

    static synchronized boolean open(Context context) {
        requireWorker();
        if (open) {
            return true;
        }
        try {
            byte[] bArrRun = Pvm.run(Pvm.open(readAsset(context, "vault/pvm.bin"), Gen.WRAP));
            if (bArrRun.length != 32) {
                Arrays.fill(bArrRun, (byte) 0);
                throw new IOException("vault output is not a payload key");
            }
            contentKey = bArrRun;
            open = true;
            return true;
        } catch (Exception e) {
            close();
            return false;
        }
    }

    static byte[] payload(Context context, String str, String str2) throws IOException {
        byte[] bArr;
        requireWorker();
        if (!known(str)) {
            throw new IOException("Unknown payload profile: " + str);
        }
        if (str2 == null || str2.isEmpty() || str2.contains("/") || str2.contains("\\")) {
            throw new IOException("Bad payload file name.");
        }
        synchronized (Vault.class) {
            if (!open || contentKey == null) {
                throw new IOException("fsh is locked.");
            }
            bArr = (byte[]) contentKey.clone();
        }
        String str3 = str + "/" + str2;
        try {
            try {
                byte[] asset = readAsset(context, "vault/" + str + "/" + str2 + ".vlt");
                if (asset.length < 32 || asset[0] != 71 || asset[1] != 82 || asset[2] != 86 || asset[3] != 49) {
                    throw new IOException("A protected payload file is damaged.");
                }
                byte[] bArrCopyOfRange = Arrays.copyOfRange(asset, 4, 16);
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(2, new SecretKeySpec(bArr, "AES"), new GCMParameterSpec(128, bArrCopyOfRange));
                cipher.updateAAD(str3.getBytes(StandardCharsets.UTF_8));
                byte[] bArrDoFinal = cipher.doFinal(asset, 16, asset.length - 16);
                Arrays.fill(bArr, (byte) 0);
                return bArrDoFinal;
            } catch (IOException e) {
                throw e;
            } catch (Exception e2) {
                throw new IOException("A protected payload file is damaged.");
            }
        } catch (Throwable th) {
            Arrays.fill(bArr, (byte) 0);
            throw th;
        }
    }

    static Profile profile(Context context, String str) throws IOException {
        requireWorker();
        if (known(str)) {
            return Profile.parse(str, new String(payload(context, str, "profile.txt"), StandardCharsets.UTF_8));
        }
        throw new IOException("Unknown payload profile: " + str);
    }

    static String[] profileIds() {
        return (String[]) Gen.PROFILES.clone();
    }

    private static byte[] readAsset(Context context, String str) throws IOException {
        InputStream inputStreamOpen = context.getAssets().open(str);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[65536];
            while (true) {
                int i = inputStreamOpen.read(bArr);
                if (i <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            if (inputStreamOpen != null) {
                inputStreamOpen.close();
            }
            return byteArray;
        } catch (Throwable th) {
            if (inputStreamOpen != null) {
                try {
                    inputStreamOpen.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private static void requireWorker() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            throw new IllegalStateException("fsh's vault must run on a background thread.");
        }
    }
}
