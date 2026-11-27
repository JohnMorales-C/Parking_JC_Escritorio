package com.example.view;

import com.example.controller.ClienteController;
import com.example.controller.VehiculoController;

import com.example.model.*;

import com.example.service.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.text.Normalizer;
import java.util.Locale;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import java.util.List;

/**
 * VehiculoView - Vista para gestión de vehículos.
 */
public class VehiculoView extends VistaGestion {

    private JTextField txtPlaca;

    private JComboBox<ClienteWrapper> comboCliente;
    private JTextField txtBuscarCliente;
    private JLabel resumenClientes;
    private List<ClienteWrapper> clientesDisponibles = List.of();
    private JComboBox<TipoVehiculoWrapper> comboTipo;
    private JComboBox<MarcaWrapper> comboMarca;
    private JComboBox<ColorWrapper> comboColor;
    private JComboBox<EstadoVehiculoWrapper> comboEstado;
    private JTextField txtOtraMarca;
    private JTextField txtOtroColor;
    private JPanel otraMarcaPanel;
    private JPanel otroColorPanel;

    private JButton btnGuardar;
    private JButton btnLimpiar;
    private JButton btnActualizar;
    private JButton btnEliminar;
    private JButton btnRecargar;

    private JTable tablaVehiculos;
    private DefaultTableModel modeloTabla;

    private VehiculoController controller;

    private ClienteController clienteController;

    private TipoVehiculoService tipoService;
    private MarcaService marcaService;
    private ColorService colorService;
    private EstadoVehiculoService estadoService;

    private int vehiculoSeleccionado = -1;
    private List<Vehiculo> vehiculos = List.of();

    public VehiculoView() {
        this(new VehiculoController(), new ClienteController(), new TipoVehiculoService(),
                new MarcaService(), new ColorService(), new EstadoVehiculoService());
    }

    VehiculoView(VehiculoController controller, ClienteController clienteController,
                 TipoVehiculoService tipoService, MarcaService marcaService,
                 ColorService colorService, EstadoVehiculoService estadoService) {
        this.controller = controller;
        this.clienteController = clienteController;
        this.tipoService = tipoService;
        this.marcaService = marcaService;
        this.colorService = colorService;
        this.estadoService = estadoService;

        add(crearFormulario(), BorderLayout.NORTH);

        add(crearTabla(), BorderLayout.CENTER);

        cargarVehiculos();
    }

