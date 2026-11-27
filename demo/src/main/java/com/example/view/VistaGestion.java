package com.example.view;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Distribución común para formularios y listados, sin acceso a datos. */
public abstract class VistaGestion extends JPanel implements Scrollable {
    private final List<JPanel> rejillas = new ArrayList<>();
    private final List<Integer> columnasAmplias = new ArrayList<>();

    protected VistaGestion() {
        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        setBackground(TemaVisual.FONDO);
    }

    protected JPanel rejilla(int columnas) {
        JPanel panel = new JPanel(new RejillaFormulario(columnas));
        panel.setOpaque(false);
        rejillas.add(panel);
        columnasAmplias.add(columnas);
        return panel;
    }

    protected JPanel acciones(JButton... botones) {
        JPanel panel = rejilla(botones.length);
        panel.putClientProperty("acciones", true);
        for (JButton boton : botones) panel.add(boton);
        return panel;
    }

    protected JPanel listado(String titulo, JTable tabla, int... anchos) {
        JPanel panel = TemaVisual.tarjeta();
        panel.add(TemaVisual.titulo(titulo), BorderLayout.NORTH);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }
        JScrollPane scroll = new DesplazamientoAnidado(tabla);
        scroll.setPreferredSize(new Dimension(600, 240));
        panel.add(scroll, BorderLayout.CENTER);
        JLabel estado = new JLabel();
        estado.setForeground(new Color(0x526174));
        Runnable actualizar = () -> {
            int filas = tabla.getRowCount();
            int total=tabla.getModel().getRowCount();
            estado.setText(filas==0&&total>0?"Sin coincidencias para la búsqueda actual.":filas == 0 ? "<html>Sin datos para mostrar. Si esperabas registros, revisa la conexión.</html>"
                    : filas<total?filas+" de "+total+" registros en el listado":filas + (filas == 1 ? " registro en el listado" : " registros en el listado"));
        };
        tabla.getModel().addTableModelListener(e -> actualizar.run());
        if(tabla.getRowSorter()!=null)tabla.getRowSorter().addRowSorterListener(e->actualizar.run());
        actualizar.run();
        panel.add(estado, BorderLayout.SOUTH);
        return panel;
    }

    protected JPanel listadoResponsable(String titulo,JTable tabla,String entidad,java.util.function.IntSupplier id,int... anchos) {
        tabla.putClientProperty("actualizacion.id",id);
        FiltrosListado filtros = java.util.Set.of("cliente", "vehiculo", "tarifa", "espacio", "metodo_pago", "usuario").contains(entidad)
                ? new FiltrosListado(tabla, entidad) : null;
        JPanel panel=listado(titulo,tabla,anchos);
        if (filtros != null) {
            JPanel cabecera = new JPanel(new BorderLayout(0, 12));
            cabecera.setOpaque(false);
            cabecera.add(TemaVisual.titulo(titulo), BorderLayout.NORTH);
            cabecera.add(filtros, BorderLayout.CENTER);
            panel.add(cabecera, BorderLayout.NORTH);
        }
        JPanel pie=new JPanel(new BorderLayout(0,8));pie.setOpaque(false);
        Component resumen=((BorderLayout)panel.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        pie.add(resumen,BorderLayout.NORTH);
        pie.add(new ResponsableRegistroPanel(tabla,entidad,id),BorderLayout.CENTER);
        panel.add(pie,BorderLayout.SOUTH);return panel;
    }

    @Override public void setBounds(int x, int y, int ancho, int alto) {
        boolean cambio = false;
        if (rejillas != null) {
            for (int i = 0; i < rejillas.size(); i++) {
                JPanel panel = rejillas.get(i);
                GridLayout layout = (GridLayout) panel.getLayout();
                int columnas = ancho < 650
                        ? (Boolean.TRUE.equals(panel.getClientProperty("acciones")) ? 2 : 1)
                        : columnasAmplias.get(i);
                if (layout.getColumns() != columnas) {
                    layout.setColumns(columnas);
                    panel.invalidate();
                    for (Container padre = panel.getParent(); padre != null; padre = padre.getParent()) {
                        padre.invalidate();
                        if (padre == this) break;
                    }
                    cambio = true;
                }
            }
        }
        super.setBounds(x, y, ancho, alto);
        if (cambio) revalidate();
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int eje, int direccion) { return 20; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int eje, int direccion) { return Math.max(20, r.height - 20); }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
