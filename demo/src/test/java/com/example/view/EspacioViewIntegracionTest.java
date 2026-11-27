package com.example.view;

import com.example.IntegracionDB;
import com.example.service.EspacioService;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Botones reales con datos ficticios en la base aislada. */
public class EspacioViewIntegracionTest {
    static EspacioView vista;
    static Component buscar(String nombre) {return IngresoViewSmokeTest.buscar(vista,nombre);}
    static void exigir(boolean ok,String texto) {if(!ok) throw new AssertionError(texto);}
    static void pulsar(String nombre) {((JButton)buscar(nombre)).doClick();}
    static void seleccionar(int numero) {
        JTable tabla=(JTable)buscar("tabla-espacios");
        for(int i=0;i<tabla.getRowCount();i++) if((int)tabla.getValueAt(i,0)==numero) {tabla.setRowSelectionInterval(i,i);return;}
        throw new AssertionError("Espacio ausente del listado");
    }
    static void eliminar(int respuesta) {
        Timer timer=new Timer(120,e->{for(Window w:Window.getWindows()) if(w instanceof JDialog) {GestionViewSmokeTest.cerrar(w,respuesta);w.dispose();}});
        timer.start();try {pulsar("eliminar-espacio");}finally {timer.stop();}
    }
    public static void main(String[] args) throws Exception {
        com.example.IntegracionDB.iniciarSesionPruebas();
        System.setProperty("parqueadero.jdbc.url","jdbc:mysql://localhost:3306/"+IntegracionDB.PRUEBAS);
        try(var c=IntegracionDB.conectar()) {exigir(IntegracionDB.PRUEBAS.equals(c.getCatalog()),"Solo base de pruebas");}
        int numero=new EspacioService().listar().stream().mapToInt(e->e.getNumero()).max().orElse(0)+10;
        JFrame[] frame=new JFrame[1];
        try {
            SwingUtilities.invokeAndWait(()->{
                TemaVisual.instalar();vista=new EspacioView();frame[0]=new JFrame("Espacios — datos de prueba");
                frame[0].add(new JScrollPane(vista));frame[0].setSize(1000,780);frame[0].setVisible(true);
                exigir(!((JButton)buscar("actualizar-espacio")).isEnabled(),"Edición requiere selección");
                JSpinner campo=(JSpinner)buscar("espacio-numero");
                ((JSpinner.DefaultEditor)campo.getEditor()).getTextField().setText(Integer.toString(numero));
                pulsar("crear-espacio");seleccionar(numero);
                exigir(!((JButton)buscar("crear-espacio")).isEnabled(),"Selección no se duplica como creación");
                campo.setValue(numero+1);pulsar("actualizar-espacio");seleccionar(numero+1);
                pulsar("mantenimiento-espacio");seleccionar(numero+1);
                exigir(!campo.isEnabled() && ((JButton)buscar("habilitar-espacio")).isEnabled(),"Mantenimiento protege edición");
                pulsar("habilitar-espacio");seleccionar(numero+1);
                eliminar(JOptionPane.NO_OPTION);seleccionar(numero+1);
            });
            for(int ancho:new int[]{1000,600}) {
                SwingUtilities.invokeAndWait(()->frame[0].setSize(ancho,780));
                SwingUtilities.invokeAndWait(()->frame[0].validate());
                SwingUtilities.invokeAndWait(()->frame[0].validate());
                SwingUtilities.invokeAndWait(()->{
                    GestionViewSmokeTest.comprobarRejillas(vista);
                    Container listado=buscar("tabla-espacios").getParent().getParent().getParent();
                    exigir(listado.getHeight() >= listado.getPreferredSize().height,"El listado no debe colapsar al reducir la ventana");
                    try {
                        Container c=frame[0].getContentPane();BufferedImage imagen=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
                        Graphics2D g=imagen.createGraphics();c.printAll(g);g.dispose();
                        Path dir=Path.of("target/espacios");Files.createDirectories(dir);ImageIO.write(imagen,"png",dir.resolve("espacios-"+ancho+".png").toFile());
                    }catch(Exception e){throw new RuntimeException(e);}
                });
            }
            SwingUtilities.invokeAndWait(()->eliminar(JOptionPane.YES_OPTION));
            exigir(new EspacioService().listar().stream().noneMatch(e->e.getNumero()==numero+1),"Eliminar desde formulario");
            System.out.println("OK: formulario de espacios, número tecleado, edición, mantenimiento, habilitar, cancelación, eliminación y dos tamaños.");
        } finally {SwingUtilities.invokeAndWait(()->{for(Window w:Window.getWindows())w.dispose();});}
    }
}
