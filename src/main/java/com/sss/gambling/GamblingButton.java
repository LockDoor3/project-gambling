package com.sss.gambling;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

class GamblingButton extends Button {
    private static final String[][] ICONS = {
            {"...##...", "..#..#..", ".#....#.", "#......#", ".#....#.", ".#.##.#.", ".#.##.#.", ".######."},
            {"....####", "......##", ".....#.#", "..#.#...", ".#.#....", "#.......", "#.......", "########"},
            {".######.", "#..##..#", "#..##..#", "###..###", "###..###", "#..##..#", "#..##..#", ".######."},
            {"...##...", "..####..", ".##..##.", "##.##.##", "...##...", "...##...", "...##...", "..####.."},
            {"#..#..#.", "........", ".#..#..#", "........", "#..#..#.", "........", ".#..#..#", "........"},
            {".######.", "#......#", "#......#", "########", "#..##..#", "#......#", "#......#", ".######."},
            {".######.", "#..#...#", "#..#...#", "#..###.#", "#......#", "#......#", "#......#", ".######."},
            {"........", ".######.", "##.#..##", ".#.#..#.", ".#.#..#.", "##.#..##", ".######.", "........"},
            {"...##...", ".######.", ".##..##.", "##....##", "##....##", ".##..##.", ".######.", "...##..."},
            {"########", "#......#", "#.#.##.#", "#.#....#", "#.###..#", "#......#", "########", "..#..#.."},
            {"......##", "......##", "...##.##", "...##.##", "##.##.##", "##.##.##", "##.##.##", "########"},
            {"..####..", ".#....#.", "##.##.##", "#.#..#.#", "#.#..#.#", "##.##.##", ".#....#.", "..####.."}
    };
    private final boolean primary;
    private int icon = -1;
    private int tileColor;
    private boolean mineTile;
    private boolean raised;
    private boolean fitLabel;
    private boolean wrapLabel;
    private boolean lightning, homeCard;
    private GamblingButton infoOwner;
    private Component continuation;
    private long lastCardHover;
    private GamblingPalette preview;
    private float navigation;
    private float selection;
    private float press;
    private long pressedAt;
    private long last = Util.getMillis();
    private long pulseAt;
    private int pulseDuration;
    private float hover;

    GamblingButton(int x, int y, int w, int h, Component label, boolean primary, OnPress action) {
        super(x, y, w, h, label, action, DEFAULT_NARRATION);
        this.primary = primary;
    }

    void setIcon(int icon) {
        this.icon = icon;
    }

    void raised() { raised = true; }

    void fitLabel() { fitLabel = true; }

    void wrapLabel() { wrapLabel = true; }

    void lightning() { lightning = true; }

    void info(GamblingButton owner) { infoOwner = owner; }

    void card(int icon, Component continuation) {
        setIcon(icon);
        homeCard = true;
        this.continuation = continuation;
    }

    void setTileColor(int color) { tileColor = color; mineTile = true; }

    void navigation(float strength) { navigation = strength; }

    void selected(boolean value) { selection = value ? 1 : 0; }
    void themePreview(GamblingPalette theme) {
        preview = theme;
        raised();
        fitLabel();
    }

    void depress(long now) { pressedAt = now; }

    @Override public void onPress() {
        depress(Util.getMillis());
        super.onPress();
    }

    void pulse(long now, int duration) { pulseAt = now; pulseDuration = duration; }

