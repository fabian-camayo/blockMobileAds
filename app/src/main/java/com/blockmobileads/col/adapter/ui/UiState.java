package com.blockmobileads.col.adapter.ui;

/** Estado único de una pantalla: cargando, con datos, vacía o con error. */
public final class UiState<T> {
    public enum Status { LOADING, SUCCESS, EMPTY, ERROR }

    public final Status status;
    public final T data;
    /** Mensaje del error como recurso de texto; 0 si no hay error. */
    public final int messageRes;

    private UiState(Status status, T data, int messageRes) {
        this.status = status;
        this.data = data;
        this.messageRes = messageRes;
    }

    public static <T> UiState<T> loading() {
        return new UiState<>(Status.LOADING, null, 0);
    }

    public static <T> UiState<T> success(T data) {
        return new UiState<>(Status.SUCCESS, data, 0);
    }

    public static <T> UiState<T> empty() {
        return new UiState<>(Status.EMPTY, null, 0);
    }

    public static <T> UiState<T> error(int messageRes) {
        return new UiState<>(Status.ERROR, null, messageRes);
    }
}
