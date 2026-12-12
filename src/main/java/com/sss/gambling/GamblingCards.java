package com.sss.gambling;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static com.sss.gambling.GamblingTheme.*;

final class GamblingCards {
    private static final float CORNER = 8;
    private static final int[] GAMES = {0xff469cdb, 0xffca647d, 0xffba8550, 0xff43a484, 0xff8a70ce, 0xff4294a5, 0xffc28bd9, PlinkoView.CORAL};

    record Box(int x, int y, int w, int h) {
        int center() { return x + w / 2; }
        boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    static Box cell(Box grid, int columns, int rows, int gap, int index) {
        int col = index % columns, row = index / columns;
        int availableWidth = grid.w() - (columns - 1) * gap;
        int availableHeight = grid.h() - (rows - 1) * gap;
        int left = availableWidth * col / columns, top = availableHeight * row / rows;
        return new Box(grid.x() + left + col * gap, grid.y() + top + row * gap,
                availableWidth * (col + 1) / columns - left, availableHeight * (row + 1) / rows - top);
    }

    static Box homeCell(Box grid, int count, int index) {
        int columns = count >= 7 ? 4 : count >= 5 ? 3 : count;
        int rows = count >= 5 ? 2 : 1;
        Box start = cell(grid, columns, rows, 11, index);
        if ((count != 5 && count != 7) || index != count - 1) return start;
        Box end = cell(grid, columns, rows, 11, index + 1);
        return new Box(start.x(), start.y(), end.x() + end.w() - start.x(), start.h());
    }

    static void homeFrame(GuiGraphics g, Box box, int color, float hover, float press, long now,
                          long lastHover, int seed) {
        var p = palette();
        int fill = mix(p.card, color, .13f + hover * .10f);
        int edge = mix(p.border, color, .38f + hover * .45f);
        var quality = GamblingConfig.CASES_QUALITY.get();
        boolean high = quality == GamblingConfig.CasesQuality.HIGH;
        if (hover > .012f && quality != GamblingConfig.CasesQuality.LOW) {
            GamblingShapes.softGlow(g, box.x(), box.y(), box.w(), box.h(), CORNER, color, 2.5f,
                    high ? 3 : 2, hover);
        }
        GamblingShapes.rect(g, box.x(), box.y() + 3, box.w(), box.h() - 3, CORNER,
                mix(p.raisedDepth(), color, .15f));
        GamblingShapes.outline(g, box.x(), box.y() + 2 * press, box.w(), box.h() - 3, CORNER, edge, fill);
        if (hover <= .012f || quality == GamblingConfig.CasesQuality.LOW) return;

        double phase = Math.floorMod(now + seed * 613L, 2200L) / 2200.0;
        sweep(g, box, CORNER, phase, textAccent(color), hover, high ? 15 : 10, hover);
        GamblingMesh.draw(g, mesh -> {
            for (int i = 0; i < (high ? 5 : 3); i++) {
                long time = now + seed * 173L + i * 307L;
                long age = Math.floorMod(time, 1080);
                if (age >= 640 || now - age > lastHover) continue;
                double t = age / 640.0;
                var point = rimPoint(box, CORNER, 3, Math.floorMod(time / 1080 * 281 + i * 173, 997) / 997.0 + .045 * t);
                int opacity = (int) (125 * Math.sin(Math.PI * t) * hover);
                CasesEffects.particle(mesh, point, high ? 1.25 : .9, 2.2, color, opacity);
            }
        });
    }

    static int gameColor(int game) { return GAMES[game - GamblingNetwork.CRASH]; }

    static int textAccent(int color) {
        var p = palette();
        return mix(color, p.text, p.flat() ? .58f : .45f);
    }

