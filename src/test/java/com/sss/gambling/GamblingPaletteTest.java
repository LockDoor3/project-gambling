package com.sss.gambling;

final class GamblingPaletteTest {
    static void verify() {
        for (GamblingPalette theme : GamblingPalette.values()) {
            for (int surface : new int[]{theme.background, theme.sidebar(), theme.panel, theme.raised(),
                    theme.disabled(), theme.input, theme.tooltip()}) {
                readable(theme, theme.text, surface, "main text");
                readable(theme, theme.secondaryText(), surface, "secondary text");
            }
            readable(theme, theme.accent, theme.balanceSurface(), "EMC balance");
            int glow = GamblingPalette.mix(theme.background, theme.accent, theme.balanceGlowOpacity(false) / 255f);
            readable(theme, theme.balanceLabel(), glow, "EMC label over glow");
            readable(theme, theme.winChipText(), theme.winSurface(), "win badge");
            readable(theme, theme.lossChipText(), theme.lossSurface(), "loss badge");
            readable(theme, theme.winText(), theme.background, "win result");
            readable(theme, theme.loss(), theme.background, "loss result");
            // Blue keeps its original primary button ink and surface.
            if (theme != GamblingPalette.BLUE) readable(theme, theme.primaryText(), theme.primary(), "primary button");
            if (theme.flat()) {
                readable(theme, theme.primaryText(), theme.primaryHover(), "hovered primary button");
                readable(theme, theme.winText(), theme.inset(), "win on game field");
                readable(theme, theme.warning(), theme.panel, "warning");
            }
        }
        System.out.println("Verified readability of five GUI palettes");
    }

    private static void readable(GamblingPalette theme, int ink, int surface, String label) {
        double a = luminance(ink), b = luminance(surface);
        double ratio = (Math.max(a, b) + .05) / (Math.min(a, b) + .05);
        if (ratio < 4.5) throw new AssertionError(theme + " " + label + ": " + ratio);
    }

    private static double luminance(int color) {
        return .2126 * channel(color >>> 16) + .7152 * channel(color >>> 8) + .0722 * channel(color);
    }

    private static double channel(int value) {
        double srgb = (value & 255) / 255.0;
        return srgb <= .04045 ? srgb / 12.92 : Math.pow((srgb + .055) / 1.055, 2.4);
    }

    private GamblingPaletteTest() {}
}
