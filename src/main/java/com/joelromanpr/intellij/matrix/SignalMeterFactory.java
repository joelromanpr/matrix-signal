package com.joelromanpr.intellij.matrix;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.EditorKind;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.CustomStatusBarWidget;
import com.intellij.openapi.wm.StatusBar;
import com.intellij.openapi.wm.StatusBarWidget;
import com.intellij.openapi.wm.StatusBarWidgetFactory;
import com.intellij.ui.scale.JBUIScale;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;

public final class SignalMeterFactory implements StatusBarWidgetFactory {
    private static final String ID = "MatrixSignal.Meter";
    private static final int[] HEIGHTS = {1, 2, 4, 2, 1, 3, 2, 1, 2};

    @Override public @NotNull String getId() { return ID; }
    @Override public @NotNull String getDisplayName() { return "Matrix Signal"; }
    // Visibility is already controlled by the status meter checkbox and presets.
    @Override public boolean isConfigurable() { return false; }

    @Override
    public @NotNull StatusBarWidget createWidget(@NotNull Project project) {
        return new Meter(project);
    }

    private static final class Meter implements CustomStatusBarWidget, CaretListener {
        private final Project project;
        private final JButton button;
        private final Timer timer = new Timer(65, event -> advance());
        private int phase;

        Meter(Project project) {
            this.project = project;
            button = new JButton() {
                @Override
                protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    try {
                        g.translate(getWidth() / 2, getHeight() / 2);
                        g.scale(JBUIScale.scale(1f), JBUIScale.scale(1f));
                        paintMeter(g, MatrixSettings.current().accent(), phase);
                    } finally {
                        g.dispose();
                    }
                }
            };
            button.setPreferredSize(JBUI.size(41, 18));
            button.setBorderPainted(false);
            button.setOpaque(false);
            button.setContentAreaFilled(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.getAccessibleContext().setAccessibleName("Matrix Signal settings");
            button.setToolTipText("Matrix Signal · Open settings");
            button.addActionListener(event -> MatrixActions.open(project));
        }

        @Override public @NotNull String ID() { return ID; }
        @Override public @NotNull JComponent getComponent() { return button; }

        @Override
        public void install(@NotNull StatusBar statusBar) {
            EditorFactory.getInstance().getEventMulticaster().addCaretListener(this, this);
            ApplicationManager.getApplication().getMessageBus().connect(this)
                    .subscribe(MatrixSettings.CHANGED, this::refresh);
            refresh();
        }

        private void refresh() {
            timer.stop();
            phase = 0;
            button.setVisible(MatrixSettings.current().meter());
            button.repaint();
        }

        @Override
        public void caretPositionChanged(@NotNull CaretEvent event) {
            if (event.getEditor().getProject() != project || event.getEditor().getEditorKind() != EditorKind.MAIN_EDITOR
                    || !button.isShowing() || MatrixSettings.current().reducedMotion()) return;
            phase = 1;
            timer.start();
        }

        private void advance() {
            if (++phase > 14 || !button.isShowing()) {
                phase = 0;
                timer.stop();
            }
            button.repaint();
        }

        @Override public void dispose() { timer.stop(); }
    }

    static void paintMeter(Graphics2D g, int accent, int phase) {
        for (int i = 0; i < HEIGHTS.length; i++) {
            int pulse = phase == 0 ? 0 : Math.max(0, 3 - Math.abs(phase - 3 - i));
            int height = Math.min(5, HEIGHTS[i] + pulse);
            g.setColor(new Color((accent & 0xFFFFFF) | (pulse > 0 ? 0xFF000000 : 0xB0000000), true));
            g.fillRect(4 * i - 17, -height - 1, 2, 2 * height + 2);
        }
    }
}
