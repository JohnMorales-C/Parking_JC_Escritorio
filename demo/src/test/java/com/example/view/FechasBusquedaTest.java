package com.example.view;

import java.time.LocalDateTime;
import javax.swing.*;

/** Presentación y búsqueda sin depender de la configuración regional del equipo ni de MySQL. */
public final class FechasBusquedaTest {
 public static void main(String[] args)throws Exception {
  String[] dias={"lunes","martes","miércoles","jueves","viernes","sábado","domingo"};
  for(int i=0;i<7;i++)if(!FechaPresentacion.mostrar(LocalDateTime.of(2026,11,2+i,8,30)).equals(dias[i]+", "+String.format("%02d",2+i)+"/11/2026 08:30:00"))throw new AssertionError("Día "+i);
  SwingUtilities.invokeAndWait(()->{
   IngresoView v=new IngresoView(new com.example.controller.IngresoController(){
    public java.util.List<com.example.model.Ingreso> listarIngresos(){var i=new com.example.model.Ingreso();i.setIdIngreso(73);i.setIdVehiculo(21);i.setFechaEntrada(LocalDateTime.of(2026,10,4,9,30));return java.util.List.of(i);}
   },new IngresoViewSmokeTest.Catalogos());
   JTextField buscar=(JTextField)IngresoViewSmokeTest.buscar(v,"buscar-movimientos");JTable tabla=(JTable)IngresoViewSmokeTest.buscar(v,"tabla-ingresos");
   for(String term:new String[]{"domingo","04/10/2026","2026-10-04","abc123"}){buscar.setText(term);if(tabla.getRowCount()!=1)throw new AssertionError(term);}
   buscar.setText("lunes");if(tabla.getRowCount()!=0)throw new AssertionError("Día incorrecto");buscar.setText("");if(tabla.getRowCount()!=1)throw new AssertionError("Limpiar");
  });
  BusquedaIncidentesTest.main(args);
  System.out.println("OK: siete días en español, fechas visibles/ISO y búsquedas de ingresos e incidentes.");
 }
}
