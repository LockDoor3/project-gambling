package com.sss.gambling;

import java.util.function.DoubleToIntFunction;
import java.util.function.Consumer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

final class GamblingMesh {
    private static final int SEGMENTS = 256;
    private static final double TAU = 2 * Math.PI;
    private final BufferBuilder buffer;
    private final Matrix4f pose;

    private GamblingMesh(BufferBuilder buffer, Matrix4f pose) {
        this.buffer = buffer;
        this.pose = pose;
    }

    static void draw(GuiGraphics g, Consumer<GamblingMesh> drawing) {
        g.flush();
        var buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        drawing.accept(new GamblingMesh(buffer, g.pose().last().pose()));
        var batch = buffer.endOrDiscardIfEmpty();
        if (batch == null) return;
        var shader = RenderSystem.getShader();
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(batch);
        } finally {
            RenderSystem.setShader(() -> shader);
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (!blend) RenderSystem.disableBlend();
        }
    }

    record Point(double x, double y) {}

    private record Vertex(Point point, int color) {}

    static int alpha(int color, int opacity) {
        return color & 0xFFFFFF | opacity << 24;
    }

    static Point polar(double cx, double cy, double radius, double turn) {
        return new Point(cx + radius * Math.sin(turn * TAU), cy - radius * Math.cos(turn * TAU));
    }

    private void vertex(Vertex v) {
        int color = v.color();
        buffer.vertex(pose, (float) v.point().x(), (float) v.point().y(), 0)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24).endVertex();
    }

    private void triangle(Vertex a, Vertex b, Vertex c) {
        double cross = (b.point().x() - a.point().x()) * (c.point().y() - a.point().y())
                - (b.point().y() - a.point().y()) * (c.point().x() - a.point().x());
        vertex(a);
        vertex(cross > 0 ? c : b);
        vertex(cross > 0 ? b : c);
    }

    void triangle(Point a, Point b, Point c, int color) {
        triangle(new Vertex(a, color), new Vertex(b, color), new Vertex(c, color));
    }

    void quad(Point a, int ac, Point b, int bc, Point c, int cc, Point d, int dc) {
        var va = new Vertex(a, ac);
        var vb = new Vertex(b, bc);
        var vc = new Vertex(c, cc);
        triangle(va, vb, vc);
        triangle(va, vc, new Vertex(d, dc));
    }

    void arc(double cx, double cy, double inner, double outer, double start, double span,
             double feather, DoubleToIntFunction color) {
        arc(cx, cy, inner, outer, start, span, feather, SEGMENTS, color);
    }

    void arc(double cx, double cy, double inner, double outer, double start, double span,
             double feather, int fullCircleSegments, DoubleToIntFunction color) {
        if (span <= 0) return;
        int segments = Math.max(1, (int) Math.ceil(fullCircleSegments * span));
        for (int i = 0; i < segments; i++) {
            double a = (double) i / segments, b = (double) (i + 1) / segments;
            int ca = color.applyAsInt(a), cb = color.applyAsInt(b);
            double from = start + a * span, to = start + b * span;
            radialQuad(cx, cy, inner, outer, from, to, ca, cb, cb, ca);
            if (feather <= 0) continue;
            if (inner > 0) radialQuad(cx, cy, Math.max(0, inner - feather), inner, from, to,
                    alpha(ca, 0), alpha(cb, 0), cb, ca);
            radialQuad(cx, cy, outer, outer + feather, from, to, ca, cb, alpha(cb, 0), alpha(ca, 0));
        }
    }

    void radialQuad(double cx, double cy, double inner, double outer, double from, double to,
                    int a, int b, int c, int d) {
        quad(polar(cx, cy, inner, from), a, polar(cx, cy, inner, to), b,
                polar(cx, cy, outer, to), c, polar(cx, cy, outer, from), d);
    }
}

