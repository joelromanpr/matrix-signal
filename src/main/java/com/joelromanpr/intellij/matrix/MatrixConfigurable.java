package com.joelromanpr.intellij.matrix;

import com.intellij.ide.ui.LafManager;
import com.intellij.openapi.options.SearchableConfigurable;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBLabel;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;

public final class MatrixConfigurable implements SearchableConfigurable {
    private Panel panel;

    @Override public @NotNull String getId() { return MatrixTheme.ID; }
    @Override public @NotNull String getDisplayName() { return "Matrix Signal"; }

    @Override
    public JComponent createComponent() {
        panel = new Panel();
        reset();
        return panel;
    }

    @Override
    public boolean isModified() {
        return panel != null && (!panel.options().equals(MatrixSettings.current())
                || panel.theme.isSelected() != panel.initialTheme);
    }

    @Override
    public void apply() {
        MatrixSettings settings = MatrixSettings.instance();
        settings.update(panel.options());
        if (panel.initialTheme != panel.theme.isSelected()) settings.switchTheme(panel.theme.isSelected());
        reset();
    }

    @Override
    public void reset() {
        if (panel == null) return;
        panel.initialTheme = MatrixTheme.active();
        panel.select(MatrixSettings.current(), panel.initialTheme);
    }

    @Override
    public void disposeUIResources() {
        if (panel != null) panel.preview.stop();
        panel = null;
    }

    private static final class Panel extends JPanel {
        private final JCheckBox theme = new JBCheckBox("IDE theme and syntax");
        private final JCheckBox progress = new JBCheckBox("Progress bars");
        private final JCheckBox editor = new JBCheckBox("Editor rain");
        private final JCheckBox gutter = new JBCheckBox("Gutter rain");
        private final JCheckBox caret = new JBCheckBox("Caret scan");
        private final JCheckBox meter = new JBCheckBox("Status bar meter");
        private final JCheckBox reduced = new JBCheckBox("Reduce motion");
        private final JSlider density = new JSlider(10, 100);
        private final JLabel amount = new JBLabel();
        private final MatrixPreview preview = new MatrixPreview();
        private final JButton[] colors = new JButton[3];
        private final int[] accents = {MatrixOptions.MINT, 0x62DCFF, 0xFFC260};
        private int accent;
        private boolean initialTheme;

        Panel() {
            super(new BorderLayout());
            JPanel form = new JPanel(new BorderLayout(0, JBUI.scale(14)));
            add(form, BorderLayout.NORTH);
            form.add(preview, BorderLayout.NORTH);
            JPanel rows = new JPanel();
            rows.setLayout(new javax.swing.BoxLayout(rows, javax.swing.BoxLayout.Y_AXIS));
            form.add(rows, BorderLayout.CENTER);

            JPanel presets = row();
            presets.add(new JBLabel("Presets"));
            preset(presets, "Minimal", MatrixOptions.DEFAULT, false);
            preset(presets, "Focus", MatrixOptions.FOCUS, true);
            preset(presets, "Downpour", MatrixOptions.DOWNPOUR, true);
            rows.add(presets);
            JPanel switches = new JPanel(new GridLayout(3, 2, JBUI.scale(12), JBUI.scale(7)));
            switches.setBorder(JBUI.Borders.empty(12, 4));
            for (JCheckBox box : new JCheckBox[]{theme, progress, editor, gutter, caret, meter}) {
                switches.add(box);
                box.addActionListener(event -> updatePreview());
            }
            rows.add(switches);
            if (LafManager.getInstance().getAutodetect()) {
                theme.setEnabled(false);
                rows.add(new JBLabel("Manage the theme in Appearance while IDE sync with the OS is on."));
            }

            JPanel palette = row();
            palette.add(new JBLabel("Effect color"));
            String[] names = {"Mint", "Ice", "Amber"};
            for (int i = 0; i < names.length; i++) {
                int value = accents[i];
                JButton button = new JButton(names[i], new Swatch(value));
                button.addActionListener(event -> {
                    accent = value;
                    updatePreview();
                });
                colors[i] = button;
                palette.add(button);
            }
            rows.add(palette);

            JPanel intensity = new JPanel(new BorderLayout(JBUI.scale(10), 0));
            intensity.setBorder(JBUI.Borders.empty(8, 6));
            JLabel label = new JBLabel("Rain density");
            label.setLabelFor(density);
            intensity.add(label, BorderLayout.WEST);
            density.addChangeListener(event -> updatePreview());
            intensity.add(density, BorderLayout.CENTER);
            amount.setPreferredSize(JBUI.size(46, 22));
            intensity.add(amount, BorderLayout.EAST);
            rows.add(intensity);

            JPanel motion = row();
            reduced.addActionListener(event -> updatePreview());
            motion.add(reduced);
            var hint = new JBLabel("Freeze animation in the IDE and preview.");
            hint.setForeground(JBColor.GRAY);
            hint.setBorder(JBUI.Borders.emptyLeft(6));
            motion.add(hint);
            rows.add(motion);
        }

        private static JPanel row() {
            return new JPanel(new FlowLayout(FlowLayout.LEADING, JBUI.scale(6), JBUI.scale(3)));
        }

        private void preset(JPanel parent, String name, MatrixOptions options, boolean themed) {
            JButton button = new JButton(name);
            button.addActionListener(event -> select(options.withReducedMotion(reduced.isSelected()), themed));
            parent.add(button);
        }

        void select(MatrixOptions o, boolean themed) {
            theme.setSelected(theme.isEnabled() ? themed : initialTheme);
            editor.setSelected(o.editorRain());
            gutter.setSelected(o.gutterRain());
            progress.setSelected(o.progress());
            caret.setSelected(o.caretLine());
            meter.setSelected(o.meter());
            reduced.setSelected(o.reducedMotion());
            accent = o.accent();
            density.setValue(o.density());
            updatePreview();
        }

        MatrixOptions options() {
            return new MatrixOptions(progress.isSelected(), editor.isSelected(), gutter.isSelected(),
                    caret.isSelected(), meter.isSelected(), reduced.isSelected(), accent, density.getValue());
        }

        private void updatePreview() {
            for (int i = 0; i < colors.length; i++) {
                boolean active = accent == accents[i];
                colors[i].setIcon(new Swatch(accents[i], active));
                colors[i].getAccessibleContext().setAccessibleDescription(active ? "Selected" : "Select effect color");
            }
            amount.setText(density.getValue() + "%");
            density.setEnabled(editor.isSelected() || gutter.isSelected());
            preview.showOptions(options(), theme.isSelected());
        }
    }

    private record Swatch(int rgb, boolean selected) implements javax.swing.Icon {
        Swatch(int rgb) { this(rgb, false); }
        @Override public int getIconWidth() { return JBUI.scale(16); }
        @Override public int getIconHeight() { return getIconWidth(); }

        @Override
        public void paintIcon(java.awt.Component c, java.awt.Graphics g, int x, int y) {
            int d = getIconWidth();
            g.setColor(new Color(rgb));
            g.fillOval(x + 2, y + 2, d - 4, d - 4);
            if (selected) {
                g.setColor(c.getForeground());
                g.drawOval(x, y, d - 1, d - 1);
            }
        }
    }
}
