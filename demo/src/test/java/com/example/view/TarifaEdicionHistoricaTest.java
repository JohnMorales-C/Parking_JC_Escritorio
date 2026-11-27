package com.example.view;
import com.example.controller.TarifaController;
import com.example.model.*;
import com.example.service.TipoVehiculoService;
import java.util.List;
import javax.swing.*;
public class TarifaEdicionHistoricaTest {
 static void check(boolean v,String m){if(!v)throw new AssertionError(m);}
 @SuppressWarnings("unchecked") static <T>T field(Object v,String n){try{var f=v.getClass().getDeclaredField(n);f.setAccessible(true);return(T)f.get(v);}catch(Exception e){throw new RuntimeException(e);}}
 static void edit(TarifaView v){try{var m=TarifaView.class.getDeclaredMethod("editarSeleccionada");m.setAccessible(true);m.invoke(v);}catch(Exception e){throw new RuntimeException(e);}}
 public static void main(String[] args)throws Exception{
  SwingUtilities.invokeAndWait(()->{
   Tarifa a=new Tarifa();a.setIdTarifa(9);a.setAnio(2020);a.setIdTipo(3);a.setTipoCobro("HORA");a.setHorasBase(2);a.setValorBase(5000);a.setValorHoraAdicional(2000);a.setEstado("CADUCADA");a.setDescripcion("Usada");a.setUtilizada(true);
   Tarifa b=new Tarifa();b.setIdTarifa(10);b.setAnio(2026);b.setIdTipo(3);b.setTipoCobro("DIA");b.setHorasBase(2);b.setValorBase(25000);b.setEstado("VIGENTE");b.setUtilizada(false);
   TipoVehiculo type=new TipoVehiculo();type.setIdTipo(3);type.setNombre("Carro");
   TarifaView view=new TarifaView(new TarifaController(){public List<Tarifa> listarTarifas(){return List.of(a,b);}},new TipoVehiculoService(){public List<TipoVehiculo> listar(){return List.of(type);}});
   JTable table=field(view,"tablaTarifas");table.setRowSelectionInterval(0,0);edit(view);
   check(TarifaEdicionHistoricaTest.<JTextField>field(view,"txtValorBase").isEnabled()&&TarifaEdicionHistoricaTest.<JComboBox<?>>field(view,"comboEstado").isEnabled(),"Precio y vigencia editables en usada");
   check(!TarifaEdicionHistoricaTest.<JSpinner>field(view,"spinnerAnio").isEnabled(),"Año protegido cuando tiene cobros");
   table.setRowSelectionInterval(1,1);edit(view);check(TarifaEdicionHistoricaTest.<JTextField>field(view,"txtValorBase").isEnabled(),"Permite editar tarifa no usada");
   TarifaEdicionHistoricaTest.<JButton>field(view,"btnLimpiar").doClick();check((int)field(view,"tarifaEditada")==-1&&TarifaEdicionHistoricaTest.<JSpinner>field(view,"spinnerAnio").isEnabled(),"Limpiar recupera creacion");
   check(!TarifaEdicionHistoricaTest.<JComboBox<?>>field(view,"comboEstado").isEnabled()&&TarifaEdicionHistoricaTest.<JComboBox<?>>field(view,"comboEstado").getSelectedItem().equals("VIGENTE"),"Vigencia automática al crear");
   JComboBox<String> modalidad=field(view,"comboTipoCobro");
   for(String modo:List.of("HORA","DIA","MES")){
    modalidad.setSelectedItem(modo);
    JPanel importe=field(view,"campoValorBase");check(((JLabel)importe.getComponent(0)).getText().contains(modo.equals("DIA")?"día":modo.equals("MES")?"mes":"hora"),"Etiqueta del precio por modalidad");
   }
   check(table.getColumnCount()==8,"Columna adicional disponible para DIA/MES");
   modalidad.setSelectedItem("HORA");check(!TarifaEdicionHistoricaTest.<JPanel>field(view,"campoAdicional").isVisible(),"HORA no muestra adicionales");
   for(String modo:List.of("DIA","MES")){modalidad.setSelectedItem(modo);check(TarifaEdicionHistoricaTest.<JPanel>field(view,"campoAdicional").isVisible(),"Adicional visible en "+modo);}
  });
  var service=new com.example.service.TarifaService();Ingreso i=new Ingreso();i.setFechaEntrada(java.time.LocalDateTime.of(2026,1,1,8,0));i.setFechaSalida(i.getFechaEntrada().plusMinutes(121));Tarifa t=new Tarifa();t.setTipoCobro("HORA");t.setHorasBase(2);t.setValorBase(5000);t.setValorHoraAdicional(.30);
  t.setValorBase(.30);check(service.calcularTotal(i,t)==.61,"Redondeo uniforme exacto por minuto");
  t.setValorBase(2000);i.setFechaSalida(i.getFechaEntrada().plusMinutes(90));check(service.calcularTotal(i,t)==3000,"Precio uniforme sin bloque inicial");
  System.out.println("OK: precio editable, identidad protegida, vigencia automática, limpieza y redondeo monetario.");
 }
}
