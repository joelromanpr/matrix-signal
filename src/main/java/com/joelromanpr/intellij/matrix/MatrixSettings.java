package com.joelromanpr.intellij.matrix;

import com.intellij.ide.ui.LafManagerListener;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.RoamingType;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.messages.Topic;

import javax.swing.SwingUtilities;

@Service(Service.Level.APP)
@State(name = "MatrixSignal", storages = @Storage(value = "matrixSignal.xml", roamingType = RoamingType.DISABLED))
public final class MatrixSettings implements PersistentStateComponent<MatrixSettings.Data>, Disposable {
    static final Topic<Runnable> CHANGED = Topic.create("Matrix effect settings", Runnable.class);

    public static final class Data {
        public boolean progress = MatrixOptions.DEFAULT.progress();
        public boolean editorRain = MatrixOptions.DEFAULT.editorRain();
        public boolean gutterRain = MatrixOptions.DEFAULT.gutterRain();
        public boolean caretLine = MatrixOptions.DEFAULT.caretLine();
        public boolean meter = MatrixOptions.DEFAULT.meter();
        public boolean reducedMotion = MatrixOptions.DEFAULT.reducedMotion();
        public int accent = MatrixOptions.DEFAULT.accent();
        public int density = MatrixOptions.DEFAULT.density();
        public String previousTheme;
        public String previousScheme;
    }

    private volatile MatrixOptions options = MatrixOptions.DEFAULT;
    private volatile String previousTheme;
    private volatile String previousScheme;
    private MatrixEditors editors;

    static MatrixSettings instance() {
        return ApplicationManager.getApplication().getService(MatrixSettings.class);
    }

    static MatrixOptions current() {
        return instance().options;
    }

    @Override
    public Data getState() {
        MatrixOptions snapshot = options;
        Data data = new Data();
        data.progress = snapshot.progress();
        data.editorRain = snapshot.editorRain();
        data.gutterRain = snapshot.gutterRain();
        data.caretLine = snapshot.caretLine();
        data.meter = snapshot.meter();
        data.reducedMotion = snapshot.reducedMotion();
        data.accent = snapshot.accent();
        data.density = snapshot.density();
        data.previousTheme = previousTheme;
        data.previousScheme = previousScheme;
        return data;
    }

    @Override
    public void loadState(Data data) {
        options = new MatrixOptions(data.progress, data.editorRain, data.gutterRain, data.caretLine,
                data.meter, data.reducedMotion, data.accent, data.density);
        previousTheme = data.previousTheme;
        previousScheme = data.previousScheme;
    }

    // One application service owns the UI delegates and editor listeners across all open projects.
    void start() {
        if (editors != null) return;
        editors = new MatrixEditors(this);
        ApplicationManager.getApplication().getMessageBus().connect(this)
                .subscribe(LafManagerListener.TOPIC, manager -> MatrixProgressBarUI.sync(options.progress()));
        MatrixProgressBarUI.sync(options.progress());
    }

    void update(MatrixOptions next) {
        MatrixOptions previous = options;
        if (previous.equals(next)) return;
        options = next;
        if (editors == null) {
            start();
        } else {
            MatrixProgressBarUI.settingsChanged(previous, next);
            editors.refresh();
        }
        ApplicationManager.getApplication().getMessageBus().syncPublisher(CHANGED).run();
    }

    void switchTheme(boolean enabled) {
        if (enabled == MatrixTheme.active()) return;
        if (enabled) {
            previousTheme = MatrixTheme.currentId();
            previousScheme = MatrixTheme.currentScheme();
            MatrixTheme.activate();
        } else {
            MatrixTheme.restore(previousTheme, previousScheme);
            previousTheme = previousScheme = null;
        }
    }

    @Override
    public void dispose() {
        if (editors == null) return;
        Runnable reset = () -> MatrixProgressBarUI.sync(false);
        if (SwingUtilities.isEventDispatchThread()) reset.run();
        else ApplicationManager.getApplication().invokeAndWait(reset);
    }
}