    private JPanel crearFormulario() {
        JPanel panel = TemaVisual.tarjeta();
        panel.add(TemaVisual.titulo("Registrar / actualizar vehículo"), BorderLayout.NORTH);
        JPanel campos = rejilla(2);
        txtPlaca = new JTextField();
        comboCliente = new JComboBox<>();
        txtBuscarCliente = new JTextField();
        txtBuscarCliente.setName("buscar-cliente");
        txtBuscarCliente.putClientProperty("JTextField.placeholderText", "Nombre o documento");
        txtBuscarCliente.getAccessibleContext().setAccessibleName("Buscar cliente por nombre o documento");
        resumenClientes = new JLabel();
        resumenClientes.setName("resultados-clientes");
        txtBuscarCliente.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrarClientes(); }
            public void removeUpdate(DocumentEvent e) { filtrarClientes(); }
            public void changedUpdate(DocumentEvent e) { filtrarClientes(); }
        });
        comboTipo = new JComboBox<>();
        comboMarca = new JComboBox<>();
        comboColor = new JComboBox<>();
        comboEstado = new JComboBox<>();
        txtOtraMarca = new JTextField();
        txtOtraMarca.setName("otra-marca");
        txtOtroColor = new JTextField();
        txtOtroColor.setName("otro-color");
        cargarClientes();
        cargarTipos();
        cargarMarcas();
        cargarColores();
        cargarEstados();
        JPanel seleccionCliente = new JPanel(new BorderLayout(0, 12));
        seleccionCliente.setOpaque(false);
        JPanel filtroCliente=new JPanel(new BorderLayout(0,5));filtroCliente.setOpaque(false);
        filtroCliente.add(txtBuscarCliente,BorderLayout.CENTER);filtroCliente.add(resumenClientes,BorderLayout.SOUTH);
        seleccionCliente.add(TemaVisual.campo("Buscar cliente por nombre o documento",filtroCliente),BorderLayout.NORTH);
        seleccionCliente.add(TemaVisual.campo("Cliente (nombre y documento)",comboCliente),BorderLayout.CENTER);
        JPanel marcaControl = new JPanel(new BorderLayout(0, 5));
        marcaControl.setOpaque(false);
        marcaControl.add(comboMarca, BorderLayout.NORTH);
        otraMarcaPanel = TemaVisual.campo("Especifica la marca (máximo 50 caracteres)", txtOtraMarca);
        marcaControl.add(otraMarcaPanel, BorderLayout.CENTER);
        JPanel colorControl = new JPanel(new BorderLayout(0, 5));
        colorControl.setOpaque(false);
        colorControl.add(comboColor, BorderLayout.NORTH);
        otroColorPanel = TemaVisual.campo("Especifica el color (máximo 50 caracteres)", txtOtroColor);
        colorControl.add(otroColorPanel, BorderLayout.CENTER);
        comboMarca.addActionListener(e -> mostrarOtrosCatalogos());
        comboColor.addActionListener(e -> mostrarOtrosCatalogos());
        mostrarOtrosCatalogos();
        campos.add(TemaVisual.campo("Placa", txtPlaca));
        campos.add(TemaVisual.campo("Color", colorControl));
        campos.add(TemaVisual.campo("Tipo de vehículo", comboTipo));
        campos.add(seleccionCliente);
        campos.add(TemaVisual.campo("Marca", marcaControl));
        campos.add(TemaVisual.campo("Estado", comboEstado));
        btnGuardar = new JButton("Guardar");
        btnLimpiar = new JButton("Limpiar");
        btnActualizar = new JButton("Actualizar");
        btnEliminar = new JButton("Eliminar");
        btnRecargar = new JButton("Recargar");
        btnRecargar.setToolTipText("Actualizar las listas de clientes, tipos, marcas, colores y estados");
        TemaVisual.accionPrincipal(btnGuardar);
        TemaVisual.accionDestructiva(btnEliminar);
        btnGuardar.addActionListener(e -> guardarVehiculo());
        btnLimpiar.addActionListener(e -> limpiar());
        btnActualizar.addActionListener(e -> actualizarVehiculo());
        btnEliminar.addActionListener(e -> {
            try { eliminarVehiculo(); }
            catch(RuntimeException error) { JOptionPane.showMessageDialog(this,error.getMessage(),"No se pudo eliminar",JOptionPane.WARNING_MESSAGE); }
        });
        btnRecargar.addActionListener(e -> { try { refrescarCombos(); } catch(RuntimeException error) { JOptionPane.showMessageDialog(this,error.getMessage()); } });
        panel.add(campos, BorderLayout.CENTER);
        panel.add(acciones(btnGuardar, btnLimpiar, btnActualizar, btnEliminar, btnRecargar), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearTabla() {

        modeloTabla = TemaVisual.modeloConsulta(
                new String[]{
                        "ID",
                        "Placa",
                        "Cliente",
                        "Tipo",
                        "Marca",
                        "Color",
                        "Estado"
                },
                0
        );

        tablaVehiculos = new JTable(modeloTabla);

        tablaVehiculos.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        tablaVehiculos.getSelectionModel().addListSelectionListener(e -> {
            if(e.getValueIsAdjusting()) return;
            int fila=tablaVehiculos.getSelectedRow();
            if(fila<0) { vehiculoSeleccionado=-1; estadoRegistroNuevo(); return; }
            Vehiculo v=vehiculos.get(tablaVehiculos.convertRowIndexToModel(fila));
            vehiculoSeleccionado=v.getIdVehiculo(); txtPlaca.setText(v.getPlaca());
            txtBuscarCliente.setText("");
            seleccionar(comboCliente,v.getIdCliente()); seleccionar(comboTipo,v.getIdTipo());
            seleccionar(comboMarca,v.getIdMarca()); seleccionar(comboColor,v.getIdColor()); seleccionar(comboEstado,v.getIdEstado());
            comboEstado.setEnabled(true);
            comboEstado.setToolTipText("Puedes cambiar el estado al actualizar el vehículo.");
        });
        return listadoResponsable("Vehículos registrados",tablaVehiculos,"vehiculo",()->((Number)tablaVehiculos.getModel().getValueAt(tablaVehiculos.convertRowIndexToModel(tablaVehiculos.getSelectedRow()),0)).intValue(), 60, 100, 180, 110, 110, 110, 110);
    }

    private void guardarVehiculo() {

        try {

            if (comboCliente.getSelectedItem()==null || comboTipo.getSelectedItem()==null
                    || comboMarca.getSelectedItem()==null || comboColor.getSelectedItem()==null || comboEstado.getSelectedItem()==null) {
                JOptionPane.showMessageDialog(this,"Selecciona todos los datos del vehículo. Recarga las opciones si falta alguna.");
                return;
            }
            Vehiculo v = new Vehiculo();

            v.setPlaca(txtPlaca.getText());

            v.setIdCliente(
                    ((ClienteWrapper)
                            comboCliente.getSelectedItem()).getId()
            );

            v.setIdTipo(
                    ((TipoVehiculoWrapper)
                            comboTipo.getSelectedItem()).getId()
            );

            v.setIdMarca(
                    ((MarcaWrapper)
                            comboMarca.getSelectedItem()).getId()
            );

            v.setIdColor(
                    ((ColorWrapper)
                            comboColor.getSelectedItem()).getId()
            );

            v.setIdEstado(
                    ((EstadoVehiculoWrapper)
                            comboEstado.getSelectedItem()).getId()
            );

            completarOtrosCatalogos(v);
            boolean ok = controller.crearVehiculo(v);

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Vehículo registrado correctamente"
                );

                recargarMarcasColores();
                limpiar();

                cargarVehiculos();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Error al registrar vehículo"
                );
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + e.getMessage()
            );
        }
    }

    private void actualizarVehiculo() {

        if (vehiculoSeleccionado == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un vehículo"
            );

            return;
        }

        try {

            if (comboCliente.getSelectedItem()==null || comboTipo.getSelectedItem()==null
                    || comboMarca.getSelectedItem()==null || comboColor.getSelectedItem()==null || comboEstado.getSelectedItem()==null) {
                JOptionPane.showMessageDialog(this,"Selecciona todos los datos del vehículo. Recarga las opciones si falta alguna.");
                return;
            }
            Vehiculo v = new Vehiculo();

            v.setIdVehiculo(vehiculoSeleccionado);

            v.setPlaca(txtPlaca.getText());

            v.setIdCliente(
                    ((ClienteWrapper)
                            comboCliente.getSelectedItem()).getId()
            );

            v.setIdTipo(
                    ((TipoVehiculoWrapper)
                            comboTipo.getSelectedItem()).getId()
            );

            v.setIdMarca(
                    ((MarcaWrapper)
                            comboMarca.getSelectedItem()).getId()
            );

            v.setIdColor(
                    ((ColorWrapper)
                            comboColor.getSelectedItem()).getId()
            );

            v.setIdEstado(
                    ((EstadoVehiculoWrapper)
                            comboEstado.getSelectedItem()).getId()
            );

            completarOtrosCatalogos(v);
            boolean ok = controller.actualizarVehiculo(v);

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Vehículo actualizado correctamente"
                );

                recargarMarcasColores();
                limpiar();

                cargarVehiculos();
            } else { JOptionPane.showMessageDialog(this,"No se completó la operación. Recarga el listado y vuelve a intentarlo."); }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + e.getMessage()
            );
        }
    }

    private void eliminarVehiculo() {

        if (vehiculoSeleccionado == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un vehículo"
            );

            return;
        }

        int op = JOptionPane.showConfirmDialog(
                this,
                "¿Eliminar vehículo?",
                "Confirmar",
                JOptionPane.YES_NO_OPTION
        );

        if (op == JOptionPane.YES_OPTION) {

            boolean ok =
                    controller.eliminarVehiculo(vehiculoSeleccionado);

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Vehículo eliminado correctamente"
                );

                limpiar();

                cargarVehiculos();
            } else { JOptionPane.showMessageDialog(this,"No se completó la operación. Recarga el listado y vuelve a intentarlo."); }
        }
    }

    private void cargarVehiculos() {

        modeloTabla.setRowCount(0);

        List<Vehiculo> lista = controller.listarVehiculos();
        vehiculos = lista;

        for (Vehiculo v : lista) {

            Object[] fila = {
                    v.getIdVehiculo(),
                    v.getPlaca(),
                    v.getCliente(),
                    v.getTipo(),
                    v.getMarca(),
                    v.getColor(),
                    v.getEstado()
            };

            modeloTabla.addRow(fila);
        }
    }

    private static boolean esOtro(Object option) {
        return option != null && (option.toString().trim().equalsIgnoreCase("Otra")
                || option.toString().trim().equalsIgnoreCase("Otro"));
    }

    private void mostrarOtrosCatalogos() {
        boolean marca = esOtro(comboMarca.getSelectedItem());
        boolean color = esOtro(comboColor.getSelectedItem());
        otraMarcaPanel.setVisible(marca);
        otroColorPanel.setVisible(color);
        txtOtraMarca.setEnabled(marca);
        txtOtroColor.setEnabled(color);
        if (!marca) txtOtraMarca.setText("");
        if (!color) txtOtroColor.setText("");
        revalidate();
        repaint();
    }

    private String textoOtro(JTextField field, String label, boolean required) {
        if (!required) return null;
        String text = field.getText().strip().replaceAll("\\s+", " ");
        if (text.isEmpty() || text.length() > 50 || esOtro(text))
            throw new IllegalArgumentException("Especifica " + label + " de 1 a 50 caracteres.");
        return text;
    }

    private void completarOtrosCatalogos(Vehiculo vehiculo) {
        vehiculo.setOtraMarca(textoOtro(txtOtraMarca, "una marca", esOtro(comboMarca.getSelectedItem())));
        vehiculo.setOtroColor(textoOtro(txtOtroColor, "un color", esOtro(comboColor.getSelectedItem())));
    }

    private void recargarMarcasColores() {
        comboMarca.removeAllItems();
        comboColor.removeAllItems();
        cargarMarcas();
        cargarColores();
    }

    private void cargarClientes() {
        clientesDisponibles = clienteController.listarClientes().stream()
                .map(c -> new ClienteWrapper(c.getIdCliente(), c.getNombre(), c.getDocumento()))
                .toList();
        filtrarClientes();
    }

    private static String normalizarCliente(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.forLanguageTag("es")).trim();
    }

    private void filtrarClientes() {
        ClienteWrapper anterior = (ClienteWrapper) comboCliente.getSelectedItem();
        String consulta = normalizarCliente(txtBuscarCliente.getText());
        DefaultComboBoxModel<ClienteWrapper> opciones = new DefaultComboBoxModel<>();
        ClienteWrapper conservar = null;
        for (ClienteWrapper cliente : clientesDisponibles) {
            if (!normalizarCliente(cliente.toString()).contains(consulta)) continue;
            opciones.addElement(cliente);
            if (anterior != null && cliente.getId() == anterior.getId()) conservar = cliente;
        }
        // No elegir otro propietario automáticamente al cambiar el filtro.
        opciones.setSelectedItem(conservar);
        comboCliente.setModel(opciones);
        resumenClientes.setText(opciones.getSize() == 0
                ? (clientesDisponibles.isEmpty() ? "Registra primero un cliente." : "Sin coincidencias. Cambia la búsqueda.")
                : opciones.getSize() + " de " + clientesDisponibles.size() + " clientes. Selecciona el propietario.");
    }

    private void cargarTipos() {

        List<TipoVehiculo> lista = tipoService.listar();

        for (TipoVehiculo t : lista) {

            comboTipo.addItem(
                    new TipoVehiculoWrapper(
                            t.getIdTipo(),
                            t.getNombre()
                    )
            );
        }
    }

    private void cargarMarcas() {

        List<Marca> lista = marcaService.listar();

        for (Marca m : lista) {

            comboMarca.addItem(
                    new MarcaWrapper(
                            m.getIdMarca(),
                            m.getNombre()
                    )
            );
        }
    }

    private void cargarColores() {

        List<com.example.model.Color> lista =
                colorService.listar();

        for (com.example.model.Color c : lista) {

            comboColor.addItem(
                    new ColorWrapper(
                            c.getIdColor(),
                            c.getNombre()
                    )
            );
        }
    }

    private void cargarEstados() {

        List<EstadoVehiculo> lista =
                estadoService.listar();

        for (EstadoVehiculo e : lista) {

            comboEstado.addItem(
                    new EstadoVehiculoWrapper(
                            e.getIdEstado(),
                            e.getNombre()
                    )
            );
        }
        estadoRegistroNuevo();
    }

    private void estadoRegistroNuevo() {
        comboEstado.setSelectedIndex(-1);
        for (int i=0;i<comboEstado.getItemCount();i++) {
            if (comboEstado.getItemAt(i).toString().trim().equalsIgnoreCase("Activo")) {
                comboEstado.setSelectedIndex(i);
                break;
            }
        }
        comboEstado.setEnabled(false);
        comboEstado.setToolTipText("Los vehículos nuevos se registran como Activo. El estado se cambia al editar.");
    }
