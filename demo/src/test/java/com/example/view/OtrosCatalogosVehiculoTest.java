package com.example.view;
import com.example.controller.*;
import com.example.model.*;
import com.example.service.*;
import java.util.List;
import javax.swing.*;

/** Campos condicionales reales con servicios simulados, sin MySQL ni diálogos. */
public class OtrosCatalogosVehiculoTest {
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 @SuppressWarnings("unchecked") static <T>T field(Object o,String name){try{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return(T)f.get(o);}catch(Exception e){throw new RuntimeException(e);}}
 static void populate(VehiculoView view,Vehiculo v)throws Exception{var m=VehiculoView.class.getDeclaredMethod("completarOtrosCatalogos",Vehiculo.class);m.setAccessible(true);try{m.invoke(view,v);}catch(java.lang.reflect.InvocationTargetException e){if(e.getCause() instanceof IllegalArgumentException cause)throw cause;throw e;}}
 public static void main(String[] args)throws Exception{
  SwingUtilities.invokeAndWait(()->{
   Marca a=new Marca();a.setIdMarca(1);a.setNombre("Marca existente");Marca b=new Marca();b.setIdMarca(2);b.setNombre("Otra");
   com.example.model.Color c=new com.example.model.Color();c.setIdColor(1);c.setNombre("Azul");com.example.model.Color d=new com.example.model.Color();d.setIdColor(2);d.setNombre("Otro");
   VehiculoView view=new VehiculoView(new VehiculoController(){public List<Vehiculo> listarVehiculos(){return List.of();}},new ClienteController(){public List<Cliente> listarClientes(){return List.of();}},new TipoVehiculoService(){public List<TipoVehiculo> listar(){return List.of();}},new MarcaService(){public List<Marca> listar(){return List.of(a,b);}},new ColorService(){public List<com.example.model.Color> listar(){return List.of(c,d);}},new EstadoVehiculoService(){public List<EstadoVehiculo> listar(){return List.of();}});
   JComboBox<?> brands=field(view,"comboMarca"),colors=field(view,"comboColor");JTextField brand=field(view,"txtOtraMarca"),color=field(view,"txtOtroColor");
   check(!OtrosCatalogosVehiculoTest.<JPanel>field(view,"otraMarcaPanel").isVisible()&&!brand.isEnabled(),"Ocultar campo normal");
   brands.setSelectedIndex(1);colors.setSelectedIndex(1);check(brand.isEnabled()&&color.isEnabled(),"Mostrar campos Otros");
   try{populate(view,new Vehiculo());throw new AssertionError("Acepto vacio");}catch(IllegalArgumentException expected){}catch(Exception e){throw new RuntimeException(e);}
   brand.setText("  Marca   Nueva  ");color.setText("Gris perla");Vehiculo v=new Vehiculo();try{populate(view,v);}catch(Exception e){throw new RuntimeException(e);}
   check("Marca Nueva".equals(v.getOtraMarca())&&"Gris perla".equals(v.getOtroColor()),"Enviar nombres normalizados");
   brands.setSelectedIndex(0);colors.setSelectedIndex(0);check(brand.getText().isEmpty()&&color.getText().isEmpty()&&!brand.isEnabled(),"Descartar campos ocultos");
   try{populate(view,v);}catch(Exception e){throw new RuntimeException(e);}check(v.getOtraMarca()==null&&v.getOtroColor()==null,"No enviar nombres ocultos");
  });
  System.out.println("OK: campos condicionales de marca/color, validacion y nombres ocultos.");
 }
}
