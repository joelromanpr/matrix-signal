package com.joelromanpr.intellij.matrix;

import com.intellij.ide.actions.QuickChangeLookAndFeel;
import com.intellij.ide.ui.LafManager;
import com.intellij.ide.ui.laf.UIThemeLookAndFeelInfo;
import com.intellij.openapi.editor.colors.EditorColorsManager;
import kotlin.sequences.SequencesKt;

/** Read the actual selection so a later change in Appearance always takes precedence. */
final class MatrixTheme {
    static final String ID = "com.joelromanpr.intellij.matrix";

    private MatrixTheme() {}

    static String currentId() {
        var current = LafManager.getInstance().getCurrentUIThemeLookAndFeel();
        return current == null ? null : current.getId();
    }

    static String currentScheme() {
        return EditorColorsManager.getInstance().getGlobalScheme().getName();
    }

    static boolean active() {
        return ID.equals(currentId());
    }

    private static UIThemeLookAndFeelInfo installed(String id) {
        return SequencesKt.firstOrNull(LafManager.getInstance().getInstalledThemes(), t -> id.equals(t.getId()));
    }

    static void activate() {
        var manager = LafManager.getInstance();
        var target = installed(ID);
        if (target != null) QuickChangeLookAndFeel.switchLafAndUpdateUI(manager, target, false);
    }

    static void restore(String theme, String scheme) {
        var manager = LafManager.getInstance();
        var previous = theme == null ? null : installed(theme);
        boolean restoreScheme = currentScheme().endsWith("Matrix Signal");
        QuickChangeLookAndFeel.switchLafAndUpdateUI(manager,
                previous == null ? manager.getDefaultDarkLaf() : previous, false);
        if (restoreScheme && scheme != null) {
            var colors = EditorColorsManager.getInstance();
            var prior = colors.getScheme(scheme);
            if (prior != null) colors.setGlobalScheme(prior);
        }
    }
}
