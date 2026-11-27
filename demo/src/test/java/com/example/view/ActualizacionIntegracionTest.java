package com.example.view;

import com.example.dao.*;
import com.example.model.Cliente;
import com.example.security.AccesoService;
import java.awt.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Copia aislada: nunca ejecutar estas altas de prueba contra la base operativa. */
public final class ActualizacionIntegracionTest {
    public static void main(String[] args)throws Exception {
        if(!System.getProperty("parqueadero.jdbc.url","").matches("jdbc:mysql://localhost:3306/parqueadero_responsables_qa_[a-f0-9]{12}"))throw new IllegalStateException("Solo QA");
        new AccesoService().ingresar("qa_operador","ResponsablesQA2026!".toCharArray());
        VersionDatosDAO version=new VersionDatosDAO();String antes=version.consultar();
        Cliente c=new Cliente();c.setNombre("Cliente cambio Java");c.setDocumento("QA-AUTO-JAVA");c.setTelefono("");c.setCorreo("");
        if(!new ClienteDAO().insertar(c)||antes.equals(version.consultar()))throw new AssertionError("No detecta cambios Java");
        String estable=version.consultar();if(!estable.equals(version.consultar()))throw new AssertionError("Lecturas generan cambios");
        SwingUtilities.invokeAndWait(ActualizacionIntegracionTest::probarEstado);
        System.out.println("Revisión Java y conservación de borradores, IDs, filtros, selecciones y bajas: OK");
    }
    private static void probarEstado(){
        JPanel root=new JPanel();JTextField borrador=new JTextField("Texto sin guardar"),buscar=new JTextField("filtro conservado");
        JComboBox<String> opciones=new JComboBox<>(new String[]{"Carro","Moto"});opciones.setSelectedItem("Moto");
        JSpinner cantidad=new JSpinner(new SpinnerNumberModel(9,1,100,1));JCheckBox activo=new JCheckBox("Activo",false);
        JPasswordField clave=new JPasswordField("clave-en-curso");JButton guardar=new JButton("Guardar"),limpiar=new JButton("Limpiar");
        DefaultTableModel modelo=new DefaultTableModel(new Object[][]{{10,"A"},{20,"B"}},new String[]{"ID","Nombre"});JTable tabla=new JTable(modelo);
        tabla.putClientProperty("actualizacion.id",(java.util.function.IntSupplier)()->((Number)tabla.getValueAt(tabla.getSelectedRow(),0)).intValue());
        tabla.getSelectionModel().addListSelectionListener(e->{if(tabla.getSelectedRow()>=0)borrador.setText((String)tabla.getValueAt(tabla.getSelectedRow(),1));});
        for(Component x:new Component[]{borrador,buscar,opciones,cantidad,activo,clave,guardar,limpiar,tabla})root.add(x);
        tabla.setRowSelectionInterval(1,1);borrador.setText("Texto sin guardar");
        EstadoFormulario.conservar(root,()->{
            modelo.setRowCount(0);modelo.addRow(new Object[]{30,"Nuevo"});modelo.addRow(new Object[]{10,"A"});modelo.addRow(new Object[]{20,"Modificado"});
            borrador.setText("");buscar.setText("");opciones.removeAllItems();opciones.addItem("Moto");opciones.addItem("Carro");opciones.addItem("Bicicleta");cantidad.setValue(1);activo.setSelected(true);clave.setText("");
        });
        if(tabla.getSelectedRow()!=2||!borrador.getText().equals("Texto sin guardar")||!buscar.getText().equals("filtro conservado")||!opciones.getSelectedItem().equals("Moto")||!cantidad.getValue().equals(9)||activo.isSelected()||!Arrays.equals(clave.getPassword(),"clave-en-curso".toCharArray()))throw new AssertionError("Se perdió un borrador o selección por ID");
        EstadoFormulario.conservar(root,()->{modelo.setRowCount(0);modelo.addRow(new Object[]{30,"Nuevo"});opciones.removeAllItems();opciones.addItem("Carro");});
        if(tabla.getSelectedRow()!=-1||opciones.getSelectedIndex()!=-1||guardar.isEnabled()||!borrador.getText().equals("Texto sin guardar"))throw new AssertionError("Una baja reasignó datos o dejó habilitada la escritura");
        limpiar.doClick();if(!guardar.isEnabled())throw new AssertionError("Limpiar no permite reiniciar");
    }
}
