package com.shangrilafrontier.client;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

public final class SLFMusicEngine {
    private static volatile int targetTheme = 0;
    private static volatile boolean running = false;
    private static Thread synthThread;

    // 6 Anime-inspired Shangri-La Frontier themes (MIDI note sequences)
    private static final int[][] THEMES = {
        {64, 67, 71, 74, 71, 67, 69, 72, 76, 72, 69, 64, 62, 67, 71, 74}, // 0: Firstia Morning
        {57, 60, 64, 69, 67, 64, 60, 57, 59, 62, 67, 71, 69, 64, 62, 60}, // 1: Rampant Wilds
        {67, 71, 74, 79, 76, 74, 71, 72, 74, 76, 79, 81, 79, 76, 74, 71}, // 2: Rabituza Sanctuary
        {50, 50, 57, 58, 57, 53, 50, 53, 55, 62, 60, 58, 57, 55, 53, 52}, // 3: Lycagon Nightslayer
        {52, 59, 64, 67, 64, 59, 55, 57, 59, 64, 67, 71, 69, 67, 64, 59}, // 4: Wezaemon Clear Sky
        {45, 52, 55, 57, 60, 57, 55, 52, 43, 50, 55, 59, 57, 55, 50, 48}  // 5: Ctarnidd Abyss
    };
    private static final int[] BPM = {112, 134, 140, 152, 148, 96};

    public static void setTheme(int themeId) {
        targetTheme = Math.max(0, Math.min(THEMES.length - 1, themeId));
        if (SLFClientState.musicEnabled && !running) {
            start();
        }
    }

    public static void toggle() {
        SLFClientState.musicEnabled = !SLFClientState.musicEnabled;
        if (SLFClientState.musicEnabled) start();
    }

    private static synchronized void start() {
        if (running) return;
        running = true;
        synthThread = new Thread(SLFMusicEngine::loop, "SLF-MusicSynth");
        synthThread.setDaemon(true);
        synthThread.start();
    }

    private static void loop() {
        final float sr = 22050f;
        try {
            AudioFormat fmt = new AudioFormat(sr, 16, 1, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
                line.open(fmt, 4096);
                line.start();
                double phase = 0.0, bassPhase = 0.0;
                int step = 0;
                byte[] buf = new byte[1024];
                int sampleCounter = 0;
                while (running) {
                    if (!SLFClientState.musicEnabled) {
                        Thread.sleep(200);
                        continue;
                    }
                    int th = targetTheme;
                    int samplesPerNote = (int) (sr * 60.0 / BPM[th] * 0.5);
                    int midi = THEMES[th][step % THEMES[th].length];
                    double freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
                    double bassFreq = freq * 0.25;
                    for (int i = 0; i < buf.length; i += 2) {
                        double env = Math.max(0.0, 1.0 - (double) sampleCounter / samplesPerNote);
                        env = env * env;
                        double lead = Math.sin(phase) * 0.65 + Math.sin(phase * 2.0) * 0.22 + Math.sin(phase * 3.0) * 0.08;
                        double bass = Math.sin(bassPhase) * 0.35;
                        short s = (short) ((lead * env + bass * (0.4 + 0.6 * env)) * 2200.0);
                        buf[i] = (byte) (s & 0xFF);
                        buf[i + 1] = (byte) ((s >>> 8) & 0xFF);
                        phase += 2.0 * Math.PI * freq / sr;
                        bassPhase += 2.0 * Math.PI * bassFreq / sr;
                        sampleCounter++;
                        if (sampleCounter >= samplesPerNote) {
                            sampleCounter = 0;
                            step++;
                            midi = THEMES[th][step % THEMES[th].length];
                            freq = 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
                            bassFreq = freq * 0.25;
                        }
                    }
                    line.write(buf, 0, buf.length);
                }
            }
        } catch (Throwable ignored) {
            // Safe fallback on headless systems without audio devices
            running = false;
        }
    }

    public static void stop() {
        running = false;
    }

    private SLFMusicEngine() {}
}
