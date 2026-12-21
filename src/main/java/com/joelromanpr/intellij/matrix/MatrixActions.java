package com.joelromanpr.intellij.matrix;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.ToggleAction;
import com.intellij.openapi.options.ShowSettingsUtil;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

public final class MatrixActions {
    private MatrixActions() {}

    static void open(Project project) {
        ShowSettingsUtil.getInstance().showSettingsDialog(project, MatrixConfigurable.class);
    }

    public static final class Settings extends DumbAwareAction {
        @Override
        public void actionPerformed(@NotNull AnActionEvent event) {
            open(event.getProject());
        }
    }

    public static final class Motion extends ToggleAction implements DumbAware {
        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() {
            return ActionUpdateThread.BGT;
        }

        @Override
        public boolean isSelected(@NotNull AnActionEvent event) {
            return MatrixSettings.current().reducedMotion();
        }

        @Override
        public void setSelected(@NotNull AnActionEvent event, boolean selected) {
            MatrixSettings.instance().update(MatrixSettings.current().withReducedMotion(selected));
        }
    }
}