    static void frame(GuiGraphics g, Box box, int color, float hover, float press, boolean featured, long now, int seed) {
        if (box.w() < 4 || box.h() < 4) return;
        var p = palette();
        int fill = mix(mix(p.card, p.hover, hover * .58f), color,
                (featured ? .20f : .09f) + .07f * hover + .10f * press);
        int edge = mix(p.border, color, (featured ? .58f : .37f) + hover * .28f);
        float radius = Math.min(CORNER, Math.min(box.w(), box.h()) / 2f - 1);
        var quality = GamblingConfig.CASES_QUALITY.get();
        if (quality != GamblingConfig.CasesQuality.LOW) {
            float strength = (featured ? .62f : .28f) + .68f * hover;
            GamblingShapes.softGlow(g, box.x(), box.y(), box.w(), box.h(), radius, color,
                    2.8f, quality == GamblingConfig.CasesQuality.HIGH ? 3 : 2, strength * (p.flat() ? .65f : 1));
        }
        GamblingShapes.outline(g, box.x(), box.y(), box.w(), box.h(), radius, edge, fill);
        if (quality != GamblingConfig.CasesQuality.LOW) {
            long cycle = featured ? 3700 : 5100;
            double phase = Math.floorMod(now + seed * 613L, cycle) / (double) cycle;
            sweep(g, box, radius, phase, textAccent(color), hover, quality == GamblingConfig.CasesQuality.HIGH ? 16 : 12, 1);
        }
    }

    static void sweep(GuiGraphics g, Box box, float radius, double phase, int color, float hover, int segments, float opacity) {
        double arc = .20;
        int power = (int) ((94 + 72 * hover) * opacity);
        GamblingMesh.draw(g, mesh -> {
            for (int i = 0; i < segments; i++) {
                double a = i / (double) segments, b = (i + 1) / (double) segments;
                double from = phase + arc * (a - .5), to = phase + arc * (b - .5);
                int ca = GamblingMesh.alpha(color, (int) (power * Math.sin(Math.PI * a)));
                int cb = GamblingMesh.alpha(color, (int) (power * Math.sin(Math.PI * b)));
                mesh.quad(rimPoint(box, radius, .25, from), ca, rimPoint(box, radius, .25, to), cb,
                        rimPoint(box, radius, 1.55, to), GamblingMesh.alpha(color, 0),
                        rimPoint(box, radius, 1.55, from), GamblingMesh.alpha(color, 0));
            }
        });
    }

    private static GamblingMesh.Point rimPoint(Box box, double radius, double inset, double phase) {
        double radiusInset = Math.max(.25, radius - inset);
        double horizontal = box.w() - 2 * radius, vertical = box.h() - 2 * radius;
        double corner = radiusInset * Math.PI / 2;
        double distance = (phase - Math.floor(phase)) * (2 * horizontal + 2 * vertical + 4 * corner);
        for (int side = 0; side < 4; side++) {
            double length = side % 2 == 0 ? horizontal : vertical;
            double fromX = box.x() + (side == 1 || side == 2 ? box.w() - radius : radius);
            double fromY = box.y() + (side >= 2 ? box.h() - radius : radius);
            double angle = (side - 1) * Math.PI / 2;
            if (distance <= length) {
                return new GamblingMesh.Point(fromX + radiusInset * Math.cos(angle) - distance * Math.sin(angle),
                        fromY + radiusInset * Math.sin(angle) + distance * Math.cos(angle));
            }
            distance -= length;
            if (distance <= corner || side == 3) {
                double curve = angle + Math.min(corner, distance) / radiusInset;
                return new GamblingMesh.Point(fromX - length * Math.sin(angle) + radiusInset * Math.cos(curve),
                        fromY + length * Math.cos(angle) + radiusInset * Math.sin(curve));
            }
            distance -= corner;
        }
        throw new AssertionError();
    }

    static void text(GuiGraphics g, Font font, Component title, int center, int y, int room, float scale, int ink) {
        scale = Math.min(scale, Math.max(1, room) / (float) Math.max(1, font.width(title)));
        g.pose().pushPose();
        try {
            g.pose().translate(center, y, 0);
            g.pose().scale(scale, scale, 1);
            drawCentered(g, font, title, 0, 0, ink);
        } finally {
            g.pose().popPose();
        }
    }

    static void buttonFace(GuiGraphics g, Font font, Box box, Component title, int color, boolean enabled, float hover) {
        var p = palette();
        int fill = enabled ? mix(p.raised(), color, .18f + hover * .12f) : p.disabled();
        int depth = Math.min(3, box.h() / 4);
        GamblingShapes.raised(g, box.x(), box.y(), box.w(), box.h(), 5, depth, 0,
                p.raisedDepth(), fill, mix(fill, color, enabled ? .22f : .08f));
        text(g, font, title, box.center(), box.y() + Math.max(1, (box.h() - depth - 8) / 2),
                box.w() - 6, .95f, enabled ? p.text : p.secondaryText());
    }

    private GamblingCards() {}
}
