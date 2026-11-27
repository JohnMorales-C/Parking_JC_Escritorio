package com.example.view;

import com.example.model.MetodoPago;
import com.example.service.MetodoPagoService;
import com.example.security.Sesion;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/** No se borran métodos: desactivarlos conserva los cobros históricos. */
public class MetodoPagoView extends VistaGestion {
    private final MetodoPagoService servicio=new MetodoPagoService();
    private final JTextField nombre=new JTextField(),descripcion=new JTextField();
    private final JCheckBox activo=new JCheckBox("Disponible para nuevos cobros",true);
    private final JLabel mensaje=new JLabel();
    private final JButton guardar=new JButton("Guardar método"),limpiar=new JButton("Nuevo / Limpiar"),recargar=new JButton("Actualizar listado");
    private final DefaultTableModel modelo=new DefaultTableModel(new String[]{"Nombre","Descripción","Estado"},0) {
        public boolean isCellEditable(int fila,int columna) {return false;}
    };
    private final JTable tabla=new JTable(modelo);
    private List<MetodoPago> metodos=List.of();
    private int seleccionado;
    public MetodoPagoView() {
        Sesion.administrador();
        JPanel tarjeta=TemaVisual.tarjeta();tarjeta.add(TemaVisual.titulo("Métodos de pago"),BorderLayout.NORTH);
        JPanel campos=rejilla(2);nombre.setName("metodo-nombre");descripcion.setName("metodo-descripcion");activo.setName("metodo-activo");activo.setOpaque(false);
        campos.add(TemaVisual.campo("Nombre",nombre));campos.add(TemaVisual.campo("Descripción (opcional)",descripcion));campos.add(activo);
        tarjeta.add(campos,BorderLayout.CENTER);
        guardar.setName("guardar-metodo");limpiar.setName("limpiar-metodo");recargar.setName("recargar-metodos");TemaVisual.accionPrincipal(guardar);
        JPanel pie=new JPanel(new BorderLayout(0,10));pie.setOpaque(false);pie.add(mensaje,BorderLayout.NORTH);pie.add(acciones(guardar,limpiar,recargar),BorderLayout.SOUTH);tarjeta.add(pie,BorderLayout.SOUTH);
        add(tarjeta,BorderLayout.NORTH);tabla.setName("tabla-metodos");tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(listadoResponsable("Medios de pago registrados",tabla,"metodo_pago",()->metodos.get(tabla.convertRowIndexToModel(tabla.getSelectedRow())).getIdMetodo(),180,360,120),BorderLayout.CENTER);
        tabla.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()) seleccionar();});
        limpiar.addActionListener(e->limpiar());recargar.addActionListener(e->refrescar());guardar.addActionListener(e->guardar());refrescar();
    }
    public void refrescar() {
        try {metodos=servicio.listar();modelo.setRowCount(0);for(MetodoPago m:metodos) modelo.addRow(new Object[]{m.getNombre(),m.getDescripcion(),m.isActivo()?"Activo":"Inactivo"});limpiar();}
        catch(RuntimeException e) {mensaje.setText("<html>"+LoginView.escapar(e.getMessage())+"</html>");guardar.setEnabled(false);}
    }
    private void seleccionar() {
        int fila=tabla.getSelectedRow();if(fila<0) return;
        MetodoPago m=metodos.get(tabla.convertRowIndexToModel(fila));seleccionado=m.getIdMetodo();nombre.setText(m.getNombre());descripcion.setText(m.getDescripcion());activo.setSelected(m.isActivo());
        mensaje.setText("<html>Al desactivar este método deja de ofrecerse en nuevas salidas. Los cobros anteriores se conservan.</html>");
    }
    private void limpiar() {seleccionado=0;tabla.clearSelection();nombre.setText("");descripcion.setText("");activo.setSelected(true);guardar.setEnabled(true);mensaje.setText("<html>Crea un método o selecciona una fila para editarlo. Desactiva los que ya no utilices.</html>");}
    private void guardar() {
        if(seleccionado>0 && !activo.isSelected() && JOptionPane.showConfirmDialog(this,"El método no estará disponible para nuevas salidas. ¿Continuar?","Desactivar método",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        try {
            MetodoPago m=new MetodoPago();m.setIdMetodo(seleccionado);m.setNombre(nombre.getText());m.setDescripcion(descripcion.getText());m.setActivo(activo.isSelected());
            servicio.guardar(m);refrescar();mensaje.setText("Método de pago guardado correctamente.");
        } catch(RuntimeException e) {mensaje.setText("<html>"+LoginView.escapar(e.getMessage())+"</html>");}
    }
}
