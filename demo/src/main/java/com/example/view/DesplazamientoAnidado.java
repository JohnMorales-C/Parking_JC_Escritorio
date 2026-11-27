package com.example.view;

import java.awt.*;
import java.awt.event.MouseWheelEvent;
import javax.swing.*;

/** Mantiene el desplazamiento del tema y cede la rueda al contenedor al llegar al borde. */
public final class DesplazamientoAnidado extends JScrollPane {
    private static long movimientoUsuario;
    private static long ultimoMovimiento;
    public DesplazamientoAnidado(Component view){super(view);seguirBarras();}
    public DesplazamientoAnidado(Component view,int vertical,int horizontal){super(view,vertical,horizontal);seguirBarras();}
    private void seguirBarras(){
        java.awt.event.AdjustmentListener listener=e->{if(e.getValueIsAdjusting()){movimientoUsuario++;ultimoMovimiento=System.nanoTime();}};
        getVerticalScrollBar().addAdjustmentListener(listener);getHorizontalScrollBar().addAdjustmentListener(listener);
    }
    static long movimientoUsuario(){return movimientoUsuario;}
    static boolean enMovimiento(){return System.nanoTime()-ultimoMovimiento<300_000_000L;}
    private boolean puedeMover(boolean horizontal,double giro){
        JScrollBar barra=horizontal?getHorizontalScrollBar():getVerticalScrollBar();
        return isWheelScrollingEnabled()&&barra.isVisible()&&barra.isEnabled()&&
            (giro<0?barra.getValue()>barra.getMinimum():barra.getValue()<barra.getMaximum()-barra.getVisibleAmount());
    }
    @Override protected void processMouseWheelEvent(MouseWheelEvent e){
        movimientoUsuario++;
        ultimoMovimiento=System.nanoTime();
        double giro=e.getPreciseWheelRotation();boolean horizontal=e.isShiftDown();
        if(!e.isConsumed()&&giro!=0&&!puedeMover(horizontal,giro)){
            for(Container parent=getParent();parent!=null;parent=parent.getParent()){
                if(parent instanceof DesplazamientoAnidado exterior&&exterior.puedeMover(horizontal,giro)){
                    Point p=SwingUtilities.convertPoint(this,e.getPoint(),exterior);
                    MouseWheelEvent trasladado=new MouseWheelEvent(exterior,e.getID(),e.getWhen(),e.getModifiersEx(),p.x,p.y,
                        e.getXOnScreen(),e.getYOnScreen(),e.getClickCount(),e.isPopupTrigger(),e.getScrollType(),e.getScrollAmount(),e.getWheelRotation(),giro);
                    exterior.dispatchEvent(trasladado);e.consume();return;
                }
            }
        }
        super.processMouseWheelEvent(e);
    }
}
