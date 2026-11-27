package com.example.view;

import java.awt.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Pruebas de filtros combinados, identidad de filas y conservación durante una recarga. */
public final class FiltrosListadoTest {
    private static void check(boolean ok, String label) { if (!ok) throw new AssertionError(label); }
    private static Component named(Container parent, String name) {
        for (Component c : parent.getComponents()) {
            if (name.equals(c.getName())) return c;
            if (c instanceof Container child) { Component found = named(child, name); if (found != null) return found; }
        }
        return null;
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            String[] entities = {"cliente", "vehiculo", "tarifa", "espacio", "metodo_pago", "usuario"};
            for (String entity : entities) {
                DefaultTableModel model = new DefaultTableModel(new Object[][]{{10,"Ángela [QA]"},{20,"Otro registro"}},new String[]{"ID","Nombre"});
                // Las columnas de estado tienen las mismas posiciones que los listados reales.
                while (model.getColumnCount() < 8) model.addColumn("Campo " + model.getColumnCount());
                model.setValueAt("VIGENTE",0,7); model.setValueAt("CADUCADA",1,7);
                model.setValueAt("Activo",0,2); model.setValueAt("Inactivo",1,2);
                JTable table = new JTable(model);
                JPanel filters = new FiltrosListado(table, entity);
                JTextField search = (JTextField) named(filters, "buscar-listado-" + entity);
                search.setText("ANGELA [QA]"); check(table.getRowCount() == 1, "Búsqueda literal y sin tildes: " + entity);
                search.setText("inexistente"); check(table.getRowCount() == 0, "Sin coincidencias: " + entity);
                search.setText(""); check(table.getRowCount() == 2, "Limpiar: " + entity);
                table.getRowSorter().toggleSortOrder(1); table.getRowSorter().toggleSortOrder(1);
                search.setText("Otro"); table.setRowSelectionInterval(0,0);
                check(((Number) model.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()),0)).intValue() == 20, "Identidad al filtrar y ordenar: " + entity);
            }
            DefaultTableModel spaces = new DefaultTableModel(new Object[][]{{901,"Carro","Libre"},{902,"Moto","Libre"},{903,"Carro","Ocupado"}},new String[]{"Número","Tipo","Estado"});
            JTable table = new JTable(spaces); JPanel root = new JPanel(new BorderLayout());
            JPanel filters = new FiltrosListado(table,"espacio"); root.add(filters,BorderLayout.NORTH); root.add(new JScrollPane(table));
            JTextField search = (JTextField) named(filters,"buscar-listado-espacio");
            JComboBox<?> state = (JComboBox<?>) named(filters,"filtrar-estado-espacio"), type = (JComboBox<?>) named(filters,"filtrar-tipo-espacio");
            state.setSelectedItem("Libre"); type.setSelectedItem("Carro");
            check(table.getRowCount() == 1, "Combinar tipo y estado");
            search.setText("903"); check(table.getRowCount() == 0, "Combinar texto, tipo y estado");
            state.setSelectedItem("Ocupado"); check(table.getRowCount() == 1, "Reevaluar combinación");
            table.putClientProperty("actualizacion.id",(java.util.function.IntSupplier)()->((Number)table.getValueAt(table.getSelectedRow(),0)).intValue());
            table.setRowSelectionInterval(0,0);
            JTextField draft = new JTextField("Edición pendiente"); root.add(draft,BorderLayout.SOUTH);
            AtomicInteger chosen = new AtomicInteger();
            table.getSelectionModel().addListSelectionListener(e->{if(table.getSelectedRow()>=0)chosen.set(((Number)table.getValueAt(table.getSelectedRow(),0)).intValue());});
            EstadoFormulario.conservar(root,()->{spaces.setRowCount(0);spaces.addRow(new Object[]{903,"Carro","Ocupado"});spaces.addRow(new Object[]{904,"Bicicleta","Libre"});draft.setText("");});
            check(search.getText().equals("903") && state.getSelectedItem().equals("Ocupado") && type.getSelectedItem().equals("Carro"),"Recarga conserva filtros");
            check(table.getSelectedRow()==0 && chosen.get()==903 && draft.getText().equals("Edición pendiente"),"Recarga conserva identidad y borrador");
            boolean bicycle=false;for(int n=0;n<type.getItemCount();n++)bicycle|=type.getItemAt(n).equals("Bicicleta");
            check(bicycle,"Filtro de tipo incorpora nuevos catálogos");
            spaces.setRowCount(0);check(type.getSelectedItem().equals("Carro")&&table.getRowCount()==0,"No sustituir un filtro sin resultados");
            DefaultTableModel payments = new DefaultTableModel(new Object[][]{{"Efectivo","","Activo"},{"Transferencia","","Inactivo"}},new String[]{"Nombre","Descripción","Estado"});
            JTable paymentTable = new JTable(payments);JPanel paymentFilters = new FiltrosListado(paymentTable,"metodo_pago");
            ((JComboBox<?>)named(paymentFilters,"filtrar-estado-metodo_pago")).setSelectedItem("Activo");
            check(paymentTable.getRowCount()==1&&paymentTable.getValueAt(0,0).equals("Efectivo"),"Activo no incluye Inactivo");
            JTable numeric = new JTable(new DefaultTableModel(new Object[][]{{10,25000.0},{2,3000.0}},new String[]{"ID","Precio"}));
            new FiltrosListado(numeric,"cliente");numeric.getRowSorter().toggleSortOrder(0);
            check(numeric.getValueAt(0,0).equals(2),"Orden numérico de identidades");
            numeric.getRowSorter().toggleSortOrder(1);
            check(numeric.getValueAt(0,1).equals(3000.0),"Orden numérico de importes");
            System.out.println("OK: seis buscadores, filtros combinados, texto literal, identidad, recargas y tipos nuevos.");
        });
    }
}
