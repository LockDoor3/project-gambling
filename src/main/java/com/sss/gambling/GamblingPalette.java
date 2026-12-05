package com.sss.gambling;

import java.util.Locale;

enum GamblingPalette {
    BLUE(0x0B1420, 0x142536, 0x24384B, 0x225C96, 0x63B5FF, 0xE1EDFF, 0x91A9C1, 0x24384B, 0x0B1420, 0x324F66),
    GRAY(0x151719, 0x202326, 0x34383D, 0x555D66, 0xB7C0CC, 0xE8EBEF, 0xA0A7AF, 0x42474D, 0x1A1D20, 0x454B52),
    PURPLE(0x171222, 0x231B33, 0x3B2D50, 0x6946A0, 0xBB98F5, 0xEDE4FA, 0xAE9DBF, 0x4B3A61, 0x1C1529, 0x4D3B68),
    GREEN(0x0E1B17, 0x172B24, 0x254538, 0x347B59, 0x7BD9AA, 0xDCEFE5, 0x91B5A4, 0x315344, 0x12231C, 0x305A46),
    WHITE(0xDFE5ED, 0xFFFFFF, 0xE1E8F0, 0x2563B5, 0x2563B5, 0x172334, 0x64748B, 0xCBD5E1, 0xFFFFFF, 0xD1DCE9);

    final int background, panel, card, active, accent, text, secondary, border, input, hover;

    GamblingPalette(int background, int panel, int card, int active, int accent, int text,
                    int secondary, int border, int input, int hover) {
        this.background = opaque(background);
        this.panel = opaque(panel);
        this.card = opaque(card);
        this.active = opaque(active);
        this.accent = opaque(accent);
        this.text = opaque(text);
        this.secondary = opaque(secondary);
        this.border = opaque(border);
        this.input = opaque(input);
        this.hover = opaque(hover);
    }

    String key() { return name().toLowerCase(Locale.ROOT); }

    boolean flat() { return this == WHITE; }
    int sidebar() { return this == BLUE ? panel : flat() ? 0xFFF4F6F9 : mix(panel, background, .23f); }
    int inset() { return flat() ? 0xFFF0F4F8 : background; }
    int inputBorder() { return flat() ? 0xFFB8C5D5 : border; }
    int primary() { return this == BLUE ? 0xFF2478E5 : active; }
    int primaryText() { return this == BLUE ? text : flat() ? 0xFFFFFFFF : 0xFFF9FAFC; }
    int primaryHover() { return flat() ? 0xFF1D529A : buttonHover(); }
    int raised() { return this == BLUE ? 0xFF263D50 : card; }
    int disabled() { return this == BLUE ? card : flat() ? inset() : mix(card, panel, .55f); }
    int buttonHover() { return this == BLUE ? accent : hover; }
    int motionFill() { return this == WHITE ? accent : primary(); }
    int secondaryText() { return this == WHITE ? mix(secondary, text, .18f) : secondary; }
    int accentText() { return accent; }
    int balanceSurface() { return this == WHITE ? panel : background; }
    int balanceLabel() { return mix(accent, text, .42f); }
    int balanceGlowOpacity(boolean low) { return flat() ? (low ? 29 : 53) : (low ? 60 : 90); }
    int raisedDepth() { return this == BLUE ? 0xFF162633 : mix(card, shadow(), .30f); }
    int selectedDepth() { return this == BLUE ? 0xFF123C69 : mix(active, shadow(), .28f); }
    int raisedText() { return this == BLUE ? 0xFFBBCDDD : mix(text, secondary, .22f); }
    int icon() { return this == BLUE ? 0xFF7896B1 : secondary; }
    int iconActive() { return this == BLUE ? 0xFFB6E7FF : this == WHITE ? accentText() : mix(accent, text, .25f); }
    int board() { return this == BLUE ? 0xFF0D1723 : flat() ? inset() : mix(background, panel, .18f); }
    int tileDepth() { return this == BLUE ? 0xFF1A2B3A : raisedDepth(); }
    int tooltip() { return this == BLUE ? background : panel; }
    int tooltipBorder() { return this == BLUE ? 0xFF45627D : mix(border, accent, .25f); }
    int dialogBorder() { return this == BLUE ? 0xFF38526A : tooltipBorder(); }
    int dialEdge() { return this == BLUE ? 0xFF1A2A3C : flat() ? inputBorder() : mix(background, border, .55f); }
    int dialTick(boolean major) {
        if (this == BLUE) return major ? 0xFF45627D : 0xFF273B4E;
        if (flat()) return major ? secondary : mix(inputBorder(), secondary, .55f);
        return mix(border, secondary, major ? .72f : .28f);
    }
    int pointer() { return this == BLUE ? 0xFF9AD7FF : accent; }
    int shadow() { return this == BLUE ? 0xFF000000 : mix(background, text, this == WHITE ? .58f : .03f); }
    int shadowOpacity() { return flat() ? 38 : 95; }
    int navGlow() { return this == BLUE ? 0x384DAFFF : (accent & 0xFFFFFF) | 0x38000000; }
    int chartGrid() { return flat() ? inputBorder() : mix(background, border, .55f); }

    int win() { return flat() ? 0xFF198754 : 0xFF70DCA0; }
    int winText() { return flat() ? mix(win(), text, .25f) : win(); }
    int loss() { return flat() ? 0xFFB32646 : 0xFFDB8993; }
    int warning() { return flat() ? 0xFFA16207 : loss(); }
    int winGlow() { return this == WHITE ? 0xFF338665 : 0xFF70DCA0; }
    int lossGlow() { return this == WHITE ? 0xFFBD4960 : 0xFFFF697D; }
    int winBar() { return flat() ? win() : 0xFF409D72; }
    int lossBar() { return flat() ? loss() : 0xFFAE5464; }
    int winSurface() { return flat() ? 0xFFD6EEE2 : 0xFF20553F; }
    int lossSurface() { return flat() ? 0xFFF5DCE1 : 0xFF70313D; }
    int winChipText() { return flat() ? winText() : 0xFFB5F5D0; }
    int lossChipText() { return this == WHITE ? loss() : 0xFFFFC0C8; }
    int safeTile() { return this == WHITE ? winSurface() : 0xFF173B32; }
    int mineTile() { return flat() ? lossSurface() : 0xFF48252E; }
    int explodedTile() { return flat() ? loss() : 0xFF69333E; }
    int safeGlow() { return this == WHITE ? winGlow() : 0xFF71E6AF; }

    int risk(int grade) { return (this == WHITE ? LIGHT_RISK : DARK_RISK)[grade]; }
    int spectrum(int index) { return (this == WHITE ? LIGHT_SPECTRUM : DARK_SPECTRUM)[index]; }

    private static final int[] DARK_RISK = {0xFFFF697D, 0xFFFFA45F, 0xFFFFDB69, 0xFF80D7AA, 0xFF5FE2CC};
    private static final int[] LIGHT_RISK = {0xFFB32646, 0xFFA16207, 0xFF795B08, 0xFF236748, 0xFF176D5E};
    private static final int[] DARK_SPECTRUM = {0xFFFF5547, 0xFFFF992F, 0xFFFFE24C, 0xFFAEF354};
    private static final int[] LIGHT_SPECTRUM = {0xFFD44548, 0xFFBF641F, 0xFFAA7D15, 0xFF588E36};

    private static int opaque(int color) { return 0xFF000000 | color; }

    static int mix(int from, int to, float t) {
        int color = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            color |= Math.round(a + (b - a) * t) << shift;
        }
        return color;
    }
}
