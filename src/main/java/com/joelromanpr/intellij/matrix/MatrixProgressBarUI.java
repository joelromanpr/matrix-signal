package com.joelromanpr.intellij.matrix;

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI;
import com.intellij.util.ui.JBUI;

import javax.swing.JComponent;
import javax.swing.JProgressBar;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Window;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Swing's ordinary progress bars become strips of phosphor cells. */
public final class MatrixProgressBarUI extends DarculaProgressBarUI {
    private static final String KEY = "ProgressBarUI";
    private static final String NAME = MatrixProgressBarUI.class.getName();
    // Include detached renderers and hidden dialogs when restoring the delegate on unload.
    private static final Set<JProgressBar> BARS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static Object previousOverride;

    public static ComponentUI createUI(JComponent component) {
        return new MatrixProgressBarUI();
    }

    static void settingsChanged(MatrixOptions previous, MatrixOptions next) {
        if (previous.progress() != next.progress()
                || (next.progress() && previous.reducedMotion() != next.reducedMotion())) {
            // Reinstall only when changing delegates or restarting the indeterminate timer.
            sync(next.progress());
        } else if (next.progress() && previous.accent() != next.accent()) {
            for (JProgressBar bar : BARS.toArray(JProgressBar[]::new)) bar.repaint();
        }
    }

    /** Called on the EDT after a settings or look-and-feel change and before plugin unload. */
    public static void sync(boolean enabled) {
        Object current = UIManager.get(KEY);
        if (enabled && !NAME.equals(current)) {
            UIManager.put(NAME, MatrixProgressBarUI.class);
            // put returns only the user override. Restoring null follows the new LAF after a switch.
            previousOverride = UIManager.put(KEY, NAME);
            for (Window window : Window.getWindows()) {
                if (window.isDisplayable()) refreshExisting(window, current);
            }
            return;
        }
        if (!enabled) {
            if (NAME.equals(current)) UIManager.put(KEY, previousOverride);
            previousOverride = null;
            // UIDefaults caches both the class and its reflective createUI method.
            UIManager.put(NAME, null);
            UIManager.put(MatrixProgressBarUI.class, null);
        }
        for (JProgressBar bar : BARS.toArray(JProgressBar[]::new)) {
            if (bar.getUI() instanceof MatrixProgressBarUI) bar.updateUI();
        }
    }

    private static void refreshExisting(Component component, Object oldUI) {
        if (component instanceof JProgressBar bar) {
            if (bar.getUI() != null && bar.getUI().getClass().getName().equals(oldUI)) bar.updateUI();
        } else if (component instanceof Container container) {
            for (Component child : container.getComponents()) refreshExisting(child, oldUI);
        }
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        BARS.add(progressBar);
    }

    @Override
    public void uninstallUI(JComponent c) {
        BARS.remove(progressBar);
        super.uninstallUI(c);
    }

