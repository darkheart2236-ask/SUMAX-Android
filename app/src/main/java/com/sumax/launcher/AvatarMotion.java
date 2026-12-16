package com.sumax.launcher;

/** Time-based motion, independent of Android rendering and testable on the JVM. */
final class AvatarMotion {
    static final String[] MODES = {"hunter", "shadow", "guardian"};
    static final String[] EMOTIONS = {"calm", "happy", "thinking", "surprised", "sad", "angry", "excited"};

    // Each emotion has its own posture, tempo, and movement amplitude.
    private static final float[] LEAN = {0, -1, 4, -3, -5, 3, 0};
    private static final float[] HEIGHT = {0, -.025f, .015f, -.05f, .055f, -.01f, -.035f};
    private static final float[] BOB = {.009f, .023f, .006f, .025f, .004f, .012f, .04f};
    private static final float[] TEMPO = {1050, 540, 1500, 340, 1800, 250, 300};
    private static final float[] SWAY = {.5f, 2, 1, 2, .7f, 1.5f, 3};
    private static final float[] SCALE = {1, 1.025f, 1, 1.055f, .96f, 1.035f, 1.045f};
    private static final float[] MODE_TEMPO = {1, 1.24f, .86f};
    private static final int[] AURA = {0xffa1b4d5, 0xff70f5ad, 0xff8abdff, 0xffffd06a, 0xff7398dc, 0xffff686f, 0xfff8abff};

    static int clampMode(int mode) { return Math.max(0, Math.min(MODES.length - 1, mode)); }
    static int clampEmotion(int emotion) { return Math.max(0, Math.min(EMOTIONS.length - 1, emotion)); }
    static String asset(int mode, int emotion, boolean speaking) {
        return "characters/" + MODES[clampMode(mode)] + "/" + EMOTIONS[clampEmotion(emotion)]
                + (speaking ? "_speaking" : "") + ".png";
    }
    static String calmAsset(int mode) { return asset(mode, 0, false); }
    static int aura(int emotion) { return AURA[clampEmotion(emotion)]; }

    static final class Frame {
        final float y, angle, scale, energy;
        Frame(float y, float angle, float scale, float energy) {
            this.y = y; this.angle = angle; this.scale = scale; this.energy = energy;
        }
    }
    static Frame frame(int mode, int emotion, long elapsed, float speechEnergy, boolean reduceMotion) {
        int e = clampEmotion(emotion);
        float phase = elapsed / (TEMPO[e] * MODE_TEMPO[clampMode(mode)]);
        float movement = reduceMotion ? .2f : 1f;
        float bounce = (float)Math.sin(phase);
        float beat = speechEnergy * (float)Math.sin(elapsed / 115.0);
        return new Frame(HEIGHT[e] + movement * BOB[e] * bounce,
                LEAN[e] + movement * SWAY[e] * bounce,
                SCALE[e] + movement * (.009f * (float)Math.sin(phase * .7) + .018f * beat),
                Math.max(0f, Math.min(1f, .35f + movement * .15f * bounce + speechEnergy * .4f)));
    }
}
