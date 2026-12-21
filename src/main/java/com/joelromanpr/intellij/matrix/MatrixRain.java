package com.joelromanpr.intellij.matrix;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Stateless drawing shared by the editor and Settings preview. All coordinates are in logical pixels. */
final class MatrixRain {
    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final String[] GLYPHS = (FONT.canDisplay('ｱ')
            ? "0101ｱｲｳｴｵｶｷｸｹｺｻｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾊﾋﾌﾍﾎﾏﾐﾑﾒﾓﾗﾘﾙﾚﾛ01"
            : "0101011010{}<>[]").split("");
    private static final int ROW = 16;

    private MatrixRain() {}

    static void paint(Graphics2D g, Rectangle bounds, MatrixOptions options, long elapsedMillis) {
        drawStreams(g, bounds, options, elapsedMillis, false);
    }

    static void paintGutter(Graphics2D g, Rectangle bounds, MatrixOptions options, long elapsedMillis) {
        drawStreams(g, bounds, options, elapsedMillis, true);
    }

    private static void drawStreams(Graphics2D graphics, Rectangle bounds, MatrixOptions options,
                                    long elapsedMillis, boolean gutter) {
        if (bounds.isEmpty()) return;
        Graphics2D g = (Graphics2D) graphics.create(bounds.x, bounds.y, bounds.width, bounds.height);
        try {
            Rectangle clip = g.getClipBounds();
            if (clip.isEmpty()) return;
            g.setFont(FONT);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int density = options.density();
            int pitch = gutter ? 19 - density / 16 : 38 - density / 5;
            Color[] shades = palette(options.accent(), (gutter ? 68 : 34) + density / 3);
            long time = options.reducedMotion() ? 0 : elapsedMillis;

            // Anchor to the document, not the clip. A partial repaint during typing or scrolling
            // must produce exactly the same pixels as a full repaint of the same frame.
            int lastRow = (clip.y + clip.height - 1) / ROW;
            int lastColumn = (clip.x + clip.width - 1) / pitch;
            for (int col = clip.x / pitch; col <= lastColumn; col++) {
                int seed = mix(col + (gutter ? 57 : 1));
                int x = col * pitch + (pitch - 8) / 2;
                // Keep a quiet lane for line numbers, especially in a narrow gutter.
                if (gutter && bounds.width >= 38 && x > 8 && x < bounds.width / 2 + 5) continue;
                int length = 9 + seed % 11;
                int period = length + (gutter ? 5 : 12) + (seed >>> 7) % 16;
                int delay = 155 + (seed >>> 11) % 196;
                long head = (time + seed) / delay;
                for (int row = clip.y / ROW; row <= lastRow; row++) {
                    int age = Math.floorMod(head - row, period);
                    if (age >= length) continue;
                    // Characters stay put until the next wave reaches them.
                    int code = mix(seed + row * 31 + (int) (head - age));
                    int shade = age == 0 ? 0 : 1 + (age - 1) * (shades.length - 1) / (length - 1);
                    g.setColor(shades[shade]);
                    g.drawString(GLYPHS[code % GLYPHS.length], x, row * ROW + 13);
                }
            }
        } finally {
            g.dispose();
        }
    }

    private static int mix(int value) {
        value = (value ^ (value >>> 16)) * 0x45d9f3b;
        value = (value ^ (value >>> 16)) * 0x45d9f3b;
        return (value ^ (value >>> 16)) & Integer.MAX_VALUE;
    }

    private static Color[] palette(int rgb, int strength) {
        Color[] result = new Color[16];
        Color accent = new Color(rgb);
        result[0] = new Color((accent.getRed() + 255) / 2, (accent.getGreen() + 255) / 2,
                (accent.getBlue() + 255) / 2, strength);
        for (int i = 1; i < result.length; i++) {
            int alpha = 3 + strength * (result.length - i) / 21;
            result[i] = translucent(rgb, alpha);
        }
        return result;
    }

    static void paintCaret(Graphics2D graphics, Rectangle line, MatrixOptions options, long elapsedMillis) {
        if (line.isEmpty() || !graphics.hitClip(line.x, line.y, line.width, line.height)) return;
        Graphics2D g = (Graphics2D) graphics.create(line.x, line.y, line.width, line.height);
        try {
            int rgb = options.accent();
            g.setColor(translucent(rgb, 11));
            g.fillRect(0, 0, line.width, line.height);
            g.setColor(translucent(rgb, 54));
            g.fillRect(0, line.height - 1, line.width, 1);
            int beam = Math.clamp(line.width / 4, 50, 240);
            int end = options.reducedMotion() ? Math.min(beam, line.width / 2)
                    : (int) ((elapsedMillis % 7100) * (line.width + beam) / 7100);
            g.setPaint(new GradientPaint(end - beam, 0, translucent(rgb, 0), end, 0, translucent(rgb, 156)));
            g.fillRect(end - beam, line.height - 1, beam, 1);
            g.setColor(translucent(rgb, 191));
            g.fillRect(end - 3, line.height - 2, 3, 2);
        } finally {
            g.dispose();
        }
    }

    private static Color translucent(int rgb, int alpha) {
        return new Color((rgb & 0xFFFFFF) | (alpha << 24), true);
    }
}
