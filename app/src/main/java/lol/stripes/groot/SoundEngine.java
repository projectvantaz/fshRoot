package lol.stripes.groot;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Build;
import java.io.IOException;

/** Click one-shot and looping background music with audio focus and lifecycle handling. */
final class SoundEngine {
    private static final long CLICK_INTERVAL_MS = 120L;
    private static final float MUSIC_VOLUME = 0.35f;
    private static final float CLICK_VOLUME = 0.55f;

    private final Context app;
    private final AudioManager manager;
    private final SoundPool pool;
    private final AudioManager.OnAudioFocusChangeListener focusListener;
    private AudioFocusRequest focusRequest;
    private MediaPlayer player;
    private int clickId;
    private boolean clickReady;
    private boolean focusGranted;
    private boolean resumed;
    private boolean enabled = true;
    private long lastClickMs = Long.MIN_VALUE;

    SoundEngine(Context context) {
        this.app = context.getApplicationContext();
        this.manager = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        this.focusListener = change -> {
            switch (change) {
                case AudioManager.AUDIOFOCUS_GAIN:
                    focusGranted = true;
                    if (player != null) {
                        player.setVolume(MUSIC_VOLUME, MUSIC_VOLUME);
                    }
                    if (resumed) {
                        startMusic();
                    }
                    break;
                case AudioManager.AUDIOFOCUS_LOSS:
                    focusGranted = false;
                    pauseMusic();
                    break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                    if (player != null) {
                        player.setVolume(MUSIC_VOLUME * 0.25f, MUSIC_VOLUME * 0.25f);
                    }
                    pauseMusic();
                    break;
                case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                    if (player != null) {
                        player.setVolume(MUSIC_VOLUME * 0.25f, MUSIC_VOLUME * 0.25f);
                    }
                    break;
                default:
                    break;
            }
        };
        AudioAttributes clickAttrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        this.pool = new SoundPool.Builder().setMaxStreams(2).setAudioAttributes(clickAttrs).build();
        this.pool.setOnLoadCompleteListener((p, sampleId, status) -> {
            if (sampleId == clickId) {
                clickReady = status == 0;
            }
        });
        this.clickId = pool.load(app, R.raw.click, 1);
    }

    synchronized void setEnabled(boolean on) {
        enabled = on;
        if (!on) {
            pauseMusic();
        } else if (resumed) {
            startIfFocused();
        }
    }

    synchronized void playClick() {
        if (!enabled || !clickReady) {
            return;
        }
        long now = System.currentTimeMillis();
        if (lastClickMs != Long.MIN_VALUE && now - lastClickMs < CLICK_INTERVAL_MS) {
            return;
        }
        lastClickMs = now;
        pool.play(clickId, CLICK_VOLUME, CLICK_VOLUME, 1, 0, 1f);
    }

    synchronized void onResume() {
        resumed = true;
        startIfFocused();
    }

    synchronized void onPause() {
        resumed = false;
        pauseMusic();
    }

    synchronized void onDestroy() {
        resumed = false;
        releaseFocus();
        pauseMusic();
        try {
            player.release();
        } catch (Exception ignored) {
        }
        player = null;
        try {
            pool.release();
        } catch (Exception ignored) {
        }
        clickReady = false;
    }

    private void startIfFocused() {
        if (enabled && requestFocus()) {
            startMusic();
        }
    }

    private boolean requestFocus() {
        if (focusGranted || manager == null) {
            return focusGranted;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (focusRequest == null) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build();
                focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(attrs)
                        .setOnAudioFocusChangeListener(focusListener)
                        .build();
            }
            focusGranted = manager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        } else {
            focusGranted = manager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
        return focusGranted;
    }

    private void releaseFocus() {
        if (!focusGranted || manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (focusRequest != null) {
                manager.abandonAudioFocusRequest(focusRequest);
            }
        } else {
            manager.abandonAudioFocus(focusListener);
        }
        focusGranted = false;
    }

    private void startMusic() {
        if (!enabled) {
            return;
        }
        if (player != null) {
            if (!player.isPlaying()) {
                try {
                    player.start();
                } catch (Exception ignored) {
                }
            }
            return;
        }
        try (android.content.res.AssetFileDescriptor fd = app.getResources().openRawResourceFd(R.raw.bgmusic)) {
            if (fd == null) {
                return;
            }
            MediaPlayer mp = new MediaPlayer();
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            mp.setLooping(true);
            mp.setVolume(MUSIC_VOLUME, MUSIC_VOLUME);
            mp.prepare();
            mp.start();
            player = mp;
        } catch (IOException | IllegalStateException ignored) {
        }
    }

    private void pauseMusic() {
        if (player != null) {
            try {
                if (player.isPlaying()) {
                    player.pause();
                }
            } catch (Exception ignored) {
            }
        }
    }
}
