package com.labirent.ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Harici ses dosyası gerektirmeyen, hafif ve güvenli (headless uyumlu) sentetik ses efektleri.
 */
public final class SoundEffects {

    private static volatile boolean enabled = true;
    private static final ExecutorService AUDIO_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Labirent-Audio");
        t.setDaemon(true);
        return t;
    });

    private SoundEffects() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean enabled) {
        SoundEffects.enabled = enabled;
    }

    public static void playStep() {
        playTone(520, 32, 0.12);
    }

    public static void playWallBump() {
        playTone(155, 65, 0.18);
    }

    public static void playBonus() {
        if (!enabled) return;
        AUDIO_EXEC.submit(() -> {
            beep(660, 60, 0.18);
            beep(880, 90, 0.20);
        });
    }

    public static void playWin() {
        if (!enabled) return;
        AUDIO_EXEC.submit(() -> {
            beep(523, 85, 0.22);
            beep(659, 85, 0.22);
            beep(784, 85, 0.22);
            beep(1046, 180, 0.25);
        });
    }

    public static void playLose() {
        if (!enabled) return;
        AUDIO_EXEC.submit(() -> {
            beep(330, 110, 0.20);
            beep(262, 160, 0.20);
        });
    }

    private static void playTone(int hz, int ms, double volume) {
        if (!enabled) return;
        AUDIO_EXEC.submit(() -> beep(hz, ms, volume));
    }

    private static void beep(int hz, int ms, double volume) {
        try {
            float sampleRate = 16000f;
            int samples = (int) (ms * sampleRate / 1000.0);
            byte[] buf = new byte[samples];
            for (int i = 0; i < samples; i++) {
                double angle = 2.0 * Math.PI * i * hz / sampleRate;
                double envelope = Math.min(1.0, Math.min(i / 40.0, (samples - i) / 40.0));
                buf[i] = (byte) (Math.sin(angle) * 127.0 * volume * envelope);
            }
            AudioFormat af = new AudioFormat(sampleRate, 8, 1, true, false);
            try (SourceDataLine sdl = AudioSystem.getSourceDataLine(af)) {
                sdl.open(af);
                sdl.start();
                sdl.write(buf, 0, buf.length);
                sdl.drain();
            }
        } catch (Exception ignored) {
            // Ses cihazı olmayan ortamlarda sessizce devam et
        }
    }
}
