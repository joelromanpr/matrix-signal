package com.joelromanpr.intellij.matrix;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.startup.ProjectActivity;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import org.jetbrains.annotations.NotNull;

public final class MatrixStartup implements ProjectActivity {
    @Override
    public @NotNull Object execute(@NotNull Project project, @NotNull Continuation<? super Unit> continuation) {
        var app = ApplicationManager.getApplication();
        if (!app.isHeadlessEnvironment()) {
            app.invokeLater(() -> MatrixSettings.instance().start(), project.getDisposed());
        }
        return Unit.INSTANCE;
    }
}
