package com.blockmobileads.col.adapter.ui;

/** Aviso que se muestra una sola vez aunque la pantalla vuelva a observar el LiveData tras girar o volver. */
public final class UiEvent<T> {
    private final T content;
    private boolean handled;

    public UiEvent(T content) {
        this.content = content;
    }

    /** El contenido la primera vez; null las siguientes. */
    public T take() {
        if (handled) return null;
        handled = true;
        return content;
    }
}