public void refrescar() { combosCargados=false; cargarTodosLosCombos(); cargarVehiculos(); }
private boolean combosCargados = false;
private void refrescarCombos() {

    btnRecargar.setEnabled(false);

    try {

        combosCargados = false; // 🔥 permite recargar limpio

        cargarTodosLosCombos();
        limpiar();
        cargarVehiculos();

        JOptionPane.showMessageDialog(this,
                "Combos actualizados correctamente");

    } finally {
        btnRecargar.setEnabled(true);
    }
}

private void cargarTodosLosCombos() {

    if (combosCargados) return; // 🔥 evita duplicación

    comboCliente.removeAllItems();
    comboTipo.removeAllItems();
    comboMarca.removeAllItems();
    comboColor.removeAllItems();
    comboEstado.removeAllItems();

    cargarClientes();
    cargarTipos();
    cargarMarcas();
    cargarColores();
    cargarEstados();

    combosCargados = true;
}

    private void limpiar() {

        txtPlaca.setText("");
        txtBuscarCliente.setText("");
        comboCliente.setSelectedIndex(-1);
        txtOtraMarca.setText("");
        txtOtroColor.setText("");

        vehiculoSeleccionado = -1;

        tablaVehiculos.clearSelection();
        estadoRegistroNuevo();
    }

    private interface Identidad { int getId(); }
    private <T extends Identidad> void seleccionar(JComboBox<T> combo, int id) {
        combo.setSelectedIndex(-1);
        for(int i=0;i<combo.getItemCount();i++) if(combo.getItemAt(i).getId()==id) { combo.setSelectedIndex(i); break; }
    }
    // WRAPPERS

    private static class ClienteWrapper implements Identidad {

        private int id;
        private String nombre;
        private String documento;

        ClienteWrapper(int id, String nombre, String documento) {
            this.id = id;
            this.nombre = nombre;
            this.documento = documento;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre + " · " + (documento == null ? "" : documento);
        }
    }

    private static class TipoVehiculoWrapper implements Identidad {

        private int id;
        private String nombre;

        TipoVehiculoWrapper(int id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static class MarcaWrapper implements Identidad {

        private int id;
        private String nombre;

        MarcaWrapper(int id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static class ColorWrapper implements Identidad {

        private int id;
        private String nombre;

        ColorWrapper(int id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }

    private static class EstadoVehiculoWrapper implements Identidad {

        private int id;
        private String nombre;

        EstadoVehiculoWrapper(int id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return nombre;
        }
    }
}
