package com.example.view;

import com.example.controller.IncidenteController;
import com.example.model.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.List;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Registra novedades sin alterar entradas, cobros ni incidentes anteriores. */
public class IncidenteView extends VistaGestion {
    private final IncidenteController controller;
    private final JComboBox<OpcionIngreso> movimiento=new JComboBox<>();
    private final JTextField tipo=new JTextField();
    private final JTextField buscar=new JTextField();
    private final JTextArea descripcion=new JTextArea(4,25),detalle=new JTextArea(4,25);
    private final JLabel mensaje=new JLabel();
    private final JButton guardar=new JButton("Registrar incidente"),limpiar=new JButton("Limpiar"),recargar=new JButton("Actualizar"),filtrar=new JButton("Ver del movimiento"),todos=new JButton("Ver todos");
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Fecha de registro","Placa","Entrada del vehículo","Tipo","Descripción"},0) {
        public boolean isCellEditable(int fila,int columna) {return false;}
    };
    private final JTable tabla=new JTable(modelo);
    private List<Incidente> incidentes=List.of();
    private Integer filtro;
    private final JLabel estadoFiltro=new JLabel("Todos los incidentes");
    public IncidenteView() {this(new IncidenteController());}
    IncidenteView(IncidenteController controller) {
        this.controller=controller;
        JPanel tarjeta=TemaVisual.tarjeta();tarjeta.add(TemaVisual.titulo("Registrar novedad"),BorderLayout.NORTH);
        JPanel campos=new JPanel(new BorderLayout(0,12));campos.setOpaque(false);
        JPanel superiores=rejilla(1);movimiento.setName("incidente-movimiento");tipo.setName("incidente-tipo");descripcion.setName("incidente-descripcion");
        movimiento.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> lista,Object valor,int indice,boolean sel,boolean foco) {
                Component c=super.getListCellRendererComponent(lista,valor==null?"Selecciona placa y fecha de entrada":valor,indice,sel,foco);
                // Evita que datos de una placa se interpreten como HTML por Swing.
                putClientProperty("html.disable",true);return c;
            }
        });
        movimiento.addActionListener(e->{OpcionIngreso op=(OpcionIngreso)movimiento.getSelectedItem();movimiento.setToolTipText(op==null?null:op.etiqueta());});
        for(JTextArea area:new JTextArea[]{descripcion,detalle}) {area.setLineWrap(true);area.setWrapStyleWord(true);}
        superiores.add(TemaVisual.campo("Movimiento (placa · entrada · espacio · estado)",movimiento));superiores.add(TemaVisual.campo("Tipo de incidente",tipo));
        campos.add(superiores,BorderLayout.NORTH);
        campos.add(TemaVisual.campo("Descripción (hasta 5.000 caracteres)",new DesplazamientoAnidado(descripcion)),BorderLayout.CENTER);tarjeta.add(campos,BorderLayout.CENTER);
        guardar.setName("registrar-incidente");limpiar.setName("limpiar-incidente");recargar.setName("recargar-incidentes");filtrar.setName("filtrar-incidentes");todos.setName("todos-incidentes");TemaVisual.accionPrincipal(guardar);
        JPanel pie=new JPanel(new BorderLayout(0,8));pie.setOpaque(false);pie.add(mensaje,BorderLayout.NORTH);pie.add(acciones(guardar,limpiar,recargar),BorderLayout.SOUTH);tarjeta.add(pie,BorderLayout.SOUTH);add(tarjeta,BorderLayout.NORTH);
        tabla.setName("tabla-incidentes");tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setAutoCreateRowSorter(true);
        tabla.setDefaultRenderer(Object.class,new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t,Object valor,boolean sel,boolean foco,int fila,int columna) {
                putClientProperty("html.disable",true);super.getTableCellRendererComponent(t,valor,sel,foco,fila,columna);
                if(valor instanceof java.time.LocalDateTime fecha) setText(FechaPresentacion.mostrar(fecha));
                else if(valor==null) setText("—");else setText(valor.toString().replace('\n',' '));
                setToolTipText(getText());return this;
            }
        });
        JPanel consulta=new JPanel(new BorderLayout(0,12));consulta.setOpaque(false);
        JPanel cabecera=new JPanel(new BorderLayout(0,8));cabecera.setOpaque(false);estadoFiltro.setName("filtro-incidentes");
        buscar.setName("buscar-incidentes");buscar.putClientProperty("JTextField.placeholderText","Placa, día, fecha, tipo o descripción…");
        buscar.getDocument().addDocumentListener(new DocumentListener(){
            public void insertUpdate(DocumentEvent e){buscarEnListado();}
            public void removeUpdate(DocumentEvent e){buscarEnListado();}
            public void changedUpdate(DocumentEvent e){buscarEnListado();}
        });
        cabecera.add(estadoFiltro,BorderLayout.NORTH);
        cabecera.add(TemaVisual.campo("Buscar en los incidentes mostrados",buscar),BorderLayout.CENTER);
        cabecera.add(acciones(filtrar,todos),BorderLayout.SOUTH);consulta.add(cabecera,BorderLayout.NORTH);
        consulta.add(listadoResponsable("Incidentes registrados",tabla,"incidente",()->incidentes.get(tabla.convertRowIndexToModel(tabla.getSelectedRow())).getIdIncidente(),250,110,250,180,300),BorderLayout.CENTER);
        detalle.setName("detalle-incidente");detalle.setEditable(false);consulta.add(TemaVisual.campo("Detalle del incidente seleccionado",new DesplazamientoAnidado(detalle)),BorderLayout.SOUTH);add(consulta,BorderLayout.CENTER);
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) {int fila=tabla.getSelectedRow();detalle.setText(fila<0?"":incidentes.get(tabla.convertRowIndexToModel(fila)).getDescripcion());detalle.setCaretPosition(0);}});
        guardar.addActionListener(e->registrar());limpiar.addActionListener(e->{movimiento.setSelectedIndex(-1);tipo.setText("");descripcion.setText("");});recargar.addActionListener(e->refrescar());
        filtrar.addActionListener(e->{OpcionIngreso op=(OpcionIngreso)movimiento.getSelectedItem();if(op==null) {mensaje.setText("Selecciona un movimiento para filtrar.");return;}filtro=op.id();estadoFiltro.setText("<html>Incidentes de: "+LoginView.escapar(op.etiqueta())+"</html>");cargarListado();});
        todos.addActionListener(e->{filtro=null;estadoFiltro.setText("Todos los incidentes");cargarListado();});refrescar();
    }
    public void refrescar() {
        try {
            OpcionIngreso anterior=(OpcionIngreso)movimiento.getSelectedItem();var opciones=controller.movimientos();
            movimiento.removeAllItems();opciones.forEach(movimiento::addItem);movimiento.setSelectedIndex(-1);
            if(anterior!=null) for(OpcionIngreso op:opciones) if(op.id()==anterior.id()) movimiento.setSelectedItem(op);
            guardar.setEnabled(!opciones.isEmpty());filtrar.setEnabled(!opciones.isEmpty());
            mensaje.setText(opciones.isEmpty()?"<html>No hay movimientos registrados. Registra primero una entrada.</html>":"<html>Selecciona la visita correcta. Puedes registrar novedades de ingresos abiertos o cerrados.</html>");
            cargarListado();
        } catch(RuntimeException e) {movimiento.removeAllItems();guardar.setEnabled(false);filtrar.setEnabled(false);mostrarError(e);}
    }
    private boolean cargarListado() {
        try {var nuevos=controller.listar(filtro);tabla.clearSelection();modelo.setRowCount(0);incidentes=nuevos;detalle.setText("");
            for(Incidente i:incidentes) modelo.addRow(new Object[]{i.getFecha(),i.getPlaca(),i.getFechaEntrada(),i.getTipo(),i.getDescripcion()});return true;}
        catch(RuntimeException e) {tabla.clearSelection();modelo.setRowCount(0);incidentes=List.of();detalle.setText("");mostrarError(e);return false;}
    }
    private void registrar() {
        OpcionIngreso op=(OpcionIngreso)movimiento.getSelectedItem();
        if(op==null) {mensaje.setText("Selecciona el movimiento al que pertenece el incidente.");return;}
        guardar.setEnabled(false);
        try {Incidente i=new Incidente();i.setIdIngreso(op.id());i.setTipo(tipo.getText());i.setDescripcion(descripcion.getText());controller.registrar(i);
            tipo.setText("");descripcion.setText("");filtro=op.id();estadoFiltro.setText("<html>Incidentes de: "+LoginView.escapar(op.etiqueta())+"</html>");
            mensaje.setText(cargarListado()?"Incidente registrado. Fecha asignada automáticamente.":"<html>Incidente registrado. No se pudo recargar el listado; pulsa Actualizar.</html>");}
        catch(RuntimeException e) {mostrarError(e);}
        finally {guardar.setEnabled(movimiento.getItemCount()>0);}
    }
    private void mostrarError(RuntimeException e) {mensaje.setText("<html>"+LoginView.escapar(e.getMessage())+"</html>");}
    private void buscarEnListado(){
        String texto=FechaPresentacion.buscar(buscar.getText().strip());
        @SuppressWarnings("unchecked") TableRowSorter<DefaultTableModel> orden=(TableRowSorter<DefaultTableModel>)tabla.getRowSorter();
        orden.setRowFilter(texto.isEmpty()?null:new RowFilter<DefaultTableModel,Integer>(){
            public boolean include(Entry<? extends DefaultTableModel,? extends Integer> fila){
                for(int columna=0;columna<modelo.getColumnCount();columna++)
                    if(FechaPresentacion.buscar(fila.getValue(columna)).contains(texto))return true;
                return false;
            }
        });
    }
}
