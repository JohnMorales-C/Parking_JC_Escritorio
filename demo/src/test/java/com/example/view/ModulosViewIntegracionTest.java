package com.example.view;

import com.example.IntegracionDB;
import com.example.config.ConexionDB;
import javax.swing.*;
import java.awt.*;
import java.sql.*;
import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

/** Formularios reales contra el esquema aislado; datos ficticios y capturas sin datos habituales. */
public class ModulosViewIntegracionTest {
    static void exigir(boolean ok,String mensaje) { if(!ok) throw new AssertionError(mensaje); }
    static String valor(String sql) {
        try(Connection c=ConexionDB.conectar()) {
            if(c==null || !IntegracionDB.PRUEBAS.equals(c.getCatalog())) throw new IllegalStateException("Solo base aislada");
            try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)) { exigir(r.next(),"Consulta sin fila");return r.getString(1); }
        } catch(SQLException e) { throw new RuntimeException(e); }
    }
    static void pulsar(Object vista,String boton) { GestionViewSmokeTest.pulsar(vista,boton,JOptionPane.OK_OPTION); }
    static void texto(Object vista,String campo,String texto) { ModulosViewIntegracionTest.<javax.swing.text.JTextComponent>campo(vista,campo).setText(texto); }
    static <T> T campo(Object vista,String campo) { return GestionViewSmokeTest.campo(vista,campo); }
    static void entrada(IngresoView vista,String boton) {
        Timer timer=new Timer(150,e->{ for(Window w:Window.getWindows()) if(w instanceof JDialog) {
            Component metodo=IngresoViewSmokeTest.buscar(w,"salida-metodo");
            if(metodo instanceof JComboBox<?> combo && combo.getItemCount()>0) combo.setSelectedIndex(0);
            GestionViewSmokeTest.cerrar(w,JOptionPane.OK_OPTION);w.dispose();
        } });
        timer.start();
        try { ((JButton)IngresoViewSmokeTest.buscar(vista,boton)).doClick(); }
        finally { timer.stop(); }
    }
    static void capturar(JFrame frame,String nombre) {
        frame.validate();
        try {
            Container c=frame.getContentPane();BufferedImage imagen=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
            Graphics2D g=imagen.createGraphics();c.printAll(g);g.dispose();
            Path dir=Path.of("target/modulos-funcionales");Files.createDirectories(dir);ImageIO.write(imagen,"png",dir.resolve(nombre+".png").toFile());
        } catch(Exception e) { throw new RuntimeException(e); }
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+IntegracionDB.PRUEBAS);
        String sufijo=Long.toString(System.currentTimeMillis(),36).toUpperCase();
        String documento="UI-"+sufijo, placa="U"+sufijo;
        try {
            SwingUtilities.invokeAndWait(()->{
                TemaVisual.instalar();JFrame frame=new JFrame("Prueba funcional — datos ficticios");
                frame.setSize(1100,800);frame.setVisible(true);
                ClienteView clientes=new ClienteView();frame.setContentPane(new JScrollPane(clientes));frame.validate();
                texto(clientes,"txtNombre","Cliente UI ficticio");texto(clientes,"txtDocumento",documento);
                texto(clientes,"txtCorreo","ui@example.com");pulsar(clientes,"btnGuardar");
                int idCliente=Integer.parseInt(valor("SELECT id_cliente FROM cliente WHERE documento='"+documento+"'"));
                JTable tabla=campo(clientes,"tablaClientes");
                for(int fila=0;fila<tabla.getRowCount();fila++) if((int)tabla.getValueAt(fila,0)==idCliente) tabla.setRowSelectionInterval(fila,fila);
                texto(clientes,"txtNombre","Cliente UI actualizado");pulsar(clientes,"btnActualizar");
                exigir(valor("SELECT nombre FROM cliente WHERE id_cliente="+idCliente).equals("Cliente UI actualizado"),"Actualizar desde interfaz");
                capturar(frame,"clientes");

                VehiculoView vehiculos=new VehiculoView();frame.setContentPane(new JScrollPane(vehiculos));frame.validate();
                JComboBox<?> comboCliente=campo(vehiculos,"comboCliente");
                for(int i=0;i<comboCliente.getItemCount();i++) if(comboCliente.getItemAt(i).toString().equals("Cliente UI actualizado · "+documento)) comboCliente.setSelectedIndex(i);
                texto(vehiculos,"txtPlaca",placa);pulsar(vehiculos,"btnGuardar");
                int idVehiculo=Integer.parseInt(valor("SELECT id_vehiculo FROM vehiculo WHERE placa='"+placa+"'"));
                JTable tv=campo(vehiculos,"tablaVehiculos");
                for(int fila=0;fila<tv.getRowCount();fila++) if((int)tv.getValueAt(fila,0)==idVehiculo) tv.setRowSelectionInterval(fila,fila);
                exigir(comboCliente.getSelectedItem().toString().equals("Cliente UI actualizado · "+documento),"Recuperar cliente por ID y mostrar documento");
                JComboBox<?> marcas=campo(vehiculos,"comboMarca"), colores=campo(vehiculos,"comboColor"), estados=campo(vehiculos,"comboEstado");
                marcas.setSelectedIndex(1);colores.setSelectedIndex(1);estados.setSelectedIndex(1);pulsar(vehiculos,"btnActualizar");
                for(int fila=0;fila<tv.getRowCount();fila++) if((int)tv.getValueAt(fila,0)==idVehiculo) tv.setRowSelectionInterval(fila,fila);
                exigir(marcas.getSelectedIndex()==1 && colores.getSelectedIndex()==1 && estados.getSelectedIndex()==1,"Recuperar relaciones guardadas");
                capturar(frame,"vehiculos");

                TarifaView tarifas=new TarifaView();frame.setContentPane(new JScrollPane(tarifas));frame.validate();
                texto(tarifas,"txtValorBase","1234.50");texto(tarifas,"txtDescripcion",documento);
                pulsar(tarifas,"btnGuardar");
                exigir(valor("SELECT codigo_tarifa FROM tarifa WHERE descripcion='"+documento+"'").matches("TAR-[0-9A-F]{16}"),"Generar código desde formulario");
                capturar(frame,"tarifas");

                IngresoView ingresos=new IngresoView();frame.setContentPane(new JScrollPane(ingresos));frame.validate();
                JComboBox<?> placas=(JComboBox<?>)IngresoViewSmokeTest.buscar(ingresos,"entrada-vehiculo");
                for(int i=0;i<placas.getItemCount();i++) if(placas.getItemAt(i).toString().equals(placa)) placas.setSelectedIndex(i);
                ((JComboBox<?>)IngresoViewSmokeTest.buscar(ingresos,"entrada-espacio")).setSelectedIndex(0);
                entrada(ingresos,"registrar-entrada");
                int idIngreso=Integer.parseInt(valor("SELECT id_ingreso FROM ingreso WHERE id_vehiculo="+idVehiculo+" AND fecha_salida IS NULL"));
                JTable ti=(JTable)IngresoViewSmokeTest.buscar(ingresos,"tabla-ingresos");
                for(int fila=0;fila<ti.getRowCount();fila++) if((int)ti.getValueAt(fila,0)==idIngreso) ti.setRowSelectionInterval(fila,fila);
                entrada(ingresos,"registrar-salida");
                exigir(valor("SELECT total FROM ingreso WHERE id_ingreso="+idIngreso).equals("0.00"),"Estadía menor de un minuto: sin bloque mínimo");
                exigir(valor("SELECT COUNT(*) FROM ingreso WHERE id_ingreso="+idIngreso+" AND fecha_salida IS NOT NULL AND id_tarifa IS NOT NULL").equals("1"),"Cerrar movimiento desde interfaz");
                capturar(frame,"ingresos");
            });
            Files.writeString(Path.of("target/integracion-ui-ok.txt"),"Cuatro formularios probados con MySQL aislado; selección de tarifa y datos internos comprobados.");
            System.out.println("OK: los cuatro formularios guardan y recuperan datos reales en la base aislada, incluida salida con tarifa confirmada.");
        } finally { SwingUtilities.invokeAndWait(()->{for(Window w:Window.getWindows()) w.dispose();}); }
    }
}
