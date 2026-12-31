package com.android.server.frontlight;

final class FrontlightLevels {
    static final int MAX_LEVEL = 32;

    private static final double HLG_A = 0.17883277;
    private static final double HLG_B = 0.28466892;
    private static final double HLG_C = 0.55991073;

    private FrontlightLevels() {
    }

    static float toBrightness(int level) {
        if (level <= 0) {
            return 0f;
        }
        if (level >= MAX_LEVEL) {
            return 1f;
        }
        return (float) hlgInverse((level + 0.5) / MAX_LEVEL);
    }

    static int toLevel(float brightness) {
        if (brightness <= 0f) {
            return 0;
        }
        if (brightness >= 1f) {
            return MAX_LEVEL;
        }
        return Math.min(MAX_LEVEL, (int) Math.floor(MAX_LEVEL * hlg(brightness)));
    }

    private static double hlg(double e) {
        return e <= 1.0 / 12 ? Math.sqrt(3 * e) : HLG_A * Math.log(12 * e - HLG_B) + HLG_C;
    }

    private static double hlgInverse(double v) {
        return v <= 0.5 ? v * v / 3 : (Math.exp((v - HLG_C) / HLG_A) + HLG_B) / 12;
    }
}
