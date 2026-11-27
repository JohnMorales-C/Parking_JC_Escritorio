package com.example.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/** Filtros de consulta: conservan el modelo y sus identidades para editar y auditar. */
final class FiltrosListado extends JPanel {
    private final JTextField buscar = new JTextField();
    private final JComboBox<String> estado;
    private final JComboBox<String> tipo;
    private final JTable tabla;
    private final TableRowSorter<TableModel> sorter;
    private final int columnaEstado;
    private boolean actualizandoTipos;

    FiltrosListado(JTable tabla, String entidad) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        this.tabla = tabla;
        buscar.setName("buscar-listado-" + entidad);
        buscar.putClientProperty("JTextField.placeholderText", switch (entidad) {
            case "cliente" -> "Nombre, documento, teléfono o correo…";
            case "vehiculo" -> "Placa, propietario, tipo, marca o color…";
            case "tarifa" -> "Código, año, modalidad o precio…";
            case "espacio" -> "Número, tipo o estado…";
            case "metodo_pago" -> "Nombre, descripción o estado…";
            default -> "Nombre, usuario, rol o acceso…";
        });
        add(TemaVisual.campo("Buscar en el listado", buscar), BorderLayout.NORTH);
        columnaEstado = switch (entidad) {
            case "tarifa" -> 7;
            case "espacio", "metodo_pago" -> 2;
            default -> -1;
        };
        estado = columnaEstado < 0 ? null : new JComboBox<>(switch (entidad) {
            case "tarifa" -> new String[]{"Todas", "VIGENTE", "CADUCADA"};
            case "espacio" -> new String[]{"Todos", "Libre", "Ocupado", "Mantenimiento"};
            default -> new String[]{"Todos", "Activo", "Inactivo"};
        });
        tipo = "espacio".equals(entidad) ? new JComboBox<>(new String[]{"Todos"}) : null;
        if (estado != null) {
            JPanel opciones = new JPanel(new GridLayout(1, tipo == null ? 1 : 2, 12, 0));
            opciones.setOpaque(false);
            estado.setName("filtrar-estado-" + entidad);
            opciones.add(TemaVisual.campo("tarifa".equals(entidad) ? "Vigencia" : "Estado", estado));
            if (tipo != null) {
                tipo.setName("filtrar-tipo-espacio");
                opciones.add(TemaVisual.campo("Tipo de vehículo", tipo));
            }
            add(opciones, BorderLayout.CENTER);
        }
        sorter = new TableRowSorter<>(tabla.getModel());
        sorter.setSortsOnUpdates(true);
        for (int i = 0; i < tabla.getModel().getColumnCount(); i++) {
            sorter.setComparator(i, (a, b) -> a instanceof Number x && b instanceof Number y
                    ? new java.math.BigDecimal(x.toString()).compareTo(new java.math.BigDecimal(y.toString()))
                    : normalizar(a).compareTo(normalizar(b)));
        }
        tabla.setRowSorter(sorter);
        buscar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { aplicar(); }
            public void removeUpdate(DocumentEvent e) { aplicar(); }
            public void changedUpdate(DocumentEvent e) { aplicar(); }
        });
        if (estado != null) estado.addActionListener(e -> aplicar());
        if (tipo != null) {
            tipo.addActionListener(e -> { if (!actualizandoTipos) aplicar(); });
            tabla.getModel().addTableModelListener(e -> actualizarTipos());
            actualizarTipos();
        }
        aplicar();
    }

    private static String normalizar(Object valor) {
        return Normalizer.normalize(valor == null ? "" : valor.toString(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).trim();
    }

    private void aplicar() {
        String texto = normalizar(buscar.getText());
        String estadoElegido = estado != null && estado.getSelectedIndex() > 0 ? normalizar(estado.getSelectedItem()) : "";
        String tipoElegido = tipo != null && tipo.getSelectedIndex() > 0 ? normalizar(tipo.getSelectedItem()) : "";
        sorter.setRowFilter(new RowFilter<>() {
            @Override public boolean include(Entry<? extends TableModel, ? extends Integer> row) {
                if (!estadoElegido.isEmpty() && !normalizar(row.getValue(columnaEstado)).equals(estadoElegido)) return false;
                if (!tipoElegido.isEmpty() && !normalizar(row.getValue(1)).equals(tipoElegido)) return false;
                if (texto.isEmpty()) return true;
                for (int i = 0; i < row.getValueCount(); i++) {
                    if (normalizar(row.getValue(i)).contains(texto)) return true;
                }
                return false;
            }
        });
    }

    private void actualizarTipos() {
        String elegido = (String) tipo.getSelectedItem();
        TreeSet<String> valores = new TreeSet<>();
        for (int row = 0; row < tabla.getModel().getRowCount(); row++) {
            Object value = tabla.getModel().getValueAt(row, 1);
            if (value != null && !value.toString().isBlank()) valores.add(value.toString());
        }
        // Un filtro que queda sin resultados sigue siendo un filtro, no se sustituye por otro.
        if (elegido != null && !"Todos".equals(elegido)) valores.add(elegido);
        List<String> opciones = new ArrayList<>();
        opciones.add("Todos"); opciones.addAll(valores);
        List<String> anteriores = new ArrayList<>();
        for (int i = 0; i < tipo.getItemCount(); i++) anteriores.add(tipo.getItemAt(i));
        if (anteriores.equals(opciones)) return;
        actualizandoTipos = true;
        try {
            tipo.setModel(new DefaultComboBoxModel<>(opciones.toArray(String[]::new)));
            tipo.setSelectedItem(elegido == null ? "Todos" : elegido);
        } finally { actualizandoTipos = false; }
    }
}
