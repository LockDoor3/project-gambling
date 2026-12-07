package com.sss.gambling;

final class SpinAnimation {
    static int duration(int normal, boolean fast) {
        return fast ? (int) Math.round(normal / 1.5) : normal;
    }

    static double progress(double elapsedFraction) {
        double remaining = 1 - Math.max(0, Math.min(1, elapsedFraction));
        // A quadratic tail keeps the final approach visible, with zero velocity at the stop.
        return 1 - remaining * remaining * (0.28 + 0.72 * remaining);
    }

    private SpinAnimation() {}
}
