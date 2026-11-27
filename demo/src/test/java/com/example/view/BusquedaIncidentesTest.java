package com.example.view;

import com.example.controller.IncidenteController;
import com.example.model.*;
import java.time.LocalDateTime;
import java.util.*;
import javax.swing.*;

/** Filtros combinados y detalle tras filtrar/ordenar, sin tocar MySQL. */
public final class BusquedaIncidentesTest {
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 private static Incidente incidente(int id,int visita,String placa,String tipo,String texto){
  Incidente i=new Incidente();i.setIdIncidente(id);i.setIdIngreso(visita);i.setPlaca(placa);i.setTipo(tipo);i.setDescripcion(texto);i.setFecha(LocalDateTime.of(2026,11,15,8,0));i.setFechaEntrada(i.getFecha());return i;
 }
 public static void main(String[] args)throws Exception{
  SwingUtilities.invokeAndWait(()->{
   List<Incidente> data=new ArrayList<>(List.of(incidente(1,10,"ABC123","Rayón","Puerta [A]"),incidente(2,20,"ABC123","Objeto","Bolso"),incidente(3,10,"XYZ789","Golpe","Retrovisor")));
   data.get(0).setFechaEntrada(LocalDateTime.of(2026,11,16,8,0));data.get(2).setFechaEntrada(data.get(0).getFechaEntrada());data.get(1).setFechaEntrada(LocalDateTime.of(2026,11,18,8,0));
   IncidenteView view=new IncidenteView(new IncidenteController(){
    public List<OpcionIngreso> movimientos(){return List.of(new OpcionIngreso(10,"Visita 10"),new OpcionIngreso(20,"Visita 20"));}
    public List<Incidente> listar(Integer visita){return data.stream().filter(i->visita==null||i.getIdIngreso()==visita).toList();}
   });
   JTextField buscar=(JTextField)IngresoViewSmokeTest.buscar(view,"buscar-incidentes");JTable tabla=(JTable)IngresoViewSmokeTest.buscar(view,"tabla-incidentes");
   buscar.setText("abc123");check(tabla.getRowCount()==2,"Placa en dos visitas");
   buscar.setText("lunes");check(tabla.getRowCount()==2,"Día de entrada en dos incidentes");
   buscar.setText("miercoles");check(tabla.getRowCount()==1,"Miércoles sin tilde");
   buscar.setText("18/11/2026");check(tabla.getRowCount()==1,"Fecha visible");
   buscar.setText("2026-11-18");check(tabla.getRowCount()==1,"Conservar fecha ISO");
   buscar.setText("  rAyÓN  ");check(tabla.getRowCount()==1,"Tipo y mayúsculas");
   buscar.setText("[A]");check(tabla.getRowCount()==1,"Descripción literal con corchetes");
   buscar.setText(".");check(tabla.getRowCount()==0,"No interpretar expresiones regulares");
   buscar.setText("");check(tabla.getRowCount()==3,"Borrar recupera todos los resultados");
   ((JComboBox<?>)IngresoViewSmokeTest.buscar(view,"incidente-movimiento")).setSelectedIndex(0);((JButton)IngresoViewSmokeTest.buscar(view,"filtrar-incidentes")).doClick();
   buscar.setText("ABC");check(tabla.getRowCount()==1,"Combinar búsqueda y visita");
   buscar.setText("golpe");tabla.getRowSorter().toggleSortOrder(3);tabla.setRowSelectionInterval(0,0);
   check(((JTextArea)IngresoViewSmokeTest.buscar(view,"detalle-incidente")).getText().equals("Retrovisor"),"Detalle del modelo correcto después de filtrar");
   data.add(incidente(4,10,"DEF456","Golpe","Retrovisor nuevo"));view.refrescar();
   check(buscar.getText().equals("golpe")&&tabla.getRowCount()==2,"Conservar búsqueda y visita al actualizar");
   ((JButton)IngresoViewSmokeTest.buscar(view,"todos-incidentes")).doClick();buscar.setText("");check(tabla.getRowCount()==4,"Quitar ambos filtros recupera el historial");
  });
  System.out.println("OK: placa/tipo/descripción, texto literal, visita combinada, detalle correcto y búsqueda conservada al actualizar.");
 }
}
