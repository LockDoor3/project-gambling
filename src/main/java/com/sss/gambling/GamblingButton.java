package com.sss.gambling;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class GamblingButton extends Button {
    private static final String[][] ICONS = {
            {"...##...", "..#..#..", ".#....#.", "#......#", ".#....#.", ".#.##.#.", ".#.##.#.", ".######."},
            {"....####", "......##", ".....#.#", "..#.#...", ".#.#....", "#.......", "#.......", "########"},
            {".######.", "#..##..#", "#..##..#", "###..###", "###..###", "#..##..#", "#..##..#", ".######."},
            {"...##...", "..####..", ".##..##.", "##.##.##", "...##...", "...##...", "...##...", "..####.."},
            {"#..#..#.", "........", ".#..#..#", "........", "#..#..#.", "........", ".#..#..#", "........"},
            {".######.", "#......#", "#......#", "########", "#..##..#", "#......#", "#......#", ".######."},
            {".######.", "#..#...#", "#..#...#", "#..###.#", "#......#", "#......#", "#......#", ".######."},
            {"........", ".######.", "##.#..##", ".#.#..#.", ".#.#..#.", "##.#..##", ".######.", "........"},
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
    private boolean lightning, lotteryFace;
    private Component description;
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

    void lotteryFace() { lotteryFace = true; }

    void card(int icon, Component description) {
        setIcon(icon);
        this.description = description;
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
        hover += ((active && isHoveredOrFocused() ? 1 : 0) - hover) * dt;
        float selected = preview == null ? selection : preview == theme ? 1 : 0;
        if (raised) navigation += ((active || wrapLabel ? selected : 0) - navigation) * dt;
        press += ((animated && pressedAt != 0 && now - pressedAt < 70 ? 1 : 0) - press) * dt;
        last = now;
        if (lotteryFace) {
            var font = Minecraft.getInstance().font;
            LotteryPanels.action(g, font, new GamblingCards.Box(getX(), getY(), width, height),
                getMessage(), active, hover, press, primary);
            return;
        }
        if (description != null) {
            renderCard(g, now);
            return;
        }
        if (lightning) {
            renderLightning(g, theme);
            return;
        }
        int base = tileColor != 0 ? tileColor : !active ? theme.disabled() : primary ? theme.primary() : theme.card;
        int color = GamblingTheme.mix(base, theme.buttonHover(), active ? hover * 0.36f : 0);
        float glow = animated && pulseAt != 0 && now - pulseAt < pulseDuration
                ? (float) Math.sin(Math.PI * (now - pulseAt) / (double) pulseDuration) : 0;
        int depth = theme.flat() ? 0 : icon >= 0 || raised ? 3 : mineTile ? 4 : 0;
        boolean accented = theme.flat() && (active || wrapLabel) && (primary || navigation >= .5f);
        if (theme.flat()) {
            drawFlat(g, theme, accented, glow);
        } else if (icon >= 0 || raised) {
            float highlight = navigation;
            int surface = GamblingTheme.mix(GamblingTheme.mix(
                    active || theme == GamblingPalette.BLUE ? theme.raised() : theme.disabled(), theme.active, highlight),
                    theme.buttonHover(), hover * .13f);
            GamblingShapes.raised(g, getX(), getY(), width, height, 5, depth, press * (depth - 0.5f),
                    GamblingTheme.mix(theme.raisedDepth(), theme.selectedDepth(), highlight), surface,
                    GamblingTheme.mix(surface, theme.accent, .07f + highlight * .10f));
        } else if (mineTile) {
            boolean highlighted = tileColor == theme.safeTile();
            int key = highlighted ? theme.safeGlow() : theme.lossGlow();
            int surface = GamblingTheme.mix(GamblingTheme.mix(base, theme.hover, hover), key, glow * .30f);
            if (glow > 0) GamblingShapes.rect(g, getX() - 0.8f, getY() - .8f, width + 1.6f, height + 1.6f,
                    width * .12f + 1, GamblingMesh.alpha(key, (int) (100 * glow)));
            GamblingShapes.raised(g, getX(), getY(), width, height, width * .12f, depth, press * 3,
                    highlighted || !active ? GamblingTheme.mix(theme.tileDepth(), base, .45f) : theme.tileDepth(),
                    surface, GamblingTheme.mix(surface, theme.text, .055f));
        } else GamblingTheme.panel(g, getX(), getY(), width, height, color);
        var font = Minecraft.getInstance().font;
        int textY = getY() + (height - depth - 8) / 2 + Math.round(press * Math.max(0, depth - 1));
        int textColor = active
                ? (icon >= 0 || raised) ? GamblingTheme.mix(theme.raisedText(), theme.primaryText(), Math.max(hover, navigation))
                : primary ? theme.primaryText() : theme.text
                : theme.secondaryText();
        if (theme.flat()) {
            textColor = accented ? theme.primaryText() : active ? theme.text : theme.secondaryText();
            if (mineTile) {
                textColor = tileColor == theme.safeTile() ? theme.winText()
                        : tileColor == theme.explodedTile() ? theme.primaryText() : theme.loss();
            }
        }
        if (mineTile) {
            String glyph = getMessage().getString();
            if (glyph.isEmpty()) return;
            int face = height - depth, glyphHeight = font.lineHeight - 1, measured = font.width(glyph);
            float scale = GamblingVisualLayout.mineGlyphScale(width, face, measured, glyphHeight, glow);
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
        int iconColor = accented ? theme.primaryText()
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
                theme.flat() ? textColor
                        : GamblingTheme.mix(theme.raisedText(), theme.primaryText(), Math.max(navigation, hover * .7f)));
    }

    private void renderCard(GuiGraphics g, long now) {
        var p = GamblingTheme.palette();
        var font = Minecraft.getInstance().font;
        int x = getX(), y = getY();
        int accent = GamblingCards.gameColor(icon), ink = GamblingCards.textAccent(accent);
        GamblingCards.frame(g, new GamblingCards.Box(x, y, width, height), accent, hover, press, false, now, icon);
        boolean compact = height < 86, shortCard = height < 54;
        boolean tiny = height < 42;
        int iconSize = tiny ? 8 : shortCard ? 12 : compact ? 16 : Math.min(32, Math.max(24, height / 3 - 3));
        int groupTop = compact ? y : y + (height - 86) / 4;
        int titleY = compact ? y + (shortCard ? 5 : 8) : groupTop + 9 + iconSize + 4;
        int shifted = Math.round(press * (shortCard ? 1 : 1.8f));
        int iconX = compact ? x + 7 : x + (width - iconSize) / 2;
        int iconY = groupTop + (shortCard ? 3 : 7) + shifted;
        int iconPad = shortCard ? 1 : 2;
        GamblingShapes.rect(g, iconX - iconPad, iconY - iconPad, iconSize + 2 * iconPad, iconSize + 2 * iconPad, 5,
                GamblingTheme.mix(p.inset(), accent, .18f));
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (ICONS[icon][row].charAt(col) != '#') continue;
                g.fill(iconX + col * iconSize / 8, iconY + row * iconSize / 8,
                        iconX + (col + 1) * iconSize / 8, iconY + (row + 1) * iconSize / 8, ink);
            }
        }
        int textLeft = x + (compact ? 27 : 6), room = x + width - 6 - textLeft;
        GamblingCards.text(g, font, getMessage(), textLeft + room / 2, titleY + shifted, room,
                compact ? 1 : 1.15f, p.text);
        int actionHeight = tiny ? 10 : compact ? 13 : 17;
        int actionY = y + height - actionHeight - (shortCard ? 3 : 5);
        int descriptionY = tiny ? y + 13 : shortCard ? y + 16 : compact ? y + 25 : titleY + 13;
        int lines = Math.min(3, (actionY - descriptionY - 1) / 9);
        if (lines == 1) {
            String label = description.getString();
            if (font.width(label) > width - 10) label = font.plainSubstrByWidth(label, width - 16) + "…";
            GamblingTheme.drawCentered(g, font, label, x + width / 2, descriptionY, p.secondaryText());
        } else if (lines > 1) {
            var wrapped = font.split(description, width - 10);
            for (int i = 0; i < Math.min(wrapped.size(), lines); i++) {
                var line = wrapped.get(i);
                GamblingTheme.drawText(g, font, line, x + (width - font.width(line)) / 2,
                        descriptionY + 9 * i, p.secondaryText());
            }
        }
        int actionWidth = Math.min(width - 10, 78);
        GamblingCards.buttonFace(g, font, new GamblingCards.Box(x + (width - actionWidth) / 2,
                actionY + shifted, actionWidth, actionHeight), Component.translatable("gambling.home.play"), accent, active, hover);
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
        GamblingShapes.outline(g, x, y, width, height, 6, fast ? p.accent : p.border, surface);
        int scale = Math.max(1, Math.min(2, (height - 5) / 8));
        int px = x + (width - 7 * scale) / 2, py = y + (height - 8 * scale) / 2 + Math.round(press * 1.4f);
        int color = fast ? accent : p.secondaryText();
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

    private void drawFlat(GuiGraphics g, GamblingPalette theme, boolean accented, float glow) {
        int surface;
        int edge = theme.border;
        float radius = mineTile ? width * .12f : icon >= 0 || raised ? 5 : GamblingShapes.BUTTON;
        if (mineTile) {
            boolean safe = tileColor == theme.safeTile();
            boolean revealed = safe || tileColor == theme.mineTile() || tileColor == theme.explodedTile();
            int result = safe ? theme.win() : theme.loss();
            surface = GamblingTheme.mix(tileColor, revealed ? result : theme.hover, revealed ? glow * .18f : hover);
            edge = revealed ? GamblingTheme.mix(theme.border, result, .48f) : theme.inputBorder();
            if (glow > 0) GamblingShapes.glow(g, getX(), getY(), width, height, radius, result, glow * .40f);
        } else if (accented) {
            surface = GamblingTheme.mix(theme.primary(), theme.primaryHover(), Math.max(hover, press));
            edge = surface;
        } else {
            surface = active ? GamblingTheme.mix(theme.card, theme.hover, Math.max(hover, press)) : theme.disabled();
            if (active && isFocused()) edge = theme.accent;
        }
        GamblingShapes.outline(g, getX(), getY(), width, height, radius, edge, surface);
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


