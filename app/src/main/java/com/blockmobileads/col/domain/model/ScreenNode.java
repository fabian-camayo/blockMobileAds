package com.blockmobileads.col.domain.model;

/** Copia plana de un nodo de accesibilidad, sin tipos de Android. */
public final class ScreenNode {
    public final int parent;
    public final String text;
    public final String description;
    public final String viewId;
    public final boolean clickable;
    public final boolean scrollable;

    public ScreenNode(int parent, String text, String description, String viewId,
                      boolean clickable, boolean scrollable) {
        this.parent = parent;
        this.text = text;
        this.description = description;
        this.viewId = viewId;
        this.clickable = clickable;
        this.scrollable = scrollable;
    }
}
