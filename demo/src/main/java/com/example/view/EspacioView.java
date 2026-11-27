package com.example.view;

import com.example.controller.EspacioController;
import com.example.model.Espacio;
import com.example.service.TipoVehiculoService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Locale;

public class EspacioView extends VistaGestion {
    private final EspacioController controller;
    private final TipoVehiculoService tipos;
    private final JSpinner numero=new JSpinner(new SpinnerNumberModel(1,1,Integer.MAX_VALUE,1));
    private final JComboBox<String> tipo=new JComboBox<>();
    private final DefaultTableModel modelo=TemaVisual.modeloConsulta(new String[]{"Número","Tipo de vehículo","Estado"},0);
    private final JTable tabla=new JTable(modelo);
    private final JLabel mensaje=new JLabel("Los espacios nuevos se registran libres.");
    private final JButton guardar=new JButton("Crear espacio"), actualizar=new JButton("Guardar cambios"),
            mantenimiento=new JButton("Poner en mantenimiento"), habilitar=new JButton("Habilitar"),
            eliminar=new JButton("Eliminar"), limpiar=new JButton("Limpiar"), recargar=new JButton("Actualizar listado");
    private List<Espacio> espacios=List.of();
    private Espacio seleccionado;

    public EspacioView() { this(new EspacioController(),new TipoVehiculoService()); }
    EspacioView(EspacioController controller,TipoVehiculoService tipos) {
        this.controller=controller;this.tipos=tipos;
        numero.setName("espacio-numero");tipo.setName("espacio-tipo");tabla.setName("tabla-espacios");
        numero.setEditor(new JSpinner.NumberEditor(numero,"#"));
        JPanel formulario=TemaVisual.tarjeta();
        formulario.add(TemaVisual.titulo("Crear / editar espacio"),BorderLayout.NORTH);
        JPanel campos=rejilla(2);campos.add(TemaVisual.campo("Número del espacio",numero));
        campos.add(TemaVisual.campo("Tipo de vehículo",tipo));formulario.add(campos,BorderLayout.CENTER);
        JPanel pie=new JPanel(new BorderLayout(0,12));pie.setOpaque(false);pie.add(mensaje,BorderLayout.NORTH);
        JPanel botones=rejilla(3);
        JButton[] todos={guardar,actualizar,limpiar,mantenimiento,habilitar,eliminar};
        String[] nombres={"crear-espacio","actualizar-espacio","limpiar-espacio","mantenimiento-espacio","habilitar-espacio","eliminar-espacio"};
        for(int i=0;i<todos.length;i++) {todos[i].setName(nombres[i]);botones.add(todos[i]);}
        pie.add(botones,BorderLayout.CENTER);formulario.add(pie,BorderLayout.SOUTH);
        TemaVisual.accionPrincipal(guardar);TemaVisual.accionDestructiva(eliminar);
        guardar.addActionListener(e->operar(()->controller.crear(datos()),"Espacio creado."));
        actualizar.addActionListener(e->operar(()->controller.actualizar(datos()),"Espacio actualizado."));
        mantenimiento.addActionListener(e->operar(()->controller.cambiarEstado(idSeleccionado(),true),"Espacio en mantenimiento."));
        habilitar.addActionListener(e->operar(()->controller.cambiarEstado(idSeleccionado(),false),"Espacio habilitado."));
        eliminar.addActionListener(e->{
            if(seleccionado!=null && JOptionPane.showConfirmDialog(this,"¿Eliminar el espacio "+seleccionado.getNumero()+"?",
                    "Eliminar espacio",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)
                operar(()->controller.eliminar(idSeleccionado()),"Espacio eliminado.");
        });
        limpiar.addActionListener(e->limpiar());recargar.setName("recargar-espacios");recargar.addActionListener(e->refrescar());
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) seleccionar();});
        add(formulario,BorderLayout.NORTH);
        JPanel listado=listadoResponsable("Espacios del parqueadero",tabla,"espacio",()->espacios.get(tabla.convertRowIndexToModel(tabla.getSelectedRow())).getIdEspacio(),120,250,200);
        JPanel cabecera=(JPanel)((BorderLayout)listado.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        JPanel herramientas=new JPanel(new BorderLayout());herramientas.setOpaque(false);
        herramientas.add(TemaVisual.titulo("Espacios del parqueadero"),BorderLayout.WEST);herramientas.add(recargar,BorderLayout.EAST);
        cabecera.add(herramientas,BorderLayout.NORTH);add(listado,BorderLayout.CENTER);refrescar();
    }
    private int idSeleccionado() {
        if(seleccionado==null) throw new IllegalArgumentException("Selecciona un espacio del listado.");
        return seleccionado.getIdEspacio();
    }
    private Espacio datos() {
        try {numero.commitEdit();} catch(java.text.ParseException e) {throw new IllegalArgumentException("Escribe un número entero positivo.");}
        Espacio e=new Espacio();e.setNumero((Integer)numero.getValue());e.setTipo((String)tipo.getSelectedItem());
        if(seleccionado!=null) e.setIdEspacio(seleccionado.getIdEspacio());return e;
    }
    private void operar(Runnable accion,String exito) {
        try {accion.run();refrescar();mensaje.setText(exito);}
        catch(RuntimeException e) {refrescar();JOptionPane.showMessageDialog(this,e.getMessage(),"Revisa el espacio",JOptionPane.WARNING_MESSAGE);}
    }
    public void refrescar() {
        tabla.clearSelection();seleccionado=null;modelo.setRowCount(0);espacios=List.of();tipo.removeAllItems();
        try {
            tipos.listar().forEach(t->tipo.addItem(t.getNombre()));
            espacios=controller.listar();
            for(Espacio e:espacios) modelo.addRow(new Object[]{e.getNumero(),e.getTipo(),e.getEstado()});
            limpiar();
        } catch(RuntimeException e) {mensaje.setText("No se pudieron cargar los espacios. Actualiza el listado.");guardar.setEnabled(false);estadoBotones();}
    }
    private void limpiar() {
        tabla.clearSelection();seleccionado=null;numero.setValue(1);if(tipo.getItemCount()>0) tipo.setSelectedIndex(0);
        guardar.setEnabled(tipo.getItemCount()>0);
        mensaje.setText(tipo.getItemCount()==0 ? "Carga tipos de vehículo para crear espacios." : "Los espacios nuevos se registran libres.");estadoBotones();
    }
    private void seleccionar() {
        int fila=tabla.getSelectedRow();seleccionado=fila<0 ? null : espacios.get(tabla.convertRowIndexToModel(fila));
        if(seleccionado!=null) {
            numero.setValue(seleccionado.getNumero());tipo.setSelectedIndex(-1);
            for(int i=0;i<tipo.getItemCount();i++) if(tipo.getItemAt(i).equals(seleccionado.getTipo())) tipo.setSelectedIndex(i);
            mensaje.setText("Espacio "+seleccionado.getNumero()+" · "+seleccionado.getEstado());
        }
        estadoBotones();
    }
    private void estadoBotones() {
        String estado=seleccionado==null ? "" : String.valueOf(seleccionado.getEstado()).trim().toLowerCase(Locale.ROOT);
        boolean libre=estado.equals("libre") || estado.equals("disponible"), reparacion=estado.equals("mantenimiento");
        actualizar.setEnabled(libre);mantenimiento.setEnabled(libre);habilitar.setEnabled(reparacion);eliminar.setEnabled(libre || reparacion);
        numero.setEnabled(seleccionado==null || libre);tipo.setEnabled(seleccionado==null || libre);
        guardar.setEnabled(seleccionado==null && tipo.getItemCount()>0);
    }
}
