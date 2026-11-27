package com.example.view;

import java.awt.*;

/** Mantiene columnas adaptables y calcula la altura de cada fila por su contenido. */
final class RejillaFormulario extends GridLayout {
    RejillaFormulario(int columnas) { super(0, columnas, 12, 12); }

    @Override public Dimension preferredLayoutSize(Container parent) { return medir(parent, false); }
    @Override public Dimension minimumLayoutSize(Container parent) { return medir(parent, true); }

    private Dimension medir(Container parent, boolean minimo) {
        synchronized (parent.getTreeLock()) {
            Insets in = parent.getInsets();
            int columns = Math.max(1, getColumns()), width = 0, height = 0;
            int count = parent.getComponentCount();
            for (int start = 0; start < count; start += columns) {
                int rowHeight = 0;
                for (int i = start; i < Math.min(start + columns, count); i++) {
                    Component child = parent.getComponent(i);
                    Dimension size = minimo ? child.getMinimumSize() : child.getPreferredSize();
                    width = Math.max(width, size.width);
                    rowHeight = Math.max(rowHeight, size.height);
                }
                height += rowHeight + (start == 0 ? 0 : getVgap());
            }
            return new Dimension(in.left + in.right + columns * width + (columns - 1) * getHgap(), in.top + in.bottom + height);
        }
    }

    @Override public void layoutContainer(Container parent) {
        synchronized (parent.getTreeLock()) {
            Insets in = parent.getInsets();
            int columns = Math.max(1, getColumns()), count = parent.getComponentCount();
            int available = Math.max(0, parent.getWidth() - in.left - in.right - (columns - 1) * getHgap());
            int width = available / columns, y = in.top;
            for (int start = 0; start < count; start += columns) {
                int height = 0;
                for (int i = start; i < Math.min(start + columns, count); i++) height = Math.max(height, parent.getComponent(i).getPreferredSize().height);
                for (int i = start; i < Math.min(start + columns, count); i++) {
                    int col = i - start;
                    parent.getComponent(i).setBounds(in.left + col * (width + getHgap()), y, width, height);
                }
                y += height + getVgap();
            }
        }
    }
}
