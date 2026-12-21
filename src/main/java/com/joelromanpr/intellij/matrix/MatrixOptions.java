package com.joelromanpr.intellij.matrix;

/** Immutable settings shared between the UI, editor painters and status bar. */
record MatrixOptions(boolean progress, boolean editorRain, boolean gutterRain, boolean caretLine,
                     boolean meter, boolean reducedMotion, int accent, int density) {
    static final int MINT = 0x50F596;
    static final MatrixOptions DEFAULT = new MatrixOptions(true, false, false, false, true, false, MINT, 50);
    static final MatrixOptions FOCUS = new MatrixOptions(true, false, true, true, true, false, MINT, 35);
    static final MatrixOptions DOWNPOUR = new MatrixOptions(true, true, true, true, true, false, MINT, 90);

    MatrixOptions {
        density = Math.clamp(density, 10, 100);
        accent &= 0xFFFFFF;
    }

    MatrixOptions withReducedMotion(boolean value) {
        return new MatrixOptions(progress, editorRain, gutterRain, caretLine, meter, value, accent, density);
    }
}
