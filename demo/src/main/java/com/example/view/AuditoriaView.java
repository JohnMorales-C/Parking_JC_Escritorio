package com.example.view;
import com.example.dao.AuditoriaDAO;
import java.awt.BorderLayout;
import javax.swing.*;
import java.util.List;

/** Historial de solo lectura para Administrador. */
public final class AuditoriaView extends VistaGestion {
 private final AuditoriaDAO dao=new AuditoriaDAO();
 private final javax.swing.table.DefaultTableModel model=TemaVisual.modeloConsulta(new String[]{"Fecha","Usuario","Nombre","Perfil","Origen","Acción","Tabla","Registro"},0);
 private final JTable table=new JTable(model);
 private final JComboBox<String> filter=new JComboBox<>(new String[]{"Todas","cobro","cliente","vehiculo","espacio","tarifa","ingreso","incidente","metodo_pago","usuario","marca","color","rol","tipo_vehiculo","estado_vehiculo"});
 private List<AuditoriaDAO.Registro> rows=List.of();
 public AuditoriaView(){
  JPanel controls=TemaVisual.tarjeta();controls.add(TemaVisual.titulo("Auditoría de operaciones"),BorderLayout.NORTH);
  controls.add(TemaVisual.campo("Filtrar por tabla",filter),BorderLayout.CENTER);
  JButton refresh=new JButton("Actualizar"),details=new JButton("Ver cambios");
  refresh.addActionListener(e->refrescar());details.addActionListener(e->detalle());filter.addActionListener(e->refrescar());
  controls.add(acciones(refresh,details),BorderLayout.SOUTH);add(controls,BorderLayout.NORTH);
  table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);add(listado("Últimas 300 operaciones · solo lectura",table,155,125,170,150,95,95,135,85),BorderLayout.CENTER);refrescar();
 }
 public void refrescar(){try{rows=dao.listar(filter.getSelectedIndex()==0?null:(String)filter.getSelectedItem());model.setRowCount(0);for(var r:rows)model.addRow(new Object[]{r.fecha(),r.usuario(),r.nombre(),r.rol(),r.origen(),r.accion(),r.tabla(),r.id()});}catch(RuntimeException e){JOptionPane.showMessageDialog(this,e.getMessage(),"No se pudo consultar auditoría",JOptionPane.WARNING_MESSAGE);}}
 private void detalle(){int selected=table.getSelectedRow();if(selected<0){JOptionPane.showMessageDialog(this,"Selecciona una operación.");return;}var r=rows.get(table.convertRowIndexToModel(selected));JTextArea text=new JTextArea("Usuario: "+r.usuario()+" · "+r.nombre()+"\nPerfil: "+r.rol()+"\nOrigen: "+r.origen()+"\n\nANTES\n"+(r.antes()==null?"Sin registro previo":r.antes())+"\n\nDESPUÉS\n"+(r.despues()==null?"Registro eliminado":r.despues()),16,65);text.setEditable(false);text.setLineWrap(true);text.setWrapStyleWord(true);text.setCaretPosition(0);JOptionPane.showMessageDialog(this,new DesplazamientoAnidado(text),"Detalle de auditoría",JOptionPane.INFORMATION_MESSAGE);}
}
