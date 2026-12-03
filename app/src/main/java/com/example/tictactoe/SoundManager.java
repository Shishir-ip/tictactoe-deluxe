package com.example.tictactoe;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

/**
 * Tiny synthesized sound engine: generates short PCM tones on the fly and
 * plays them through AudioTrack, so the game has proper feedback without
 * shipping any audio asset files.
 */
final class SoundManager {

    private static final int SR = 44100;
    private static final int CH = AudioFormat.CHANNEL_OUT_MONO;
    private static final int ENC = AudioFormat.ENCODING_PCM_16BIT;

    private SoundManager() {}

    /** Short "tap" blip for every mark placed. */
    static void click() {
        play(seq(880, 90, 0.50f));
    }

    /** Upward jingle when the player wins. */
    static void win() {
        short[] melody = concat(
                seq(523, 150, 0.55f),
                seq(659, 150, 0.55f),
                seq(784, 150, 0.55f),
                seq(1046, 480, 0.70f));
        play(melody);
    }

    /** Downward, "sad" tone when the computer wins. */
    static void lose() {
        short[] melody = concat(
                seq(440, 200, 0.50f),
                seq(392, 200, 0.50f),
                seq(330, 560, 0.50f));
        play(melody);
    }

    /** Gentle neutral blip for a draw. */
    static void tie() {
        play(concat(seq(523, 180, 0.50f), seq(392, 320, 0.50f)));
    }

    // ---------------------------------------------------------------- synth

    /** Generate a sine tone with a soft attack/decay envelope. */
    private static short[] seq(float freq, int ms, float vol) {
        int n = (int) (SR * ms / 1000f);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / SR;
            // envelope: quick attack, exponential-ish decay
            float env = 1f - (float) i / n;
            env = env * env * (3f - 2f * env); // smoothstep-ish decay
            float s = (float) Math.sin(2 * Math.PI * freq * t) * env * vol;
            out[i] = (short) (s * Short.MAX_VALUE);
        }
        return out;
    }

    private static short[] concat(short[]... parts) {
        int total = 0;
        for (short[] p : parts) total += p.length;
        short[] out = new short[total];
        int at = 0;
        for (short[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    /** Play a static buffer on a background thread (never blocks the UI). */
    private static void play(final short[] samples) {
        new Thread(() -> {
            try {
                int bytes = samples.length * 2;
                int minBuf = AudioTrack.getMinBufferSize(SR, CH, ENC);
                int buf = Math.max(bytes, minBuf);
                AudioTrack track = new AudioTrack(
                        AudioManager.STREAM_MUSIC, SR, CH, ENC, buf,
                        AudioTrack.MODE_STATIC);
                track.write(samples, 0, samples.length);
                track.play();
                // keep the track alive until it finishes playing
                long durMs = (long) (samples.length / (float) SR * 1000f);
                Thread.sleep(durMs + 60);
                track.stop();
                track.release();
            } catch (Exception ignored) {
                // audio failures must never crash the game
            }
        }, "snd").start();
    }
}
