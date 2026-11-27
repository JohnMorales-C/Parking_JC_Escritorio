package com.example.view;

import com.example.dao.*;
import com.example.model.*;
import com.example.security.AccesoService;
import com.example.service.TarifaService;
import java.time.LocalDateTime;

/** Usar solo con la base temporal de probar_adicionales_periodo.php. */
public final class AdicionalPeriodoIntegracionTest {
 public static void main(String[] args)throws Exception {
  if(!System.getProperty("parqueadero.jdbc.url","").matches("jdbc:mysql://localhost:3306/parqueadero_tarifas_qa_[a-f0-9]{12}"))throw new IllegalStateException("Solo QA");
  new AccesoService().ingresar("qa_admin","TarifasQA2026!".toCharArray());TarifaService service=new TarifaService();
  Tarifa dia=service.listar().stream().filter(t->t.getIdTarifa()==Integer.parseInt(args[0])).findFirst().orElseThrow();
  dia.setValorHoraAdicional(2000);service.actualizar(dia);
  if(service.listar().stream().filter(t->t.getIdTarifa()==dia.getIdTarifa()).findFirst().orElseThrow().getValorHoraAdicional()!=2000)throw new AssertionError("Java descartó el adicional");
  Ingreso entry=new Ingreso();entry.setFechaEntrada(LocalDateTime.of(2026,1,31,8,0));
  long[] mins={0,1439,1440,1441,1470,1500,2880};double[] expected={25000,25000,25000,25033.33,26000,27000,73000};
  for(int i=0;i<mins.length;i++){entry.setFechaSalida(entry.getFechaEntrada().plusMinutes(mins[i]));if(service.calcularTotal(entry,dia)!=expected[i])throw new AssertionError("DIA Java "+mins[i]);}
  Tarifa mes=service.listar().stream().filter(t->t.getIdTarifa()==Integer.parseInt(args[1])).findFirst().orElseThrow();
  long[] meses={43199,43200,43201,43230,43260,44640};double[] amounts={300000,300000,300033.33,301000,302000,348000};
  for(int i=0;i<meses.length;i++){entry.setFechaSalida(entry.getFechaEntrada().plusMinutes(meses[i]));if(service.calcularTotal(entry,mes)!=amounts[i])throw new AssertionError("MES Java "+meses[i]);}
  dia.setValorHoraAdicional(.30);entry.setFechaSalida(entry.getFechaEntrada().plusMinutes(1441));if(service.calcularTotal(entry,dia)!=25000.01)throw new AssertionError("Redondeo adicional");
  var old=new IngresoDAO().obtener(Integer.parseInt(args[2]));if(old.getTotal()!=25000||!old.getCobroHistorico().reglaCalculo().equals("FIJO"))throw new AssertionError("Reinterpretó día anterior");
  var saved=new IngresoDAO().obtener(Integer.parseInt(args[3]));if(saved.getTotal()!=27000||!saved.getCobroHistorico().tieneAdicionalPeriodo()||saved.getCobroHistorico().minutosAdicionales()!=30||saved.getCobroHistorico().valorHoraAdicional().doubleValue()!=4000)throw new AssertionError("Histórico del adicional alterado");
  TarifaEdicionHistoricaTest.main(new String[0]);System.out.println("Java: períodos, adicionales, edición e histórico: OK");
 }
}
