package com.joelromanpr.intellij.matrix;

import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class MatrixTest {
    @Test
    void settingsRoundTripPreservesIndependentChoicesAndBoundsDensity() {
        var settings = new MatrixSettings();
        var data = new MatrixSettings.Data();
        data.progress = false;
        data.gutterRain = true;
        data.accent = 0x62DCFF;
        data.density = 500;
        data.previousTheme = "Original";
        settings.loadState(data);

        var saved = settings.getState();
        assertFalse(saved.progress);
        assertTrue(saved.gutterRain);
        assertFalse(saved.editorRain);
        assertEquals(0x62DCFF, saved.accent);
        assertEquals(100, saved.density);
        assertEquals("Original", saved.previousTheme);
    }

    @Test
    void reducedMotionFreezesTheRain() {
        assertArrayEquals(frame(true, 0), frame(true, 900));
        assertFalse(java.util.Arrays.equals(frame(false, 0), frame(false, 900)));
    }

    private int[] frame(boolean reduced, long millis) {
        var image = new BufferedImage(320, 180, BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            MatrixRain.paint(g, new Rectangle(320, 180), MatrixOptions.DEFAULT.withReducedMotion(reduced), millis);
        } finally {
            g.dispose();
        }
        return image.getRGB(0, 0, 320, 180, null, 0, 320);
    }
}
