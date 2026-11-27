package com.example.view;

import java.awt.*;
import javax.swing.*;

/** Los controles de una línea no se estiran cuando comparten fila con campos compuestos. */
public final class AlturaCamposTest {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            TemaVisual.instalar();
            JPanel grid = new JPanel(new RejillaFormulario(2));
            JTextField plate = new JTextField();
            JPanel shortField = TemaVisual.campo("Placa",plate);
            JPanel composite = new JPanel(new BorderLayout(0,12));
            composite.add(TemaVisual.campo("Buscar",new JTextField()),BorderLayout.NORTH);
            composite.add(TemaVisual.campo("Cliente",new JComboBox<>(new String[]{"Cliente"})),BorderLayout.CENTER);
            JTextField next = new JTextField();JComboBox<String> color = new JComboBox<>(new String[]{"Azul"});
            grid.add(shortField);grid.add(composite);grid.add(TemaVisual.campo("Otro dato",next));grid.add(TemaVisual.campo("Color",color));
            for(int width:new int[]{1100,550}) {
                ((RejillaFormulario)grid.getLayout()).setColumns(width<650?1:2);
                grid.setSize(width,grid.getPreferredSize().height);layout(grid);
                if(plate.getHeight()!=plate.getPreferredSize().height||next.getHeight()!=next.getPreferredSize().height||color.getHeight()!=color.getPreferredSize().height)throw new AssertionError("Control de una línea estirado");
                if(next.getParent().getParent().getHeight()>=composite.getHeight())throw new AssertionError("Todas las filas heredaron la altura del campo compuesto");
                for(Component c:grid.getComponents())if(c.getY()+c.getHeight()>grid.getHeight())throw new AssertionError("Campo fuera de la rejilla");
            }
            System.out.println("OK: altura natural de campos y filas en una y dos columnas.");
        });
    }
    private static void layout(Container parent) {parent.doLayout();for(Component c:parent.getComponents())if(c instanceof Container child)layout(child);}
}
