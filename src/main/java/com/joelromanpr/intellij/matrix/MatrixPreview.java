package com.joelromanpr.intellij.matrix;

import com.intellij.openapi.editor.colors.EditorColorsManager;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.JBUI;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.geom.RoundRectangle2D;

/** A miniature editor using the same renderers as the active IDE. Never applies draft settings. */
final class MatrixPreview extends JComponent {
    private final Timer clock = new Timer(100, event -> repaint());
    private MatrixOptions options = MatrixOptions.DEFAULT;
    private boolean themed;

    MatrixPreview() {
        setPreferredSize(JBUI.size(430, 185));
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) syncClock();
        });
    }

    void showOptions(MatrixOptions next, boolean theme) {
        options = next;
        themed = theme;
        syncClock();
        repaint();
    }

    private void syncClock() {
        if (isShowing() && !options.reducedMotion() && (options.progress() || options.editorRain()
                || options.caretLine() || options.gutterRain() || options.meter())) clock.start();
        else clock.stop();
    }

    void stop() { clock.stop(); }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            float scale = JBUIScale.scale(1f);
            g.scale(scale, scale);
            draw(g, (int) (getWidth() / scale), (int) (getHeight() / scale));
        } finally {
            g.dispose();
        }
    }

    private void draw(Graphics2D g, int width, int height) {
        long time = options.reducedMotion() ? 0 : System.nanoTime() / 1_000_000L;
        var scheme = EditorColorsManager.getInstance().getGlobalScheme();
        Color panel = themed ? new Color(0x10211B) : UIManager.getColor("Panel.background");
        Color text = themed ? new Color(0xD7F0E2) : scheme.getDefaultForeground();
        Color background = themed ? new Color(0x07110E) : scheme.getDefaultBackground();
        Color highlight = themed ? new Color(0x50F596) : text;
        Color accent = new Color(options.accent());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.clip(new RoundRectangle2D.Float(0, 0, width, height, 16, 16));
        g.setColor(panel);
        g.fillRect(0, 0, width, height);
        g.setColor(background);
        g.fillRect(0, 31, width, height - 63);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
        g.setColor(themed ? highlight : UIManager.getColor("Label.foreground"));
        g.drawString("MATRIX  /  SIGNAL", 15, 20);
        g.drawString("Preview.kt", width - 90, 20);
        if (options.editorRain()) MatrixRain.paint(g, new Rectangle(42, 31, width - 42, height - 63), options, time);
        if (options.gutterRain()) MatrixRain.paintGutter(g, new Rectangle(0, 31, 41, height - 63), options, time);
        if (options.caretLine()) MatrixRain.paintCaret(g, new Rectangle(42, 87, width - 42, 23), options, time);
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        g.setColor(new Color(text.getRGB() & 0xFFFFFF | 0x99000000, true));
        for (int i = 0; i < 4; i++) g.drawString(Integer.toString(i + 1), 17, 59 + i * 23);
        g.setColor(highlight);
        g.drawString("fun", 56, 59);
        g.drawString("val", 88, 82);
        g.setColor(themed ? new Color(0x74DDFA) : text);
        g.drawString("transmit", 90, 59);
        g.drawString("println", 88, 105);
        g.setColor(text);
        g.drawString("() {", 159, 59);
        g.drawString("signal = ", 122, 82);
        g.drawString("(signal)", 147, 105);
        g.drawString("}", 56, 128);
        g.setColor(themed ? new Color(0xB5E798) : text);
        g.drawString("\"Hello, world\"", 199, 82);
        g.setColor(themed ? text : UIManager.getColor("Label.foreground"));
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        g.drawString("Build", 15, height - 12);
        g.translate(64, height - 20);
        if (options.progress()) {
            MatrixProgressBarUI.paintSignal(g, width - 130, 9, accent.getRGB(), Double.NaN, time);
        } else {
            g.setColor(UIManager.getColor("ProgressBar.foreground"));
            g.fillRoundRect(0, 2, (width - 130) * 2 / 3, 5, 5, 5);
        }
        if (options.meter()) {
            g.translate(width - 97, 5);
            SignalMeterFactory.paintMeter(g, accent.getRGB(), (int) ((time / 100) % 15));
        }
    }
}
