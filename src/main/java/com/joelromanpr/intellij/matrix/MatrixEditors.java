package com.joelromanpr.intellij.matrix;

import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorFactory;
import com.intellij.openapi.editor.EditorKind;
import com.intellij.openapi.editor.event.CaretEvent;
import com.intellij.openapi.editor.event.CaretListener;
import com.intellij.openapi.editor.event.EditorFactoryEvent;
import com.intellij.openapi.editor.event.EditorFactoryListener;
import com.intellij.openapi.editor.markup.CustomHighlighterRenderer;
import com.intellij.openapi.editor.markup.HighlighterLayer;
import com.intellij.openapi.editor.markup.HighlighterTargetArea;
import com.intellij.openapi.editor.markup.LineMarkerRendererEx;
import com.intellij.openapi.editor.markup.RangeHighlighter;
import com.intellij.openapi.util.Disposer;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** One clock for all visible main editors. No overlays, input interception or document edits. */
final class MatrixEditors implements EditorFactoryListener, Disposable {
    private final Map<Editor, Layer> layers = new IdentityHashMap<>();
    private final List<Layer> visible = new ArrayList<>();
    private final Timer clock = new Timer(125, event -> visible.forEach(Layer::tick));
    private final KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
    private final PropertyChangeListener activation = event -> onEdt(this::updateClock);
    private final HierarchyListener visibility = event -> {
        if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) updateClock();
    };
    private MatrixOptions options;
    private volatile boolean disposed;

    MatrixEditors(Disposable parent) {
        Disposer.register(parent, this);
        EditorFactory.getInstance().addEditorFactoryListener(this, this);
        refresh();
    }

    public void refresh() {
        if (disposed) return;
        MatrixOptions next = MatrixSettings.current();
        if (next.equals(options)) return;
        focus.removePropertyChangeListener("activeWindow", activation);
        boolean enabled = next.editorRain() || next.gutterRain() || next.caretLine();
        if (options == null || options.editorRain() != next.editorRain()
                || options.gutterRain() != next.gutterRain() || options.caretLine() != next.caretLine()) {
            clearLayers();
            options = next;
            if (enabled) {
                for (Editor editor : EditorFactory.getInstance().getAllEditors()) attach(editor);
            }
        } else {
            // Retain existing markers when changing the accent, density or motion preference.
            options = next;
            layers.values().forEach(Layer::repaintAll);
        }
        if (enabled && !next.reducedMotion()) focus.addPropertyChangeListener("activeWindow", activation);
        updateClock();
    }

    @Override
    public void editorCreated(EditorFactoryEvent event) {
        onEdt(() -> {
            attach(event.getEditor());
            updateClock();
        });
    }

    @Override
    public void editorReleased(EditorFactoryEvent event) {
        onEdt(() -> {
            Layer layer = layers.remove(event.getEditor());
            if (layer != null) {
                layer.remove();
                updateClock();
            }
        });
    }

    private void attach(Editor editor) {
        if (disposed || !(options.editorRain() || options.gutterRain() || options.caretLine())) return;
        if (editor.isDisposed() || editor.getEditorKind() != EditorKind.MAIN_EDITOR || editor.isOneLineMode()) return;
        layers.computeIfAbsent(editor, Layer::new);
    }

    private void updateClock() {
        visible.clear();
        Window active = focus.getActiveWindow();
        if (!disposed && active != null && !options.reducedMotion()) {
            for (Layer layer : layers.values()) {
                if (layer.content.isShowing() && SwingUtilities.getWindowAncestor(layer.content) == active) {
                    visible.add(layer);
                }
            }
        }
        if (visible.isEmpty()) clock.stop();
        else clock.start();
    }

    private void clearLayers() {
        clock.stop();
        visible.clear();
        layers.values().forEach(Layer::remove);
        layers.clear();
    }

    @Override
    public void dispose() {
        disposed = true;
        focus.removePropertyChangeListener("activeWindow", activation);
        if (SwingUtilities.isEventDispatchThread()) clearLayers();
        else ApplicationManager.getApplication().invokeAndWait(this::clearLayers);
    }

    private static void onEdt(Runnable operation) {
        if (SwingUtilities.isEventDispatchThread()) operation.run();
        else ApplicationManager.getApplication().invokeLater(operation);
    }

    private final class Layer implements CustomHighlighterRenderer, LineMarkerRendererEx, CaretListener {
        private final Editor editor;
        private final JComponent content;
        private final JComponent gutter;
        private final RangeHighlighter marker;
        private long elapsed;
        private Rectangle caret;

        Layer(Editor editor) {
            this.editor = editor;
            content = editor.getContentComponent();
            gutter = editor.getGutter() instanceof JComponent component ? component : null;
            // Editor-local markup keeps split views independent. Greedy boundaries cover edits
            // at both ends, including the first character inserted into an empty document.
            marker = editor.getMarkupModel().addRangeHighlighter(null, 0, editor.getDocument().getTextLength(),
                    HighlighterLayer.FIRST, HighlighterTargetArea.LINES_IN_RANGE);
            marker.setGreedyToLeft(true);
            marker.setGreedyToRight(true);
            if (options.editorRain() || options.caretLine()) marker.setCustomRenderer(this);
            if (options.gutterRain()) marker.setLineMarkerRenderer(this);
            if (options.caretLine()) editor.getCaretModel().addCaretListener(this);
            content.addHierarchyListener(visibility);
            repaintAll();
        }

        void remove() {
            content.removeHierarchyListener(visibility);
            if (!editor.isDisposed()) {
                if (options.caretLine()) editor.getCaretModel().removeCaretListener(this);
                if (marker.isValid()) editor.getMarkupModel().removeHighlighter(marker);
                repaintAll();
            }
        }

        private void repaintAll() {
            if (options.editorRain() || options.caretLine()) content.repaint();
            if (options.gutterRain() && gutter != null) gutter.repaint();
        }

        void tick() {
            elapsed += clock.getDelay();
            if (options.editorRain()) content.repaint(content.getVisibleRect());
            else if (caret != null) content.repaint(caret);
            if (options.gutterRain() && gutter != null) gutter.repaint(gutter.getVisibleRect());
        }

        @Override
        public void caretPositionChanged(CaretEvent event) {
            if (caret != null) content.repaint(caret);
            if (content.isShowing() && !editor.isDisposed()) content.repaint(caretBounds());
        }

        private Rectangle caretBounds() {
            Rectangle line = content.getVisibleRect();
            line.y = editor.visualLineToY(editor.getCaretModel().getPrimaryCaret().getVisualPosition().line);
            line.height = editor.getLineHeight();
            return line;
        }

        @Override
        public void paint(Editor owner, RangeHighlighter highlighter, Graphics graphics) {
            if (disposed || !(graphics instanceof Graphics2D g)) return;
            if (options.editorRain()) {
                MatrixRain.paint(g, new Rectangle(content.getSize()), options, elapsed);
            }
            if (options.caretLine()) {
                caret = caretBounds();
                MatrixRain.paintCaret(g, caret, options, elapsed);
            }
        }

        @Override
        public Position getPosition() {
            return Position.CUSTOM;
        }

        @Override
        public void paint(Editor owner, Graphics graphics, Rectangle area) {
            if (!disposed && graphics instanceof Graphics2D g) {
                Rectangle bounds = gutter == null ? area : new Rectangle(gutter.getSize());
                MatrixRain.paintGutter(g, bounds, options, elapsed);
            }
        }
    }
}
