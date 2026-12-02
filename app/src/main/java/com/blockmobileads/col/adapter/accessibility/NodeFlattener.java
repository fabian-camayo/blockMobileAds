package com.blockmobileads.col.adapter.accessibility;

import android.view.accessibility.AccessibilityNodeInfo;

import com.blockmobileads.col.domain.model.ScreenNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Copia el árbol de accesibilidad a una lista plana (recorrido en anchura) que el dominio puede leer. */
final class NodeFlattener {

    static final class Result {
        final List<ScreenNode> nodes = new ArrayList<>();
        /** Mismo índice que {@link #nodes}: el nodo real sobre el que actuar. */
        final List<AccessibilityNodeInfo> refs = new ArrayList<>();
    }

    private NodeFlattener() {
    }

    static Result flatten(AccessibilityNodeInfo root, int maxNodes) {
        Result result = new Result();
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        ArrayDeque<Integer> parents = new ArrayDeque<>();
        queue.add(root);
        parents.add(-1);
        while (!queue.isEmpty() && result.nodes.size() < maxNodes) {
            AccessibilityNodeInfo node = queue.poll();
            int parent = parents.poll();
            int index = result.nodes.size();
            // Un nodo fuera de pantalla conserva su sitio en el árbol pero no aporta texto: no puede disparar.
            boolean visible = node.isVisibleToUser();
            result.nodes.add(new ScreenNode(parent,
                    visible ? text(node.getText()) : null,
                    visible ? text(node.getContentDescription()) : null,
                    node.getViewIdResourceName(),
                    node.isClickable(),
                    node.isScrollable()));
            result.refs.add(node);
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child == null) continue;
                queue.add(child);
                parents.add(index);
            }
        }
        return result;
    }

    private static String text(CharSequence cs) {
        return cs == null ? null : cs.toString();
    }
}
