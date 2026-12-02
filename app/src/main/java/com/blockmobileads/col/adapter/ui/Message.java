package com.blockmobileads.col.adapter.ui;

import android.content.Context;

/** Texto de un aviso como recurso y argumentos, para resolverlo en el idioma activo al mostrarlo. */
public final class Message {
    public final int res;
    private final Object[] args;

    public Message(int res, Object... args) {
        this.res = res;
        this.args = args;
    }

    public String resolve(Context context) {
        return context.getString(res, args);
    }
}
