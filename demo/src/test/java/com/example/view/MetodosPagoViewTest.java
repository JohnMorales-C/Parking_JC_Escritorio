package com.example.view;

import com.example.IntegracionDB;
import com.example.model.*;
import com.example.service.*;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;

/** Pantalla administrativa y confirmacion de cobro reales, solo base aislada. */
public class MetodosPagoViewTest {
    static void exigir(boolean ok,String mensaje) {if(!ok) throw new AssertionError(mensaje);}
    static Component buscar(Container c,String nombre) {return IngresoViewSmokeTest.buscar(c,nombre);}
    static void click(Container c,String nombre) {((AbstractButton)buscar(c,nombre)).doClick();}
    static void texto(Container c,String nombre,String valor) {((javax.swing.text.JTextComponent)buscar(c,nombre)).setText(valor);}
    static void seleccionar(JTable tabla,int columna,Object valor) {
        for(int i=0;i<tabla.getRowCount();i++) if(valor.equals(tabla.getValueAt(i,columna))) {tabla.setRowSelectionInterval(i,i);return;}
        throw new AssertionError("Fila no encontrada");
    }
    static void foto(Container c,String nombre) {
        BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();
        try {Files.createDirectories(Path.of("target/metodos-pago"));ImageIO.write(img,"png",Path.of("target/metodos-pago",nombre+".png").toFile());} catch(Exception e) {throw new RuntimeException(e);}
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        try {
            SwingUtilities.invokeAndWait(()->{
                TemaVisual.instalar();JFrame frame=new JFrame("Prueba de pagos — datos ficticios");frame.setSize(1000,780);
                MetodoPagoView metodos=new MetodoPagoView();frame.setContentPane(new JScrollPane(metodos));frame.setVisible(true);
                String nombre="Pago UI "+Long.toString(System.nanoTime(),36);
                texto(metodos,"metodo-nombre",nombre);texto(metodos,"metodo-descripcion","Método ficticio de prueba");click(metodos,"guardar-metodo");
                JTable tabla=(JTable)buscar(metodos,"tabla-metodos");seleccionar(tabla,0,nombre);
                texto(metodos,"metodo-descripcion","Descripción actualizada");click(metodos,"guardar-metodo");
                seleccionar(tabla,0,nombre);exigir(tabla.getValueAt(tabla.getSelectedRow(),1).equals("Descripción actualizada"),"Editar metodo");
                ((JCheckBox)buscar(metodos,"metodo-activo")).setSelected(false);
                Timer confirmar=new Timer(150,e->{for(Window w:Window.getWindows()) if(w instanceof JDialog && w.isShowing()) {GestionViewSmokeTest.cerrar(w,JOptionPane.YES_OPTION);w.dispose();}});
                confirmar.start();try {click(metodos,"guardar-metodo");} finally {confirmar.stop();}
                seleccionar(tabla,0,nombre);exigir(tabla.getValueAt(tabla.getSelectedRow(),2).equals("Inactivo"),"Desactivar desde formulario");
                ((JCheckBox)buscar(metodos,"metodo-activo")).setSelected(true);click(metodos,"guardar-metodo");
                frame.validate();foto(frame.getContentPane(),"administracion");
                int metodo=new MetodoPagoService().activos().stream().filter(m->m.getNombre().equals(nombre)).findFirst().orElseThrow().getIdMetodo();
                int vehiculo=new VehiculoService().listar().stream().filter(v->v.getIdTipo()==1).findFirst().orElseThrow().getIdVehiculo();
                int espacio=new CatalogoIngresoService().espaciosDisponibles(vehiculo).get(0).id();
                Ingreso i=new Ingreso();i.setIdVehiculo(vehiculo);i.setIdEspacio(espacio);i.setFechaEntrada(java.time.LocalDateTime.now().minusHours(3));
                IngresoService servicio=new IngresoService();servicio.registrarIngreso(i);int movimiento=servicio.obtenerIngresoActivo(vehiculo).getIdIngreso();
                IngresoView ingresos=new IngresoView();frame.setContentPane(new JScrollPane(ingresos));frame.validate();
                JTable movimientos=(JTable)buscar(ingresos,"tabla-ingresos");seleccionar(movimientos,0,movimiento);
                AtomicInteger intentos=new AtomicInteger();
                Timer cancelar=new Timer(200,e->{for(Window w:Window.getWindows()) if(w instanceof JDialog d && w.isShowing()) {
                    Component pago=buscar(d,"salida-metodo");if(pago instanceof JComboBox<?> combo) {
                        exigir(combo.getSelectedIndex()==-1,"Metodo requiere eleccion explicita");
                        int paso=intentos.getAndIncrement();GestionViewSmokeTest.cerrar(d,paso==0?JOptionPane.OK_OPTION:JOptionPane.CANCEL_OPTION);d.dispose();
                    }
                }});
                cancelar.start();try {click(ingresos,"registrar-salida");} finally {cancelar.stop();}
                exigir(intentos.get()==2 && servicio.obtener(movimiento).getFechaSalida()==null,"Sin seleccion y cancelacion no cobran");
                Timer cobrar=new Timer(200,e->{for(Window w:Window.getWindows()) if(w instanceof JDialog d && w.isShowing()) {
                    Component pago=buscar(d,"salida-metodo");if(pago instanceof JComboBox<?> combo) {
                        for(int x=0;x<combo.getItemCount();x++) if(((MetodoPago)combo.getItemAt(x)).getIdMetodo()==metodo) combo.setSelectedIndex(x);
                        foto(d.getContentPane(),"confirmar-salida");
                    }
                    GestionViewSmokeTest.cerrar(d,JOptionPane.OK_OPTION);d.dispose();
                }});
                cobrar.start();try {click(ingresos,"registrar-salida");} finally {cobrar.stop();}
                exigir(servicio.obtener(movimiento).getIdMetodo()==metodo,"Metodo seleccionado persistido");
                seleccionar(movimientos,0,movimiento);exigir(movimientos.getValueAt(movimientos.getSelectedRow(),6).equals(nombre),"Metodo legible en listado");
                frame.validate();foto(frame.getContentPane(),"historial");
            });
            System.out.println("OK: crear/editar/desactivar/reactivar metodo, seleccion obligatoria, cancelar sin cobro, confirmar con metodo y consulta historica.");
        } finally {SwingUtilities.invokeAndWait(()->{for(Window w:Window.getWindows()) w.dispose();});}
    }
}
