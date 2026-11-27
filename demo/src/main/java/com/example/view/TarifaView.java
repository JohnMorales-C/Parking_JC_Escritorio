package com.example.view;

import com.example.controller.TarifaController;
import com.example.model.Tarifa;
import com.example.model.TipoVehiculo;
import com.example.service.TipoVehiculoService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * TarifaView - Vista para gestión de tarifas.
 */
public class TarifaView extends VistaGestion {


    private JSpinner spinnerAnio;

    private JComboBox<TipoVehiculoWrapper> comboTipo;
    private JComboBox<String> comboTipoCobro;


    private JTextField txtValorBase;
    private JTextField txtValorAdicional;
    private JPanel camposTarifa,campoAdicional;
    private final JLabel condicionesModalidad=new JLabel();

    private JComboBox<String> comboEstado;

    private JTextArea txtDescripcion;
    private JPanel campoValorBase;

    private JButton btnGuardar;
    private JButton btnLimpiar;

    private JTable tablaTarifas;
    private DefaultTableModel modeloTabla;

    private TarifaController controller;
    private TipoVehiculoService tipoService;
    private List<Tarifa> tarifas=List.of();
    private int tarifaEditada=-1;

    public TarifaView() {
        this(new TarifaController(), new TipoVehiculoService());
    }

    TarifaView(TarifaController controller, TipoVehiculoService tipoService) {
        this.controller = controller;
        this.tipoService = tipoService;

        add(crearFormulario(), BorderLayout.NORTH);
        add(crearTabla(), BorderLayout.CENTER);

        cargarTarifas();
    }

    private JPanel crearFormulario() {
        JPanel panel = TemaVisual.tarjeta();
        panel.add(TemaVisual.titulo("Registrar tarifa"), BorderLayout.NORTH);
        JPanel campos = camposTarifa = rejilla(2);

        spinnerAnio = new JSpinner(new SpinnerNumberModel(java.time.Year.now().getValue(), 2020, 2050, 1));
        spinnerAnio.setEditor(new JSpinner.NumberEditor(spinnerAnio, "#"));
        comboTipo = new JComboBox<>();
        cargarTipos();
        comboTipoCobro = new JComboBox<>(new String[]{"HORA", "DIA", "MES"});
        txtValorBase = new JTextField();
        txtValorAdicional=new JTextField("0");
        campoAdicional=TemaVisual.campo("Hora adicional (COP)",txtValorAdicional);
        comboEstado = new JComboBox<>(new String[]{"VIGENTE", "CADUCADA"});
        comboEstado.setEnabled(false);
        comboEstado.setToolTipText("Al crear se asigna VIGENTE automáticamente. Al editar puedes caducarla manualmente.");

        campos.add(TemaVisual.campo("Año", spinnerAnio));
        campos.add(TemaVisual.campo("Tipo de vehículo", comboTipo));
        campos.add(TemaVisual.campo("Tipo de cobro", comboTipoCobro));
        campos.add(TemaVisual.campo("Vigencia (automática al crear)", comboEstado));
        campos.add(campoValorBase=TemaVisual.campo("Valor base (COP)", txtValorBase));
        comboTipoCobro.addActionListener(e->actualizarCamposModalidad());
        actualizarCamposModalidad();
        txtValorBase.setToolTipText("Sin separadores de miles; usa punto para decimales. Ejemplo: 5000.50");
        txtDescripcion = new JTextArea(3, 20);
        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        JPanel cuerpo = new JPanel(new BorderLayout(0, 16));
        cuerpo.setOpaque(false);
        cuerpo.add(campos, BorderLayout.NORTH);
        JPanel descripcion = TemaVisual.campo("Descripción", new DesplazamientoAnidado(txtDescripcion));
        ((JLabel)descripcion.getComponent(0)).setLabelFor(txtDescripcion);
        cuerpo.add(descripcion, BorderLayout.CENTER);
        cuerpo.add(condicionesModalidad,BorderLayout.SOUTH);
        panel.add(cuerpo, BorderLayout.CENTER);
        btnGuardar = new JButton("Guardar");
        btnLimpiar = new JButton("Limpiar");
        TemaVisual.accionPrincipal(btnGuardar);
        btnGuardar.addActionListener(e -> guardarTarifa());
        btnLimpiar.addActionListener(e -> limpiar());
        JButton recargar = new JButton("Recargar");
        recargar.addActionListener(e -> { cargarTipos(); cargarTarifas(); });
        JButton editar=new JButton("Editar seleccionada"),eliminar=new JButton("Eliminar seleccionada");
        editar.addActionListener(e->editarSeleccionada());eliminar.addActionListener(e->eliminarSeleccionada());TemaVisual.accionDestructiva(eliminar);
        panel.add(acciones(btnGuardar, btnLimpiar, editar, eliminar, recargar), BorderLayout.SOUTH);
        return panel;
    }

