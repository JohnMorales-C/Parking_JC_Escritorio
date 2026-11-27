package com.example.view;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** Sin MySQL ni ventanas: eventos reales sobre las áreas desplazables Swing. */
public final class DesplazamientoTest {
    static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    static void rueda(JScrollPane pane,int rotation){
        pane.dispatchEvent(new MouseWheelEvent(pane,MouseEvent.MOUSE_WHEEL,System.currentTimeMillis(),0,10,10,0,false,MouseWheelEvent.WHEEL_UNIT_SCROLL,3,rotation));
    }
    static DesplazamientoAnidado exterior,interior;
    static JPanel contenido,lista;
    static void preparar(){
        contenido=new JPanel(null);contenido.setPreferredSize(new Dimension(300,1400));
        lista=new JPanel();lista.setPreferredSize(new Dimension(200,700));
        interior=new DesplazamientoAnidado(lista);interior.setBounds(10,320,250,150);contenido.add(interior);
        exterior=new DesplazamientoAnidado(contenido);exterior.setSize(320,240);exterior.doLayout();exterior.getViewport().doLayout();
        interior.doLayout();interior.getViewport().doLayout();
        exterior.getVerticalScrollBar().setUnitIncrement(16);interior.getVerticalScrollBar().setUnitIncrement(16);
    }
    static void probarRueda(){
        preparar();var inner=interior.getVerticalScrollBar();var outer=exterior.getVerticalScrollBar();
        outer.setValue(100);inner.setValue(100);rueda(interior,1);
        check(inner.getValue()>100&&outer.getValue()==100,"La rueda debe mover la lista antes de alcanzar el borde");
        inner.setValue(inner.getMaximum());int old=outer.getValue();rueda(interior,1);
        check(outer.getValue()>old,"Al llegar abajo debe continuar por la página");
        inner.setValue(0);outer.setValue(250);rueda(interior,-1);
        check(outer.getValue()<250&&inner.getValue()==0,"Al llegar arriba debe continuar por la página");
        lista.setPreferredSize(new Dimension(200,30));interior.doLayout();interior.getViewport().doLayout();interior.doLayout();
        outer.setValue(150);rueda(interior,1);check(outer.getValue()>150,"Una lista sin desplazamiento no debe atrapar la rueda");
    }
    public static void main(String[] args)throws Exception {
        SwingUtilities.invokeAndWait(DesplazamientoTest::probarRueda);
        SwingUtilities.invokeAndWait(()->{TemaVisual.instalar();probarRueda();});
        SwingUtilities.invokeAndWait(()->{
            preparar();exterior.getViewport().setViewPosition(new Point(0,280));interior.getViewport().setViewPosition(new Point(0,90));
            PosicionDesplazamiento.conservar(contenido,()->{exterior.getViewport().setViewPosition(new Point(0,0));interior.getViewport().setViewPosition(new Point(0,0));});
            check(exterior.getViewport().getViewPosition().y==280&&interior.getViewport().getViewPosition().y==90,"La recarga cambió la posición de lectura");
            SwingUtilities.invokeLater(()->{exterior.getViewport().setViewPosition(new Point(0,0));interior.getViewport().setViewPosition(new Point(0,0));});
            PosicionDesplazamiento.conservar(contenido,()->SwingUtilities.invokeLater(()->exterior.getViewport().setViewPosition(new Point(0,0))));
        });
        SwingUtilities.invokeAndWait(()->check(exterior.getViewport().getViewPosition().y==280,"Un ajuste diferido movió la página"));
        final int[] nueva={0};
        SwingUtilities.invokeAndWait(()->{
            PosicionDesplazamiento.conservar(contenido,()->{});rueda(exterior,1);nueva[0]=exterior.getViewport().getViewPosition().y;
        });
        SwingUtilities.invokeAndWait(()->check(exterior.getViewport().getViewPosition().y==nueva[0],"La restauración anuló un movimiento nuevo del usuario"));
        System.out.println("OK: rueda anidada arriba/abajo, lista corta, FlatLaf y posición conservada sin anular la rueda.");
    }
}
