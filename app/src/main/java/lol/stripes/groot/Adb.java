package lol.stripes.groot;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import com.trinadhthatakula.wadb.Wadb;
import com.trinadhthatakula.wadb.WadbSession;
import com.trinadhthatakula.wadb.WadbShellResult;
import java.io.Closeable;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/* JADX INFO: loaded from: classes.dex */
final class Adb {
    private static final long CONNECT_RETRY_MS = 500;
    static final String DISPLAY_NAME = "fsh";
    static final String IDENTITY = "groot";
    private static Context app;
    private static volatile boolean connecting;
    private static volatile Integer connectionPort;
    private static volatile boolean connectionWanted;
    private static Closeable connectionWatch;
    private static volatile Integer pairingPort;
    private static Closeable pairingWatch;
    private static volatile WadbSession session;
    private static volatile Watcher watcher;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService NET = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda18
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            return Adb.lambda$static$0(runnable);
        }
    });
    private static final AtomicInteger generation = new AtomicInteger();

    interface Done {
        void done(boolean z, String str);
    }

    interface Watcher {
        void onConnected(boolean z);

        void onConnectionPort(Integer num);

        void onLog(String str);

        void onPairingError(String str);

        void onPairingPort(Integer num);
    }

    private Adb() {
    }

    static void close() {
        generation.incrementAndGet();
        stopPairingWatch();
        stopConnectionWatch();
        WadbSession wadbSession = session;
        session = null;
        closeQuietly(wadbSession);
    }

    private static void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (Exception e) {
            }
        }
    }

    private static void connect(final int i) {
        synchronized (Adb.class) {
            if (!connecting && session == null) {
                connecting = true;
                final int iIncrementAndGet = generation.incrementAndGet();
                NET.execute(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        Adb.lambda$connect$14(i, iIncrementAndGet);
                    }
                });
            }
        }
    }

    static boolean connected() {
        return session != null;
    }

    static boolean ensureConnected(long j) {
        if (connected()) {
            return true;
        }
        if (!hasIdentity()) {
            return false;
        }
        startConnectionWatch();
        long jCurrentTimeMillis = System.currentTimeMillis() + j;
        while (System.currentTimeMillis() < jCurrentTimeMillis) {
            if (connected()) {
                return true;
            }
            try {
                Thread.sleep(100L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return connected();
    }

    static void forgetIdentity() {
        NET.execute(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    Wadb.forgetIdentity(Adb.IDENTITY);
                } catch (IOException ignored) {
                }
            }
        });
    }

    static boolean hasIdentity() {
        try {
            return Wadb.hasIdentity(IDENTITY);
        } catch (Exception e) {
            return false;
        }
    }

    static void init(Context context) {
        if (app == null) {
            app = context.getApplicationContext();
        }
    }

    /* JADX WARN: Code duplicated, block: B:47:0x00bd  */
    /* JADX WARN: Code duplicated, block: B:52:0x00b8 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    static /* synthetic */ void lambda$connect$14(int i, int i2) {
        boolean ok = false;
        try {
            WadbSession wadbSessionConnect = Wadb.connect(i, IDENTITY, 10000);
            WadbShellResult wadbShellResultShell = wadbSessionConnect.shell("id -u", 5000);
            String strTrim = wadbShellResultShell.getStdout().trim();
            if (wadbShellResultShell.getExitCode() == 0 && strTrim.equals("2000") && i2 == generation.get()) {
                session = wadbSessionConnect;
                ok = true;
                log("ADB shell connected (uid " + strTrim + ", port " + i + ")");
                postConnected(true);
            } else {
                closeQuietly(wadbSessionConnect);
                log("ADB shell test failed: " + strTrim);
            }
        } catch (Exception e) {
            log("ADB connect: " + message(e));
        } finally {
            synchronized (Adb.class) {
                connecting = false;
            }
        }
        if (!ok) {
            retryConnect(i, i2);
        }
    }

    static /* synthetic */ void lambda$pair$7(int i, String str, Done done) {
        try {
            post(done, true, "Paired (" + Wadb.pair(i, str, IDENTITY, DISPLAY_NAME, 15000).getDeviceGuid() + ")");
        } catch (Exception e) {
            post(done, false, message(e));
        }
    }

    static /* synthetic */ void lambda$retryConnect$15(int i, int i2) {
        if (connectionWanted && i == generation.get() && session == null) {
            connect(i2);
        }
    }

    static /* synthetic */ void lambda$startConnectionWatch$10() {
        if (connectionWanted && connectionWatch == null) {
            startConnectionWatch();
        }
    }

    static /* synthetic */ void lambda$startConnectionWatch$11() {
        if (connectionWanted) {
            connectionWatch = null;
            MAIN.postDelayed(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.lambda$startConnectionWatch$10();
                }
            }, CONNECT_RETRY_MS);
        }
    }

    static /* synthetic */ Unit lambda$startConnectionWatch$12(IOException iOException) {
        log("Connection discovery: " + message(iOException));
        MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Adb.lambda$startConnectionWatch$11();
            }
        });
        return Unit.INSTANCE;
    }

    static /* synthetic */ void lambda$startConnectionWatch$13() {
        if (connectionWanted && connectionWatch == null) {
            startConnectionWatch();
        }
    }

    static /* synthetic */ Unit lambda$startConnectionWatch$9(Integer num) {
        connectionPort = num;
        Watcher watcher2 = watcher;
        if (watcher2 != null) {
            watcher2.onConnectionPort(num);
        }
        if (num != null) {
            connect(num.intValue());
        }
        return Unit.INSTANCE;
    }

    static /* synthetic */ Unit lambda$startPairingWatch$3(Integer num) {
        pairingPort = num;
        Watcher watcher2 = watcher;
        if (watcher2 != null) {
            watcher2.onPairingPort(num);
        }
        return Unit.INSTANCE;
    }

    static /* synthetic */ Unit lambda$startPairingWatch$5(IOException iOException) {
        pairingPort = null;
        final String strMessage = message(iOException);
        log("Pairing discovery: " + strMessage);
        final Watcher watcher2 = watcher;
        if (watcher2 != null) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    watcher2.onPairingError(strMessage);
                }
            });
        }
        return Unit.INSTANCE;
    }

    static /* synthetic */ Thread lambda$static$0(Runnable runnable) {
        Thread thread = new Thread(runnable, "groot-adb");
        thread.setDaemon(true);
        return thread;
    }

    private static void log(final String str) {
        final Watcher watcher2 = watcher;
        if (watcher2 != null) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    watcher2.onLog(str);
                }
            });
        }
    }

    private static String message(Throwable th) {
        String message = th.getMessage();
        return (message == null || message.isEmpty()) ? th.getClass().getSimpleName() : message;
    }

    static void pair(final int i, final String str, final Done done) {
        NET.execute(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                Adb.lambda$pair$7(i, str, done);
            }
        });
    }

    static Integer pairingPort() {
        return pairingPort;
    }

    private static void post(final Done done, final boolean z, final String str) {
        if (done != null) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    done.done(z, str);
                }
            });
        }
    }

    private static void postConnected(final boolean z) {
        final Watcher watcher2 = watcher;
        if (watcher2 != null) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda17
                @Override // java.lang.Runnable
                public final void run() {
                    watcher2.onConnected(z);
                }
            });
        }
    }

    private static void retryConnect(final int i, final int i2) {
        MAIN.postDelayed(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                Adb.lambda$retryConnect$15(i2, i);
            }
        }, CONNECT_RETRY_MS);
    }

    static void setWatcher(Watcher watcher2) {
        watcher = watcher2;
    }

    static WadbShellResult shell(String str, int i) throws IOException {
        WadbSession wadbSession = session;
        if (wadbSession == null) {
            throw new IOException("ADB shell is not connected");
        }
        try {
            return wadbSession.shell(str, i);
        } catch (IOException e) {
            if (session == wadbSession) {
                session = null;
                closeQuietly(wadbSession);
                postConnected(false);
                Integer num = connectionPort;
                if (num != null && connectionWanted) {
                    retryConnect(num.intValue(), generation.get());
                }
            }
            throw e;
        }
    }

    static void startConnectionWatch() {
        if (app == null || !supported()) {
            return;
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.startConnectionWatch();
                }
            });
            return;
        }
        stopConnectionWatch();
        connectionWanted = true;
        try {
            connectionWatch = Wadb.discoverConnectionPort(app, new Function1() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda13
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj) {
                    return Adb.lambda$startConnectionWatch$9((Integer) obj);
                }
            }, new Function1() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda14
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj) {
                    return Adb.lambda$startConnectionWatch$12((IOException) obj);
                }
            });
        } catch (Exception e) {
            log("Connection discovery could not start: " + message(e));
            connectionWatch = null;
            MAIN.postDelayed(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda15
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.lambda$startConnectionWatch$13();
                }
            }, CONNECT_RETRY_MS);
        }
    }

    static void startPairingWatch() {
        if (app == null || !supported()) {
            return;
        }
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.startPairingWatch();
                }
            });
            return;
        }
        stopPairingWatch();
        try {
            pairingWatch = Wadb.discoverPairingPort(app, new Function1() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda6
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj) {
                    return Adb.lambda$startPairingWatch$3((Integer) obj);
                }
            }, new Function1() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda7
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj) {
                    return Adb.lambda$startPairingWatch$5((IOException) obj);
                }
            });
        } catch (Exception e) {
            final String strMessage = message(e);
            log("Pairing discovery could not start: " + strMessage);
            final Watcher watcher2 = watcher;
            if (watcher2 != null) {
                MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda8
                    @Override // java.lang.Runnable
                    public final void run() {
                        watcher2.onPairingError(strMessage);
                    }
                });
            }
        }
    }

    static void stopConnectionWatch() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.stopConnectionWatch();
                }
            });
            return;
        }
        connectionWanted = false;
        generation.incrementAndGet();
        closeQuietly(connectionWatch);
        connectionWatch = null;
    }

    static void stopPairingWatch() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(new Runnable() { // from class: lol.stripes.groot.Adb$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    Adb.stopPairingWatch();
                }
            });
            return;
        }
        closeQuietly(pairingWatch);
        pairingWatch = null;
        pairingPort = null;
    }

    static boolean supported() {
        return Wadb.isSupported();
    }
}
