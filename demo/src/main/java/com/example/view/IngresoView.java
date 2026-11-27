package com.example.view;

import com.example.controller.IngresoController;
import com.example.model.Ingreso;
import com.example.model.Tarifa;
import com.example.model.MetodoPago;
import com.example.service.TarifaService;
import com.example.model.OpcionIngreso;
import com.example.service.CatalogoIngresoService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.time.LocalDateTime;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.List;

/**
 * IngresoView - Vista para gestión de ingresos y salidas.
 */
public class IngresoView extends JPanel implements Scrollable {

    public void refrescar() { cargarOpciones(); cargarIngresos(); }

    private JComboBox<OpcionIngreso> comboVehiculo;
    private JComboBox<OpcionIngreso> comboEspacio;
    private JComboBox<OpcionIngreso> comboUsuario;
    private final CatalogoIngresoService catalogos;
    private JLabel estadoOpciones;
    private List<OpcionIngreso> vehiculos = List.of();
    private boolean cargandoOpciones;

    private JButton btnRegistrarIngreso;
    private JButton btnRegistrarSalida;

    private JTable tablaIngresos;
    private final JTextField buscarMovimientos=new JTextField();
    private DefaultTableModel modeloTabla;

    private IngresoController controller;
    private int ingresoSeleccionado = -1;
    private JLabel seleccion;
    private JLabel estadoTabla;
    private JPanel campos;

    public IngresoView() {
        this(new IngresoController(), new CatalogoIngresoService());
    }

    IngresoView(IngresoController controller, CatalogoIngresoService catalogos) {
        this.controller = controller;
        this.catalogos = catalogos;

        setLayout(new BorderLayout(0, 20));
        setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        setBackground(TemaVisual.FONDO);

        add(crearPanelFormulario(), BorderLayout.NORTH);
        add(crearPanelTabla(), BorderLayout.CENTER);

        cargarOpciones();
        cargarIngresos();
    }

    private JPanel crearPanelFormulario() {

        JPanel panel = TemaVisual.tarjeta();
        panel.add(TemaVisual.titulo("Nueva entrada"), BorderLayout.NORTH);
        campos = new JPanel(new GridLayout(0, 3, 16, 12));
        campos.setName("campos-entrada");
        campos.setOpaque(false);
        comboVehiculo = new JComboBox<>();
        comboEspacio = new JComboBox<>();
        comboUsuario = new JComboBox<>();
        for (JComboBox<OpcionIngreso> combo : List.of(comboVehiculo, comboEspacio, comboUsuario)) {
            combo.setRenderer(new DefaultListCellRenderer() {
                @Override public Component getListCellRendererComponent(JList<?> lista, Object valor,
                        int indice, boolean seleccionado, boolean foco) {
                    return super.getListCellRendererComponent(lista,
                            valor == null ? "Selecciona una opción" : valor, indice, seleccionado, foco);
                }
            });
        }
        comboVehiculo.setName("entrada-vehiculo");
        comboEspacio.setName("entrada-espacio");
        comboUsuario.setName("entrada-usuario");
        comboUsuario.setEnabled(false);
        comboVehiculo.addActionListener(e -> { if (!cargandoOpciones) cargarEspacios(); });
        campos.add(TemaVisual.campo("Placa del vehículo", comboVehiculo));
        campos.add(TemaVisual.campo("Espacio disponible", comboEspacio));
        campos.add(TemaVisual.campo("Responsable del ingreso", comboUsuario));
        panel.add(campos, BorderLayout.CENTER);
        btnRegistrarIngreso = new JButton("Registrar entrada");
        btnRegistrarIngreso.setName("registrar-entrada");
        TemaVisual.accionPrincipal(btnRegistrarIngreso);
        btnRegistrarIngreso.addActionListener(e -> registrarIngreso());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acciones.setOpaque(false);
        estadoOpciones = new JLabel();
        estadoOpciones.setName("estado-opciones");
        JButton actualizar = new JButton("Actualizar opciones");
        actualizar.setName("actualizar-opciones");
        actualizar.addActionListener(e -> { cargarOpciones(); cargarIngresos(); });
        acciones.add(actualizar);
        acciones.add(btnRegistrarIngreso);
        JPanel pieFormulario = new JPanel(new BorderLayout(0, 8));
        pieFormulario.setOpaque(false);
        pieFormulario.add(estadoOpciones, BorderLayout.NORTH);
        pieFormulario.add(acciones, BorderLayout.SOUTH);
        panel.add(pieFormulario, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel crearPanelTabla() {

        JPanel panel = TemaVisual.tarjeta();
        JPanel cabecera = new JPanel(new BorderLayout(0, 8));
        cabecera.setOpaque(false);
        cabecera.add(TemaVisual.titulo("Movimientos registrados"), BorderLayout.NORTH);
        estadoTabla = new JLabel();
        estadoTabla.setForeground(new Color(0x526174));
        cabecera.add(estadoTabla, BorderLayout.CENTER);
        buscarMovimientos.setName("buscar-movimientos");buscarMovimientos.putClientProperty("JTextField.placeholderText","Buscar placa, día o fecha de entrada…");
        buscarMovimientos.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            public void insertUpdate(javax.swing.event.DocumentEvent e){filtrarMovimientos();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){filtrarMovimientos();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){filtrarMovimientos();}
        });
        cabecera.add(TemaVisual.campo("Buscar en los movimientos mostrados",buscarMovimientos),BorderLayout.SOUTH);
        panel.add(cabecera, BorderLayout.NORTH);

        String[] columnas = {
                "ID",
                "Placa",
                "Entrada",
                "Salida",
                "Tiempo (h)",
                "Total",
                "Método de pago"
        };

        // Los datos se modifican mediante las operaciones, no editando celdas locales.
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };

