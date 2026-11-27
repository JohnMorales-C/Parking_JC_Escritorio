package com.example.view;
import com.example.controller.*;
import com.example.model.*;
import com.example.service.*;
import java.util.List;
import javax.swing.*;

/** Comprueba estado inicial por nombre, edición y limpieza, sin MySQL. */
public class EstadoInicialVehiculoTest {
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
 @SuppressWarnings("unchecked") static <T>T field(Object v,String n){try{var f=v.getClass().getDeclaredField(n);f.setAccessible(true);return(T)f.get(v);}catch(Exception e){throw new RuntimeException(e);}}
 public static void main(String[] args)throws Exception{
  SwingUtilities.invokeAndWait(()->{
   EstadoVehiculo inactive=new EstadoVehiculo();inactive.setIdEstado(17);inactive.setNombre("Inactivo");
   EstadoVehiculo active=new EstadoVehiculo();active.setIdEstado(23);active.setNombre("Activo");
   Vehiculo vehicle=new Vehiculo();vehicle.setIdVehiculo(1);vehicle.setPlaca("ACT123");vehicle.setIdEstado(17);
   VehiculoView view=new VehiculoView(new VehiculoController(){public List<Vehiculo> listarVehiculos(){return List.of(vehicle);}},new ClienteController(){public List<Cliente> listarClientes(){return List.of();}},new TipoVehiculoService(){public List<TipoVehiculo> listar(){return List.of();}},new MarcaService(){public List<Marca> listar(){return List.of();}},new ColorService(){public List<com.example.model.Color> listar(){return List.of();}},new EstadoVehiculoService(){public List<EstadoVehiculo> listar(){return List.of(inactive,active);}});
   JComboBox<?> state=field(view,"comboEstado");
   check(!state.isEnabled()&&state.getSelectedItem().toString().equals("Activo"),"Registro asigna Activo sin depender del primer ID");
   JTable table=field(view,"tablaVehiculos");table.setRowSelectionInterval(0,0);
   check(state.isEnabled()&&state.getSelectedItem().toString().equals("Inactivo"),"Edicion conserva estado existente y lo habilita");
   state.setSelectedIndex(1);check(state.getSelectedItem().toString().equals("Activo"),"Permite modificar al editar");
   EstadoInicialVehiculoTest.<JButton>field(view,"btnLimpiar").doClick();
   check(!state.isEnabled()&&state.getSelectedItem().toString().equals("Activo"),"Limpiar vuelve al estado inicial");
  });
  System.out.println("OK: Activo automatico, IDs variables, edicion y limpieza.");
 }
}