    private JPanel crearTabla() {

        modeloTabla = TemaVisual.modeloConsulta(
                new String[]{
                        "ID",
                        "Código",
                        "Año",
                        "Tipo",
                        "Cobro",
                        "Precio",
                        "Hora adicional",
                        "Estado"
                },
                0
        );

        tablaTarifas = new JTable(modeloTabla);
        tablaTarifas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        java.text.NumberFormat moneda = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("es-CO"));
        javax.swing.table.DefaultTableCellRenderer renderer = new javax.swing.table.DefaultTableCellRenderer() {
            @Override protected void setValue(Object valor) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(valor instanceof Number ? moneda.format(valor) : "—");
                setToolTipText(getText());
            }
        };
        tablaTarifas.getColumnModel().getColumn(5).setCellRenderer(renderer);
        tablaTarifas.getColumnModel().getColumn(6).setCellRenderer(renderer);
        return listadoResponsable("Tarifas registradas",tablaTarifas,"tarifa",()->((Number)tablaTarifas.getModel().getValueAt(tablaTarifas.convertRowIndexToModel(tablaTarifas.getSelectedRow()),0)).intValue(), 60, 130, 80, 80, 90, 130, 130, 110);
    }

    private void guardarTarifa() {

        try {

            spinnerAnio.commitEdit();
            if (comboTipo.getSelectedItem() == null) {
                JOptionPane.showMessageDialog(this, "No hay tipos de vehículo disponibles.");
                return;
            }
            Tarifa t = new Tarifa();



            t.setAnio((int) spinnerAnio.getValue());

            t.setIdTipo(
                    ((TipoVehiculoWrapper)
                            comboTipo.getSelectedItem()).getId()
            );

            t.setTipoCobro(
                    (String) comboTipoCobro.getSelectedItem()
            );

            t.setHorasBase(1);

            t.setValorBase(
                    Double.parseDouble(txtValorBase.getText())
            );

            t.setValorHoraAdicional("HORA".equals(t.getTipoCobro())?0:Double.parseDouble(txtValorAdicional.getText()));

            t.setEstado(
                    tarifaEditada<0 ? "VIGENTE" : (String) comboEstado.getSelectedItem()
            );

            t.setDescripcion(txtDescripcion.getText());
            t.setIdTarifa(tarifaEditada);
            boolean ok = tarifaEditada<0 ? controller.crearTarifa(t) : controller.actualizarTarifa(t);

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Tarifa guardada. Solo queda una vigente por tipo de vehículo y modalidad."
                );

                limpiar();

                cargarTarifas();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Error al registrar tarifa"
                );
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + e.getMessage()
            );
        }
    }

    public void refrescar() { cargarTipos(); cargarTarifas(); }

    private void actualizarCamposModalidad(){
        boolean dia="DIA".equals(comboTipoCobro.getSelectedItem()),mes="MES".equals(comboTipoCobro.getSelectedItem());
        boolean adicional=dia||mes;campoAdicional.setVisible(adicional);
        if(adicional&&campoAdicional.getParent()==null)camposTarifa.add(campoAdicional);
        else if(!adicional)camposTarifa.remove(campoAdicional);
        ((JLabel)campoValorBase.getComponent(0)).setText(dia?"Precio por día (24 horas, COP)":mes?"Precio por mes (30 días, COP)":"Precio por hora (COP)");
        condicionesModalidad.setText(adicional?"<html>Incluye "+(dia?"24 horas":"30 días")+" desde el ingreso. El excedente se cobra proporcionalmente por minutos.</html>":"<html>Precio uniforme por hora, proporcional a los minutos.</html>");
        camposTarifa.revalidate();camposTarifa.repaint();
    }

    private void cargarTarifas() {

        modeloTabla.setRowCount(0);

        List<Tarifa> lista = controller.listarTarifas();
        tarifas=lista;

        for (Tarifa t : lista) {

            Object[] fila = {
                    t.getIdTarifa(),
                    t.getCodigoTarifa(),
                    t.getAnio(),
                    nombreTipo(t.getIdTipo()),
                    t.getTipoCobro(),
                    t.getValorBase(),
                    "HORA".equals(t.getTipoCobro())?null:t.getValorHoraAdicional(),
                    t.getEstado()
            };

            modeloTabla.addRow(fila);
        }
    }

    private String nombreTipo(int id) {
        for(int i=0;i<comboTipo.getItemCount();i++) if(comboTipo.getItemAt(i).getId()==id) return comboTipo.getItemAt(i).toString();
        return "Tipo no disponible";
    }

    private void cargarTipos() {

        comboTipo.removeAllItems();

        List<TipoVehiculo> tipos = tipoService.listar();

        for (TipoVehiculo t : tipos) {

            comboTipo.addItem(
                    new TipoVehiculoWrapper(
                            t.getIdTipo(),
                            t.getNombre()
                    )
            );
        }
    }

    private void limpiar() {
        tarifaEditada=-1;btnGuardar.setText("Guardar");
        habilitarDatos(true);
        comboEstado.setSelectedItem("VIGENTE");comboEstado.setEnabled(false);tablaTarifas.clearSelection();


        txtValorBase.setText("");
        txtValorAdicional.setText("0");
        txtDescripcion.setText("");

        spinnerAnio.setValue(java.time.Year.now().getValue());
    }
    private Tarifa seleccionada(){int row=tablaTarifas.getSelectedRow();return row<0?null:tarifas.get(tablaTarifas.convertRowIndexToModel(row));}
    private void editarSeleccionada(){
        Tarifa t=seleccionada();if(t==null){JOptionPane.showMessageDialog(this,"Selecciona una tarifa.");return;}
        tarifaEditada=t.getIdTarifa();spinnerAnio.setValue(t.getAnio());
        for(int i=0;i<comboTipo.getItemCount();i++)if(comboTipo.getItemAt(i).getId()==t.getIdTipo())comboTipo.setSelectedIndex(i);
        comboTipoCobro.setSelectedItem(t.getTipoCobro());comboEstado.setSelectedItem(t.getEstado());txtValorBase.setText(java.math.BigDecimal.valueOf(t.getValorBase()).toPlainString());txtValorAdicional.setText(java.math.BigDecimal.valueOf(t.getValorHoraAdicional()).toPlainString());txtDescripcion.setText(t.getDescripcion());btnGuardar.setText("Guardar cambios");
        comboEstado.setEnabled(true);
        txtValorBase.setToolTipText("El precio nuevo se usa en próximos cobros; los anteriores conservan su valor histórico.");
        habilitarDatos(true);
        if(t.isUtilizada()){spinnerAnio.setEnabled(false);comboTipo.setEnabled(false);comboTipoCobro.setEnabled(false);}
    }
    private void habilitarDatos(boolean enabled){spinnerAnio.setEnabled(enabled);comboTipo.setEnabled(enabled);comboTipoCobro.setEnabled(enabled);txtValorBase.setEnabled(enabled);txtValorAdicional.setEnabled(enabled);txtDescripcion.setEnabled(enabled);}
    private void eliminarSeleccionada(){
        Tarifa t=seleccionada();if(t==null){JOptionPane.showMessageDialog(this,"Selecciona una tarifa.");return;}
        if(JOptionPane.showConfirmDialog(this,"¿Eliminar esta tarifa? No se permite si tiene cobros.","Eliminar tarifa",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try{controller.eliminarTarifa(t.getIdTarifa());limpiar();cargarTarifas();}catch(RuntimeException e){JOptionPane.showMessageDialog(this,e.getMessage(),"No se pudo eliminar",JOptionPane.WARNING_MESSAGE);}
    }

    private static class TipoVehiculoWrapper {

        private int id;
        private String nombre;

        public TipoVehiculoWrapper(int id, String nombre) {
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