        tablaIngresos = new JTable(modeloTabla);
        tablaIngresos.setAutoCreateRowSorter(true);
        tablaIngresos.getRowSorter().addRowSorterListener(e->estadoTabla.setText(tablaIngresos.getRowCount()+" de "+modeloTabla.getRowCount()+" movimientos mostrados"));
        tablaIngresos.setName("tabla-ingresos");
        tablaIngresos.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        tablaIngresos.setFillsViewportHeight(true);
        int[] anchos = {60, 100, 250, 250, 100, 130,160};
        for (int c = 0; c < anchos.length; c++) {
            tablaIngresos.getColumnModel().getColumn(c).setPreferredWidth(anchos[c]);
        }
        NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
        NumberFormat horas = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        horas.setMaximumFractionDigits(2);
        tablaIngresos.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor,
                    boolean marcado, boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, marcado, foco, fila, columna);
                setHorizontalAlignment(columna == 4 || columna == 5 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (valor instanceof LocalDateTime tiempo) setText(FechaPresentacion.mostrar(tiempo));
                else if (valor instanceof Number numero && columna == 5) setText(moneda.format(numero));
                else if (valor instanceof Number numero && columna == 4) setText(horas.format(numero));
                else if (valor == null) setText("—");
                setToolTipText(getText());
                return this;
            }
        });
        tablaIngresos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaIngresos.putClientProperty("actualizacion.id",(java.util.function.IntSupplier)()->((Number)modeloTabla.getValueAt(tablaIngresos.convertRowIndexToModel(tablaIngresos.getSelectedRow()),0)).intValue());

        tablaIngresos.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int fila = tablaIngresos.getSelectedRow();
            ingresoSeleccionado = fila >= 0 ? (int) modeloTabla.getValueAt(tablaIngresos.convertRowIndexToModel(fila), 0) : -1;
            actualizarSeleccion();
        });

        JScrollPane scroll = new DesplazamientoAnidado(tablaIngresos);
        scroll.setPreferredSize(new Dimension(600, 240));

        panel.add(scroll, BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout(12, 8));
        pie.setOpaque(false);
        seleccion = new JLabel("Selecciona un movimiento para registrar su salida.");
        seleccion.setForeground(new Color(0x526174));
        btnRegistrarSalida = new JButton("Registrar salida");
        btnRegistrarSalida.setName("registrar-salida");
        TemaVisual.accionPrincipal(btnRegistrarSalida);
        btnRegistrarSalida.setEnabled(false);
        btnRegistrarSalida.addActionListener(e -> registrarSalida());
        pie.add(seleccion, BorderLayout.CENTER);
        JButton detalle=new JButton("Ver cobro histórico");detalle.setName("ver-cobro-historico");detalle.addActionListener(e->mostrarCobroHistorico());
        JPanel botones=new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));botones.setOpaque(false);botones.add(detalle);botones.add(btnRegistrarSalida);
        pie.add(botones, BorderLayout.EAST);
        pie.add(new ResponsableRegistroPanel(tablaIngresos,"ingreso",()->((Number)modeloTabla.getValueAt(tablaIngresos.convertRowIndexToModel(tablaIngresos.getSelectedRow()),0)).intValue()),BorderLayout.SOUTH);
        panel.add(pie, BorderLayout.SOUTH);

        return panel;
    }

    private void registrarIngreso() {

        try {
            OpcionIngreso vehiculo = (OpcionIngreso) comboVehiculo.getSelectedItem();
            OpcionIngreso espacio = (OpcionIngreso) comboEspacio.getSelectedItem();
            OpcionIngreso usuario = (OpcionIngreso) comboUsuario.getSelectedItem();
            if (vehiculo == null || espacio == null || usuario == null) {
                JOptionPane.showMessageDialog(this, "Selecciona placa, espacio y responsable.",
                        "Revisa los datos", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (catalogos.espaciosDisponibles(vehiculo.id()).stream().noneMatch(o -> o.id() == espacio.id())) {
                cargarOpciones();
                JOptionPane.showMessageDialog(this, "Ese espacio ya no está disponible para este tipo de vehículo. Selecciona otro.");
                return;
            }



            Ingreso ingreso = new Ingreso();

            ingreso.setIdVehiculo(vehiculo.id());
            ingreso.setIdEspacio(espacio.id());
            ingreso.setIdUsuario(usuario.id());

            ingreso.setFechaEntrada(LocalDateTime.now());

            boolean ok = controller.registrarIngreso(ingreso);

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Ingreso registrado correctamente", "Entrada registrada", JOptionPane.INFORMATION_MESSAGE
                );

                cargarOpciones();
                cargarIngresos();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "No se pudo registrar la entrada. Actualiza las opciones y revisa la disponibilidad y la conexión.", "Entrada no registrada", JOptionPane.ERROR_MESSAGE
                );
                cargarOpciones();
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + e.getMessage(), "Entrada no registrada", JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void registrarSalida() {

        if (ingresoSeleccionado == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Seleccione un ingreso de la tabla", "Selecciona un movimiento", JOptionPane.WARNING_MESSAGE
            );

            return;
        }

        try {

            Ingreso movimiento = controller.obtener(ingresoSeleccionado);
            if (movimiento == null || movimiento.getFechaSalida() != null) {
                cargarOpciones(); cargarIngresos();
                JOptionPane.showMessageDialog(this, "El movimiento ya no está activo.");
                return;
            }
            List<Tarifa> tarifas = controller.tarifasParaSalida(ingresoSeleccionado);
            if (tarifas.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No hay tarifas vigentes para este tipo de vehículo. Registra una en Tarifas.");
                return;
            }
            LocalDateTime fechaSalida = LocalDateTime.now();
            List<MetodoPago> metodos = controller.metodosPagoActivos();
            if(metodos.isEmpty()) {
                JOptionPane.showMessageDialog(this,"No hay métodos de pago activos. Pide al administrador que habilite uno en Métodos de pago.");
                return;
            }
            SeleccionCobro cobro = elegirCobro(tarifas,metodos,movimiento,fechaSalida);
            if (cobro == null) return;

            boolean ok = controller.registrarSalida(
                    ingresoSeleccionado,
                    fechaSalida,
                    cobro.tarifa().getIdTarifa(),cobro.metodo().getIdMetodo(),new TarifaService().calcularTotal(movimiento,cobro.tarifa())
            );

            if (ok) {

                JOptionPane.showMessageDialog(
                        this,
                        "Salida registrada correctamente", "Salida registrada", JOptionPane.INFORMATION_MESSAGE
                );

                cargarOpciones();
                cargarIngresos();

                ingresoSeleccionado = -1;
                actualizarSeleccion();
            } else {
                JOptionPane.showMessageDialog(this, "No se pudo registrar la salida.",
                        "Salida no registrada", JOptionPane.ERROR_MESSAGE);
            }

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Error: " + e.getMessage(), "Salida no registrada", JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void mostrarCobroHistorico(){
        if(ingresoSeleccionado<0){JOptionPane.showMessageDialog(this,"Selecciona un movimiento.");return;}
        try{
            Ingreso i=controller.obtener(ingresoSeleccionado);
            if(i==null||i.getCobroHistorico()==null){JOptionPane.showMessageDialog(this,"Este movimiento no tiene un cobro confirmado.");return;}
            var h=i.getCobroHistorico();
            String condiciones=h.tipoCobro().equals("HORA")?("POR_HORA".equals(h.reglaCalculo())?"Precio por hora: "+h.valorBase().toPlainString()+"\nCobro uniforme proporcional a los minutos":"Regla anterior: bloque inicial y adicionales\nHoras incluidas: "+h.horasBase()+"\nPrecio del bloque inicial: "+h.valorBase().toPlainString()+"\nHora adicional aplicada: "+h.valorHoraAdicional().toPlainString()):"Precio fijo aplicado: "+h.valorBase().toPlainString();
            if(h.tieneAdicionalPeriodo())condiciones="Período incluido: "+(h.minutosIncluidos()==1440?"24 horas":"30 días")+" desde el ingreso\nPrecio del período: "+h.valorBase().toPlainString()+"\nHora adicional aplicada: "+h.valorHoraAdicional().toPlainString()+"\nMinutos adicionales: "+h.minutosAdicionales()+"\nExcedente proporcional por minutos";
            String texto="Placa: "+h.placa()+" · "+h.tipoVehiculo()+"\nSalida: "+FechaPresentacion.mostrar(i.getFechaSalida())+"\nTarifa aplicada: "+h.codigoTarifa()+" ("+h.anio()+")\nModalidad: "+h.tipoCobro()+"\n"+condiciones+"\nMinutos cobrados: "+h.minutos()+"\nMétodo de pago: "+i.getMetodoPago()+"\nRegistró la salida: "+h.usuarioSalida()+"\nTOTAL GUARDADO: "+java.math.BigDecimal.valueOf(i.getTotal()).setScale(2).toPlainString()+"\n\nEstos valores se guardaron al cobrar; no se recalculan con las tarifas actuales.";
            var autores=new com.example.dao.ResponsableDAO().consultar("ingreso",ingresoSeleccionado);
            texto+="\n\nRESPONSABLES DEL REGISTRO\n";
            if(autores.stream().noneMatch(a->a.momento().equals("Creacion")))texto+="Creación: sin responsable registrado (dato anterior a la auditoría).\n";
            for(var a:autores)texto+=(a.momento().equals("Creacion")?"Registrado por: ":"Última operación por: ")+a.nombre()+" ("+a.usuario()+") · Perfil: "+a.rol()+" · "+a.origen()+" · "+a.fecha()+"\n";
            JTextArea area=new JTextArea(texto,23,65);area.setEditable(false);area.setLineWrap(true);area.setWrapStyleWord(true);area.setCaretPosition(0);JOptionPane.showMessageDialog(this,new DesplazamientoAnidado(area),"Cobro histórico",JOptionPane.INFORMATION_MESSAGE);
        }catch(RuntimeException e){JOptionPane.showMessageDialog(this,e.getMessage(),"No se pudo consultar",JOptionPane.WARNING_MESSAGE);}
    }

    protected record SeleccionCobro(Tarifa tarifa,MetodoPago metodo) {}
    protected SeleccionCobro elegirCobro(List<Tarifa> tarifas,List<MetodoPago> metodos,Ingreso ingreso,LocalDateTime fechaSalida) {
        JComboBox<Tarifa> opciones = new JComboBox<>(tarifas.toArray(Tarifa[]::new));
        opciones.setName("salida-tarifa");
        JComboBox<MetodoPago> pago=new JComboBox<>(metodos.toArray(MetodoPago[]::new));
        pago.setName("salida-metodo");pago.setSelectedIndex(-1);
        pago.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> lista,Object valor,int indice,boolean sel,boolean foco) {
                return super.getListCellRendererComponent(lista,valor==null?"Selecciona cómo se pagó":valor,indice,sel,foco);
            }
        });
        NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CO"));
        opciones.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean sel, boolean foco) {
                Tarifa t = (Tarifa)valor;
                return super.getListCellRendererComponent(lista, t == null ? "Selecciona tarifa"
                        : t.getTipoCobro() + " · " + t.getAnio() + " · " + moneda.format(t.getValorBase())
                        + " · " + t.getCodigoTarifa(), indice, sel, foco);
            }
        });
        JLabel importe = new JLabel();
        ingreso.setFechaSalida(fechaSalida);
        Runnable actualizar = () -> {
            Tarifa t = (Tarifa)opciones.getSelectedItem();
            double total = new TarifaService().calcularTotal(ingreso, t);
            importe.setText("Total a pagar: " + moneda.format(total));
        };
        opciones.addActionListener(e -> actualizar.run()); actualizar.run();
        JPanel panel = new JPanel(new BorderLayout(0,12));
        panel.add(new JLabel("Placa: " + placa(ingreso.getIdVehiculo()) + " — selecciona la tarifa a aplicar"), BorderLayout.NORTH);
        JPanel camposCobro=new JPanel(new GridLayout(0,1,0,12));
        camposCobro.add(TemaVisual.campo("Tarifa",opciones));camposCobro.add(TemaVisual.campo("Método de pago",pago));
        JLabel aviso=new JLabel("Confirma el importe y cómo se recibió el pago.");
        JPanel pie=new JPanel(new GridLayout(0,1,0,8));pie.add(importe);pie.add(aviso);
        panel.add(camposCobro, BorderLayout.CENTER); panel.add(pie, BorderLayout.SOUTH);
        while(true) {
            int respuesta=JOptionPane.showConfirmDialog(this,panel,"Confirmar salida",JOptionPane.OK_CANCEL_OPTION,JOptionPane.QUESTION_MESSAGE);
            if(respuesta!=JOptionPane.OK_OPTION) return null;
            if(pago.getSelectedItem()!=null) return new SeleccionCobro((Tarifa)opciones.getSelectedItem(),(MetodoPago)pago.getSelectedItem());
            aviso.setText("Selecciona el método de pago antes de confirmar.");
        }
    }

    private void cargarIngresos() {
        ingresoSeleccionado = -1;
        modeloTabla.setRowCount(0);

        List<Ingreso> lista;
        try { lista = controller.listarIngresos(); }
        catch (RuntimeException e) {
            estadoTabla.setText("No se pudieron cargar los movimientos. Revisa la conexión y actualiza.");
            actualizarSeleccion(); return;
        }

        for (Ingreso i : lista) {

            Object[] fila = {
                    i.getIdIngreso(),
                    placa(i.getIdVehiculo()),
                    i.getFechaEntrada(),
                    i.getFechaSalida(),
                    i.getTiempoHoras(),
                    i.getFechaSalida() == null ? null : i.getTotal(),
                    i.getFechaSalida() == null ? null : i.getMetodoPago()==null ? "Sin registrar" : i.getMetodoPago()
            };

            modeloTabla.addRow(fila);
        }
        estadoTabla.setText(!lista.isEmpty()&&tablaIngresos.getRowCount()<lista.size()?tablaIngresos.getRowCount()+" de "+lista.size()+" movimientos mostrados":lista.isEmpty()
                ? "<html>Sin datos para mostrar. Si esperabas movimientos, revisa la conexión.</html>"
                : lista.size() + (lista.size() == 1 ? " movimiento en el listado" : " movimientos en el listado"));
        actualizarSeleccion();
    }

    private void filtrarMovimientos(){
        if(tablaIngresos==null)return;
        String texto=FechaPresentacion.buscar(buscarMovimientos.getText().strip());
        @SuppressWarnings("unchecked") javax.swing.table.TableRowSorter<DefaultTableModel> orden=(javax.swing.table.TableRowSorter<DefaultTableModel>)tablaIngresos.getRowSorter();
        orden.setRowFilter(texto.isEmpty()?null:new RowFilter<DefaultTableModel,Integer>(){
            public boolean include(Entry<? extends DefaultTableModel,? extends Integer> fila){
                for(int columna=1;columna<modeloTabla.getColumnCount();columna++)if(FechaPresentacion.buscar(fila.getValue(columna)).contains(texto))return true;
                return false;
            }
        });
    }

    private String placa(int id) {
        return vehiculos.stream().filter(v -> v.id() == id).map(OpcionIngreso::etiqueta)
                .findFirst().orElse("Vehículo no disponible");
    }

    private void cargarOpciones() {
        cargandoOpciones = true;
        try {
            List<OpcionIngreso> nuevosVehiculos = catalogos.vehiculos();
            List<OpcionIngreso> usuarios = catalogos.usuarios();
            vehiculos = nuevosVehiculos;
            rellenar(comboVehiculo, vehiculos, false);
            rellenar(comboUsuario, usuarios, true);
            cargarEspacios();
        } catch (RuntimeException e) {
            comboVehiculo.removeAllItems(); comboEspacio.removeAllItems(); comboUsuario.removeAllItems();
            btnRegistrarIngreso.setEnabled(false);
            estadoOpciones.setText("<html>No se pudieron cargar las opciones. Revisa la conexión y pulsa Actualizar opciones.</html>");
        } finally {
            cargandoOpciones = false;
        }
    }

    private void cargarEspacios() {
        try {
            OpcionIngreso vehiculo = (OpcionIngreso) comboVehiculo.getSelectedItem();
            List<OpcionIngreso> espacios = vehiculo == null ? List.of() : catalogos.espaciosDisponibles(vehiculo.id());
            rellenar(comboEspacio, espacios, false);
            comboEspacio.setEnabled(!espacios.isEmpty());
            boolean responsableDisponible = comboUsuario.getItemCount() > 0;
            btnRegistrarIngreso.setEnabled(!espacios.isEmpty() && responsableDisponible);
            String mensaje = vehiculos.isEmpty() ? "No hay vehículos registrados."
                    : vehiculo == null ? "Selecciona una placa para consultar sus espacios disponibles."
                    : espacios.isEmpty() ? "No hay espacios disponibles compatibles con el tipo de este vehículo."
                    : "Selecciona un espacio compatible y el responsable de la entrada.";
            if (!responsableDisponible) mensaje += " No hay responsables registrados.";
            estadoOpciones.setText("<html>" + mensaje + "</html>");
        } catch (RuntimeException e) {
            comboEspacio.removeAllItems();
            comboEspacio.setEnabled(false);
            btnRegistrarIngreso.setEnabled(false);
            estadoOpciones.setText("<html>No se pudieron cargar los espacios. Revisa la conexión y pulsa Actualizar opciones.</html>");
        }
    }

    private void rellenar(JComboBox<OpcionIngreso> combo, List<OpcionIngreso> opciones, boolean elegirUnico) {
        OpcionIngreso anterior = (OpcionIngreso) combo.getSelectedItem();
        combo.removeAllItems();
        opciones.forEach(combo::addItem);
        combo.setSelectedIndex(-1);
        for (OpcionIngreso opcion : opciones) {
            if (anterior != null && opcion.id() == anterior.id()) combo.setSelectedItem(opcion);
        }
        if (combo.getSelectedIndex() == -1 && elegirUnico && opciones.size() == 1) combo.setSelectedIndex(0);
    }

    private void actualizarSeleccion() {
        int fila = tablaIngresos.getSelectedRow();
        boolean activo = fila >= 0 && modeloTabla.getValueAt(tablaIngresos.convertRowIndexToModel(fila), 3) == null;
        btnRegistrarSalida.setEnabled(ingresoSeleccionado != -1 && activo);
        seleccion.setText(ingresoSeleccionado == -1
                ? "<html>Selecciona un movimiento para registrar su salida.</html>"
                : "Movimiento seleccionado: #" + ingresoSeleccionado);
    }

    @Override public void setBounds(int x, int y, int ancho, int alto) {
        boolean cambio = false;
        if (campos != null) {
            GridLayout layout = (GridLayout) campos.getLayout();
            int columnas = ancho < 650 ? 1 : 3;
            cambio = layout.getColumns() != columnas;
            if (cambio) {
                layout.setColumns(columnas);
                campos.invalidate();
                campos.getParent().invalidate();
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
