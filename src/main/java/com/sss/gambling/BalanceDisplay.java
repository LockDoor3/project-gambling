package com.sss.gambling;

import java.math.BigInteger;
import java.util.function.ToIntFunction;

final class BalanceDisplay {
    static final int PAD = 7;
    static final int HEIGHT = 18;
    static final int LABEL_GAP = 8;
    private static final long DURATION = 200;

    record Frame(String number, float left, int right) {
        boolean contains(int mx, int my, int top) {
            return mx >= left && mx < right && my >= top && my < top + HEIGHT;
        }
    }

    private String exact = "…", compact = "…", display = "…";
    private BigInteger previousTarget;
    private boolean previousComma;
    private int exactWidth, compactWidth;
    private float from, to;
    private long started;
    private boolean initialized;

    Frame frame(BigInteger value, BigInteger counting, boolean comma, ToIntFunction<String> measure, int right, int budget, long now) {
        if (value != null && (!value.equals(previousTarget) || comma != previousComma)) {
            previousTarget = value;
            previousComma = comma;
            exact = EmcFormatter.exact(value);
            compact = scientific(value, comma);
            exactWidth = measure.applyAsInt(exact);
            compactWidth = measure.applyAsInt(compact);
        }
        int limit = Math.max(0, budget - PAD * 2);
        String target = value == null ? fit("…", "", limit, measure)
                : exactWidth <= limit ? exact : compactWidth <= limit ? compact : fit("…", "", limit, measure);
        int preferred = Math.min(budget, measure.applyAsInt(target) + PAD * 2);
        if (!initialized) {
            from = to = preferred;
            initialized = true;
        } else if (preferred != to) {
            from = widthAt(now);
            to = preferred;
            started = now;
        }
        float width = Math.min(budget, widthAt(now));
        float interior = width - PAD * 2;
        String next = counting != null && !counting.equals(value) && counting.bitLength() <= 256
                ? EmcFormatter.exact(counting) : target;
        if (measure.applyAsInt(next) <= interior) display = next;
        else if (measure.applyAsInt(target) <= interior) display = target;
        else if (measure.applyAsInt(display) > interior) display = fit(compact, "", (int) interior, measure);
        return new Frame(display, right - width, right);
    }

    String exact() { return exact; }

    private float widthAt(long now) {
        return (float) (from + (to - from) * GamblingLayout.ease((now - started) / (double) DURATION));
    }

    private static String fit(String exact, String compact, int width, ToIntFunction<String> measure) {
        if (measure.applyAsInt(exact) <= width) return exact;
        if (!compact.isEmpty() && measure.applyAsInt(compact) <= width) return compact;
        if (width >= measure.applyAsInt("…")) return "…";
        return "";
    }

    static String scientific(BigInteger value, boolean comma) {
        String digits = value.abs().toString();
        int tail = Math.min(3, digits.length());
        String fraction = digits.substring(1, tail);
        while (fraction.endsWith("0")) fraction = fraction.substring(0, fraction.length() - 1);
        String mantissa = digits.substring(0, 1) + (fraction.isEmpty() ? "" : (comma ? "," : ".") + fraction);
        return (value.signum() < 0 ? "-" : "") + mantissa + "e" + (digits.length() - 1);
    }
}
