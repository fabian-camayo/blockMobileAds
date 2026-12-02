package com.blockmobileads.col.domain.model;

public final class ScreenAction {
    public enum Type { NONE, CLICK, SCROLL, SWIPE }

    public static final ScreenAction NONE = new ScreenAction(Type.NONE, -1, null);

    public final Type type;
    public final int nodeIndex;
    /** Identifica el rótulo que provocó la acción para no repetirla sobre él. */
    public final String labelKey;

    public ScreenAction(Type type, int nodeIndex, String labelKey) {
        this.type = type;
        this.nodeIndex = nodeIndex;
        this.labelKey = labelKey;
    }
}