    @Override
    protected void startAnimationTimer() {
        if (!MatrixSettings.current().reducedMotion()) super.startAnimationTimer();
    }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension size = super.getPreferredSize(c);
        if (!progressBar.isStringPainted() && c.getClientProperty("ProgressBar.stripeWidth") == null) {
            if (progressBar.getOrientation() == JProgressBar.HORIZONTAL) size.height = JBUI.scale(7);
            else size.width = JBUI.scale(7);
        }
        return size;
    }

    @Override
    public void paint(Graphics graphics, JComponent c) {
        // Leave test outcomes, custom multi-color bars and labels to the IDE.
        if (progressBar.isStringPainted() || c.getClientProperty("ProgressBar.status") != null
                || c.getClientProperty("ProgressBar.progressPaint") != null
                || c.getClientProperty("ProgressBar.indeterminateStartColor") != null
                || c.getClientProperty("ProgressBar.indeterminateEndColor") != null
                || (c.getForeground() != null && !c.getForeground().equals(UIManager.getColor("ProgressBar.foreground")))) {
            // Darcula's indeterminate painter reads its parent's background even in an offscreen renderer.
            if (progressBar.isIndeterminate() && c.isOpaque() && c.getParent() == null) {
                super.paintDeterminate(graphics, c);
            } else {
                super.paint(graphics, c);
            }
            return;
        }
        Insets insets = c.getInsets();
        int width = c.getWidth() - insets.left - insets.right;
        int height = c.getHeight() - insets.top - insets.bottom;
        if (width <= 0 || height <= 0) return;

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            if (c.isOpaque() && c.getParent() != null) {
                g.setColor(c.getParent().getBackground());
                g.fillRect(0, 0, c.getWidth(), c.getHeight());
            }
            g.translate(insets.left, insets.top);
            boolean vertical = progressBar.getOrientation() == JProgressBar.VERTICAL;
            if (vertical) {
                g.translate(0, height);
                g.rotate(-Math.PI / 2);
            } else if (!c.getComponentOrientation().isLeftToRight()) {
                g.translate(width, 0);
                g.scale(-1, 1);
            }
            if (!c.isEnabled()) g.setComposite(AlphaComposite.SrcOver.derive(0.45f));
            int length = vertical ? height : width;
            int available = vertical ? width : height;
            Dimension preferred = c.getPreferredSize();
            int thickness = Math.min(available, vertical ? preferred.width : preferred.height);
            g.translate(0, (available - thickness) / 2);
            MatrixOptions options = MatrixSettings.current();
            double fraction = progressBar.isIndeterminate() ? Double.NaN :
                    getAmountFull(insets, width, height) / (double) length;
            long millis = options.reducedMotion() || !c.isEnabled() ? 0 : System.nanoTime() / 1_000_000;
            paintSignal(g, length, thickness, options.accent(), fraction, millis);
        } finally {
            g.dispose();
        }
    }

    // 3 x 5 pixel glyphs retain sharp edges even on the narrow status bar.
    private static final int[] GLYPHS = {
            0b111_101_101_101_111, 0b010_111_010_010_100, 0b111_001_010_010_100,
            0b001_111_101_001_010, 0b010_110_010_010_111, 0b111_010_111_010_010,
            0b101_101_001_001_010, 0b100_111_101_001_110, 0b111_001_111_001_111,
            0b010_111_101_101_010, 0b111_000_111_010_100, 0b100_101_101_001_110
    };

    /** A NaN fraction paints a repeating pulse. Pass zero milliseconds for a still frame. */
    static void paintSignal(Graphics2D g, int length, int thickness, int accent, double fraction, long millis) {
        if (length <= 0 || thickness <= 0) return;
        int pixel = Math.max(1, thickness / 7);
        int step = pixel * 6;
        int cells = Math.max(1, (length + step - 1) / step);
        int period = Math.min(24, cells);
        int head = (int) (millis / 75) + period * 2 / 3;
        boolean pulse = Double.isNaN(fraction);
        int end = Math.clamp(Math.round(fraction * length), 0, length);
        Color ink = new Color(0x07110E);
        Color bright = new Color(accent);
        Color glow = new Color(accent | 0xC0C0C0);
        Color dim = new Color((accent & 0xFFFFFF) | 0x38000000, true);
        Color trail = new Color((accent & 0xFFFFFF) | 0x90000000, true);
        g.setColor(ink);
        g.fillRect(0, 0, length, thickness);
        for (int i = 0, x = 0; x < length; i++, x += step) {
            int distance = Math.floorMod(head - i, period);
            int width = Math.min(step - pixel, length - x);
            int fill = pulse ? (distance == 0 ? width : 0) : Math.min(width, end - x);
            Color code = dim;
            if (fill > 0) {
                g.setColor(pulse ? glow : bright);
                g.fillRect(x, 0, fill, thickness);
                code = ink;
            } else if (pulse && distance < 9) {
                code = distance < 4 ? bright : trail;
            }
            g.setColor(code);
            if (thickness >= pixel * 5 && width >= pixel * 4) {
                int tick = pulse ? (int) ((millis + i * 41L) / 265) : 0;
                int glyph = GLYPHS[Math.floorMod(i * 7 + tick, GLYPHS.length)];
                int top = (thickness - 5 * pixel) / 2;
                for (int bit = 0; bit < 15; bit++) {
                    if ((glyph & (1 << (14 - bit))) != 0) {
                        g.fillRect(x + (1 + bit % 3) * pixel, top + bit / 3 * pixel, pixel, pixel);
                    }
                }
            } else if (fill <= 0) {
                g.fillRect(x, 0, width, thickness);
            }
        }
        if (!pulse && end > 0) {
            g.setColor(glow);
            g.fillRect(Math.max(0, end - pixel), 0, Math.min(pixel, end), thickness);
        }
    }
}
