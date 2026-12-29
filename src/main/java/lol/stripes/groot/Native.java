package lol.stripes.groot;

/* JADX INFO: loaded from: classes.dex */
final class Native {
    static {
        System.loadLibrary("groot_core");
        System.loadLibrary("groot_jni");
    }

    private Native() {
    }

    static native boolean pairingCodeOk(String str);

    static native String shellRun(boolean z, String str, boolean z2);
}
