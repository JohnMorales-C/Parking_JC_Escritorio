package com.example.view;

import com.example.IntegracionDB;
import com.example.controller.IncidenteController;
import com.example.model.*;
import com.example.service.IncidenteService;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Formularios reales en base aislada y estados vacio/error simulados. */
public class IncidenteViewTest {
    static void exigir(boolean ok,String mensaje) {if(!ok) throw new AssertionError(mensaje);}
    static Component buscar(Container c,String nombre) {return IngresoViewSmokeTest.buscar(c,nombre);}
    static void click(Container c,String nombre) {((AbstractButton)buscar(c,nombre)).doClick();}
    static void texto(Container c,String nombre,String valor) {((javax.swing.text.JTextComponent)buscar(c,nombre)).setText(valor);}
    static void foto(Container c,String nombre) {
        BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();
        try {Files.createDirectories(Path.of("target/incidentes"));ImageIO.write(img,"png",Path.of("target/incidentes",nombre+".png").toFile());}catch(Exception e) {throw new RuntimeException(e);}
    }
    public static void main(String[] args) throws Exception {
        IntegracionDB.iniciarSesionPruebas();
        final JFrame[] ventana=new JFrame[1];final IncidenteView[] vista=new IncidenteView[1];
        try {
            SwingUtilities.invokeAndWait(()->{
                TemaVisual.instalar();
                IncidenteController vacio=new IncidenteController() {
                    public List<OpcionIngreso> movimientos() {return List.of();}
                    public List<Incidente> listar(Integer ingreso) {return List.of();}
                };
                IncidenteView sinDatos=new IncidenteView(vacio);
                exigir(!((JButton)buscar(sinDatos,"registrar-incidente")).isEnabled(),"Sin movimientos no se registra");
                IncidenteView sinConexion=new IncidenteView(new IncidenteController() {
                    public List<OpcionIngreso> movimientos() {throw new IllegalStateException("Sin conexión simulada");}
                });
                exigir(!((JButton)buscar(sinConexion,"registrar-incidente")).isEnabled(),"Error bloquea registro");
                vista[0]=new IncidenteView();ventana[0]=new JFrame("Incidentes — datos ficticios");ventana[0].setContentPane(new JScrollPane(vista[0]));ventana[0].setSize(1000,850);ventana[0].setVisible(true);
                IncidenteView v=vista[0];JComboBox<?> movimiento=(JComboBox<?>)buscar(v,"incidente-movimiento");JTable tabla=(JTable)buscar(v,"tabla-incidentes");
                exigir(!movimiento.isEditable() && movimiento.getSelectedIndex()==-1,"No se ingresan IDs ni se elige visita por defecto");
                int antes=new IncidenteService().listar(null).size();click(v,"registrar-incidente");exigir(new IncidenteService().listar(null).size()==antes,"Seleccion obligatoria");
                movimiento.setSelectedIndex(0);int id=((OpcionIngreso)movimiento.getSelectedItem()).id();
                exigir(movimiento.getSelectedItem().toString().contains("Entrada"),"Etiqueta identifica visita");
                texto(v,"incidente-tipo","Prueba de interfaz");texto(v,"incidente-descripcion","");click(v,"registrar-incidente");exigir(new IncidenteService().listar(null).size()==antes,"Descripcion obligatoria");
                String descripcion="Detalle con varias líneas.\nSe conserva texto literal: <html> sin interpretarlo.\n"+"Observación adicional. ".repeat(12).trim();
                texto(v,"incidente-descripcion",descripcion);click(v,"registrar-incidente");
                exigir(new IncidenteService().listar(null).size()==antes+1,"Registro real desde formulario");
                exigir(new IncidenteService().listar(id).stream().anyMatch(i->i.getDescripcion().equals(descripcion)),"Asociacion al ID elegido internamente");
                int fila=-1;for(int n=0;n<tabla.getRowCount();n++) if(descripcion.equals(tabla.getValueAt(n,4))) fila=n;
                exigir(fila>=0 && !tabla.isCellEditable(fila,3),"Consulta no editable");tabla.setRowSelectionInterval(fila,fila);
                JTextArea detalle=(JTextArea)buscar(v,"detalle-incidente");exigir(detalle.getText().equals(descripcion) && !detalle.isEditable(),"Detalle completo y literal");
                tabla.getRowSorter().toggleSortOrder(3);
                for(int n=0;n<tabla.getRowCount();n++) if(descripcion.equals(tabla.getValueAt(n,4))) tabla.setRowSelectionInterval(n,n);
                exigir(detalle.getText().equals(descripcion),"Detalle correcto tras ordenar");
                click(v,"todos-incidentes");exigir(tabla.getRowCount()==antes+1,"Ver todos");
                movimiento.setSelectedIndex(1);int otro=((OpcionIngreso)movimiento.getSelectedItem()).id();click(v,"filtrar-incidentes");
                exigir(tabla.getRowCount()==new IncidenteService().listar(otro).size(),"Filtro por otra visita");
                click(v,"limpiar-incidente");exigir(movimiento.getSelectedIndex()==-1 && new IncidenteService().listar(null).size()==antes+1,"Limpiar no borra historial");
                click(v,"todos-incidentes");click(v,"recargar-incidentes");
            });
            for(int ancho:new int[]{1000,600}) {
                SwingUtilities.invokeAndWait(()->{ventana[0].setSize(ancho,850);ventana[0].validate();});
                SwingUtilities.invokeAndWait(()->ventana[0].validate());
                SwingUtilities.invokeAndWait(()->{
                    JTable tabla=(JTable)buscar(vista[0],"tabla-incidentes");
                    foto(ventana[0].getContentPane(),"incidentes-"+ancho);
                    JScrollPane lista=(JScrollPane)tabla.getParent().getParent();
                    exigir(lista.getHeight()>=lista.getPreferredSize().height,"Listado no colapsa: altura "+lista.getHeight()+", esperada "+lista.getPreferredSize().height);
                    exigir(buscar(vista[0],"incidente-descripcion").getHeight()>=60,"Descripcion accesible");
                    foto(ventana[0].getContentPane(),"incidentes-"+ancho);
                    ((JComponent)buscar(vista[0],"detalle-incidente")).scrollRectToVisible(new Rectangle(0,0,20,20));
                    foto(ventana[0].getContentPane(),"detalle-"+ancho);
                });
            }
            System.out.println("OK: registrar, validar, filtrar, ordenar, detalle completo, limpiar sin borrar, error/vacio y dos tamaños.");
        } finally {SwingUtilities.invokeAndWait(()->{for(Window w:Window.getWindows()) w.dispose();});}
    }
}
