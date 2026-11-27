package com.example.view;

import com.example.dao.*;
import com.example.model.*;
import com.example.security.AccesoService;
import com.example.service.TarifaService;
import java.time.LocalDateTime;

public final class HoraUniformeIntegracionTest {
 public static void main(String[] args)throws Exception {
  if(!System.getProperty("parqueadero.jdbc.url","").matches("jdbc:mysql://localhost:3306/parqueadero_tarifas_qa_[a-f0-9]{12}"))throw new IllegalStateException("Solo QA");
  new AccesoService().ingresar("qa_admin","TarifasQA2026!".toCharArray());
  TarifaService service=new TarifaService();Tarifa t=service.listar().stream().filter(r->r.getIdTarifa()==Integer.parseInt(args[0])).findFirst().orElseThrow();
  Ingreso entry=new Ingreso();entry.setFechaEntrada(LocalDateTime.of(2026,1,1,8,0));
  int[] minutes={0,1,30,60,90,120,121};double[] expected={0,33.33,1000,2000,3000,4000,4033.33};
  for(int i=0;i<minutes.length;i++){entry.setFechaSalida(entry.getFechaEntrada().plusMinutes(minutes[i]));if(service.calcularTotal(entry,t)!=expected[i])throw new AssertionError("Precio Java para "+minutes[i]);}
  t.setValorBase(.30);entry.setFechaSalida(entry.getFechaEntrada().plusMinutes(121));if(service.calcularTotal(entry,t)!=.61)throw new AssertionError("Medio centavo");
  var saved=new IngresoDAO().obtener(Integer.parseInt(args[1]));if(saved.getTotal()!=7000||!saved.getCobroHistorico().reglaCalculo().equals("ANTERIOR"))throw new AssertionError("Cambió un cobro anterior");
  TarifaEdicionHistoricaTest.main(new String[0]);
  System.out.println("Java: precio por minuto, redondeo e histórico anterior: OK");
 }
}