    void copyPulse(GamblingButton previous) {
        if (previous != null) pulse(previous.pulseAt, previous.pulseDuration);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        var theme = GamblingTheme.palette();
        long now = Util.getMillis();
        boolean animated = true;
        float dt = animated ? (float) -Math.expm1(-(now - last) / 46.0) : 1;
        boolean pointed = infoOwner == null ? isHoveredOrFocused() : isFocused() || infoHit(mx, my);
        hover += ((active && pointed ? 1 : 0) - hover) * dt;
        float selected = preview == null ? selection : preview == theme ? 1 : 0;
        if (raised) navigation += ((active || wrapLabel ? selected : 0) - navigation) * dt;
        press += ((animated && pressedAt != 0 && now - pressedAt < 70 ? 1 : 0) - press) * dt;
        last = now;
        if (infoOwner != null) {
            var font = Minecraft.getInstance().font;
            int accent = GamblingCards.gameColor(infoOwner.icon);
            int color = GamblingTheme.mix(GamblingCards.textAccent(accent), theme.text, .24f + hover * .50f);
            float cx = getX() + width / 2f, cy = getY() + height / 2f;
            g.pose().pushPose();
            try {
                infoOwner.applyCardScale(g);
                if (hover > .02f) GamblingShapes.rect(g, cx - 6, cy - 6, 12, 12, 6,
                        GamblingMesh.alpha(accent, (int) (38 * hover)));
                GamblingMesh.draw(g, mesh -> mesh.arc(cx, cy, 4.65, 5.45, 0, 1, 0, 24, phase -> color));
                GamblingTheme.drawCentered(g, font, "i", Math.round(cx), Math.round(cy - 4), color);
            } finally {
                g.pose().popPose();
            }
            return;
        }
        if (homeCard) {
            renderCard(g, now);
            return;
        }
        if (lightning) {
            renderLightning(g, theme);
            return;
        }
        float glow = animated && pulseAt != 0 && now - pulseAt < pulseDuration
                ? (float) Math.sin(Math.PI * (now - pulseAt) / (double) pulseDuration) : 0;
        int depth = Math.min(mineTile ? 4 : 3, Math.max(1, height / 4));
        int textColor = !active ? theme.secondaryText() : theme.text;
        if (mineTile) {
            boolean safe = tileColor == theme.safeTile();
            int key = safe ? theme.safeGlow() : theme.lossGlow();
            int tileFace = theme.flat() && tileColor == theme.card ? 0xFFC9C4BF : tileColor;
            int surface = GamblingTheme.mix(GamblingTheme.mix(tileFace, theme.hover, hover), key, glow * .30f);
            if (glow > 0) GamblingShapes.softGlow(g, getX(), getY(), width, height, width * .12f,
                    key, 2, 2, glow * .7f);
            GamblingShapes.raised(g, getX(), getY(), width, height, width * .12f, depth, press * (depth - 1),
                    safe || !active ? GamblingTheme.mix(theme.tileDepth(), tileColor, .45f) : theme.tileDepth(),
                    surface, GamblingTheme.mix(surface, theme.text, .055f));
            textColor = safe ? theme.winText() : tileColor == theme.explodedTile() ? theme.primaryText()
                    : tileColor == theme.mineTile() ? theme.loss() : textColor;
        } else {
            float highlight = active ? primary ? 1 : navigation : 0;
            int surface = GamblingTheme.mix(active ? theme.raised() : theme.disabled(), theme.active, highlight);
            surface = GamblingTheme.mix(surface, theme.flat() && highlight >= .55f
                    ? theme.primaryHover() : theme.buttonHover(), hover * .15f);
            int shadow = GamblingTheme.mix(icon >= 0 ? theme.navDepth() : theme.raisedDepth(), theme.selectedDepth(), highlight);
            GamblingShapes.raised(g, getX(), getY(), width, height, 5, depth, press * (depth - .5f), shadow,
                    surface, GamblingTheme.mix(surface, theme.accent, .06f + highlight * .06f));
            if (highlight >= .55f) textColor = theme.primaryText();
        }
        var font = Minecraft.getInstance().font;
        int textY = getY() + (height - depth - 8) / 2 + Math.round(press * Math.max(0, depth - 1));
        if (mineTile) {
            String glyph = getMessage().getString();
            if (glyph.isEmpty()) return;
            int face = height - depth, glyphHeight = font.lineHeight - 1, measured = font.width(glyph);
            float scale = GamblingVisualLayout.mineGlyphScale(width, face, measured, glyphHeight, glow);
            if (theme.flat()) scale = Math.min(scale * 1.18f, (face - 3f) / glyphHeight);
            int ink = glow > 0 && !theme.flat() ? theme.text : textColor;
            g.pose().pushPose();
            try {
                g.pose().translate(getX() + (width - measured * scale) / 2,
                        getY() + (face - glyphHeight * scale) / 2 + press * depth, 0);
                g.pose().scale(scale, scale, 1);
                GamblingTheme.drawText(g, font, glyph, 0, 0, ink);
            } finally { g.pose().popPose(); }
            return;
        }
        if (preview != null) {
            drawPreview(g, theme, selected != 0);
            textY += 5;
        }
        boolean fit = raised || mineTile || fitLabel;
        String label = icon < 0 && fit ? getMessage().getString()
                : font.plainSubstrByWidth(getMessage().getString(), width - (icon < 0 ? 8 : 23));
        if (icon < 0) {
            if (wrapLabel && font.width(label) > width - 4) {
                int gap = -1, widest = Integer.MAX_VALUE;
                for (int split = label.indexOf(' '); split >= 0; split = label.indexOf(' ', split + 1)) {
                    int span = Math.max(font.width(label.substring(0, split)), font.width(label.substring(split + 1)));
                    if (span < widest) {
                        gap = split;
                        widest = span;
                    }
                }
                if (gap > 0) {
                    String first = label.substring(0, gap), second = label.substring(gap + 1);
                    float rows = (height - depth - 1f) / (2 * font.lineHeight);
                    float fitted = Math.min(rows, Math.min(1, (width - 4f) / widest));
                    g.pose().pushPose();
                    try {
                        g.pose().translate(getX() + width / 2f, textY + 4, 0);
                        g.pose().scale(fitted, fitted, 1);
                        GamblingTheme.drawCentered(g, font, first, 0, -9, textColor);
                        GamblingTheme.drawCentered(g, font, second, 0, 0, textColor);
                    } finally {
                        g.pose().popPose();
                    }
                    return;
                }
            }
            if (glow > 0) {
                g.pose().pushPose();
                g.pose().translate(getX() + width / 2f, textY + 4, 0);
                float zoom = 1 + glow * 0.38f;
                g.pose().scale(zoom, zoom, 1);
                GamblingTheme.drawCentered(g, font, label, 0, -4, theme == GamblingPalette.WHITE ? textColor : theme.text);
                g.pose().popPose();
                return;
            }
            if (fit && font.width(label) > width - 2) {
                float fitted = (width - 2) / (float) font.width(label);
                g.pose().pushPose();
                g.pose().translate(getX() + width / 2f, textY + 4, 0);
                g.pose().scale(fitted, fitted, 1);
                GamblingTheme.drawCentered(g, font, label, 0, -4, textColor);
                g.pose().popPose();
            } else GamblingTheme.drawCentered(g, font, label, getX() + width / 2, textY, textColor);
            return;
        }
        int iconColor = theme.flat() && navigation >= .55f ? theme.primaryText()
                : GamblingTheme.mix(theme.icon(), theme.iconActive(), Math.max(navigation, hover * .65f));
        if (!theme.flat() && navigation > 0.1f) {
            int haze = GamblingMesh.alpha(theme.accent, (int) (24 * navigation));
            GamblingShapes.rect(g, getX() + 3, textY - 1, 12, 10, 4, haze);
            g.drawString(font, label, getX() + 18, textY + 1, haze, false);
        }
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (ICONS[icon][row].charAt(col) == '#') {
                    int px = getX() + 5 + col;
                    g.fill(px, textY + row, px + 1, textY + row + 1, iconColor);
                }
            }
        }
        GamblingTheme.drawText(g, font, label, getX() + 18, textY,
                textColor);
    }

    private void renderCard(GuiGraphics g, long now) {
        var p = GamblingTheme.palette();
        var font = Minecraft.getInstance().font;
        int x = getX(), y = getY();
        int accent = GamblingCards.gameColor(icon);
        if (isHoveredOrFocused()) lastCardHover = now;
        g.pose().pushPose();
        try {
            applyCardScale(g);
            GamblingCards.homeFrame(g, new GamblingCards.Box(x, y, width, height), accent, hover, press,
                    now, lastCardHover, icon);
            int size = Math.max(8, Math.min(64, Math.min(width - 28, (height - (continuation == null ? 15 : 25)) * 2 / 3)));
            if (p.flat()) size = Math.max(8, Math.round(size * .87f));
            int titleGap = p.flat() ? 7 : 4;
            int center = x + width / 2;
            int top = y + Math.max(2, (height - size - (continuation == null ? 13 : 24)) / 2);
            int iconX = center - size / 2, iconY = top + Math.round(press * 2);
            if (hover > .03f && CasesEffects.qualityGlow() > .3f) {
                GamblingShapes.softGlow(g, iconX - 2, iconY - 2, size + 4, size + 4, 6, accent, 4, 2, hover);
            }
            gameIcon(g, icon, iconX, iconY, size);
            GamblingCards.text(g, font, getMessage(), center, iconY + size + titleGap, width - 8,
                    height < 55 ? 1 : 1.15f, p.text);
            if (continuation != null) {
                GamblingCards.text(g, font, continuation, center, iconY + size + titleGap + 11, width - 8, .86f, p.secondaryText());
            }
        } finally {
            g.pose().popPose();
        }
    }

    private float cardGrow() {
        return Math.min(Math.min(width, height) * .013f, 2.5f) * hover;
    }

    private void applyCardScale(GuiGraphics g) {
        float grow = cardGrow(), cx = getX() + width / 2f, cy = getY() + height / 2f;
        g.pose().translate(cx, cy, 0);
        g.pose().scale(1 + 2 * grow / width, 1 + 2 * grow / height, 1);
        g.pose().translate(-cx, -cy, 0);
    }

    private boolean infoHit(double mx, double my) {
        float grow = infoOwner.cardGrow();
        float cx = infoOwner.getX() + infoOwner.width / 2f, cy = infoOwner.getY() + infoOwner.height / 2f;
        double x = cx + (mx - cx) / (1 + 2 * grow / infoOwner.width);
        double y = cy + (my - cy) / (1 + 2 * grow / infoOwner.height);
        return x >= getX() && x < getX() + width && y >= getY() && y < getY() + height;
    }

    @Override public boolean isMouseOver(double x, double y) {
        return infoOwner == null ? super.isMouseOver(x, y) : active && visible && infoHit(x, y);
    }

    @Override protected boolean clicked(double x, double y) {
        return infoOwner == null ? super.clicked(x, y) : isMouseOver(x, y);
    }

    static void gameIcon(GuiGraphics g, int game, int x, int y, int size) {
        int accent = GamblingCards.gameColor(game);
        int color = GamblingTheme.mix(accent, 0xfff2eff1, .40f);
        GamblingShapes.rect(g, x - 2, y - 2, size + 4, size + 4, 5,
                GamblingTheme.mix(0xff171822, accent, .20f));
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (ICONS[game][row].charAt(col) != '#') continue;
                g.fill(x + col * size / 8, y + row * size / 8,
                        x + (col + 1) * size / 8, y + (row + 1) * size / 8, color);
            }
        }
    }

    private static final String[] BOLT = {"...##..", "..###..", ".###...", "######.", "..###..", ".###...", ".##....", "#......"};

    private void renderLightning(GuiGraphics g, GamblingPalette p) {
        int x = getX(), y = getY();
        boolean fast = selection > 0;
        int accent = GamblingCards.textAccent(p.accent);
        int surface = fast ? GamblingTheme.mix(p.card, p.accent, .24f + hover * .14f)
                           : GamblingTheme.mix(p.inset(), p.hover, .25f + hover * .17f);
        if (fast && CasesEffects.qualityGlow() > .3f)
            GamblingShapes.softGlow(g, x, y, width, height, 6, p.accent, 3, 2, .75f);
        if (!active) surface = p.disabled();
        GamblingShapes.raised(g, x, y, width, height, 5, 3, press * 2,
                fast && active ? p.selectedDepth() : p.raisedDepth(), surface,
                fast ? GamblingTheme.mix(surface, p.accent, .24f) : p.border);
        int scale = Math.max(1, Math.min(2, (height - 5) / 8));
        int px = x + (width - 7 * scale) / 2, py = y + (height - 3 - 8 * scale) / 2 + Math.round(press * 1.4f);
        int color = fast && active ? accent : p.secondaryText();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 7; col++) {
                if (!bolt(row, col)) continue;
                boolean inner = bolt(row - 1, col) && bolt(row + 1, col) && bolt(row, col - 1) && bolt(row, col + 1);
                int ink = fast || !inner ? color : surface;
                g.fill(px + col * scale, py + row * scale, px + (col + 1) * scale, py + (row + 1) * scale, ink);
            }
        }
    }

    private static boolean bolt(int row, int col) {
        return row >= 0 && row < BOLT.length && col >= 0 && col < 7 && BOLT[row].charAt(col) == '#';
    }

    private void drawPreview(GuiGraphics g, GamblingPalette theme, boolean selected) {
        int swatch = Math.max(2, Math.min(7, (width - 10) / 3));
        int left = getX() + (width - 3 * swatch) / 2;
        int top = getY() + 5 + Math.round(press * 2);
        GamblingShapes.outline(g, left - 1, top - 1, swatch * 3 + 2, 8, 2,
                selected ? theme.accent : theme.secondary, preview.background);
        g.fill(left + swatch, top, left + 2 * swatch, top + 6, preview.panel);
        g.fill(left + 2 * swatch, top, left + 3 * swatch, top + 6, preview.accent);
    }
}


